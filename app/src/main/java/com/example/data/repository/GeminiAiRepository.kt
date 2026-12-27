package com.example.data.repository

import android.util.Log
import com.example.data.model.AiMessage
import com.example.data.model.DailyDishAvailability
import com.example.data.model.DocumentAnalysisResult
import com.example.data.model.ExtractedDocField
import com.example.data.model.GoogleMapsSource
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantEntity
import com.example.util.LoadedDocument
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.retrievalConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Live PITAQUI AI backed by Firebase AI Logic (Gemini).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient errors/timeouts.
 */
class GeminiAiRepository : AiRepository {

    private val catalogSystemPrompt = content {
        text(
            "You are PITAQUI AI, the official gastronomic assistant for PITAQUI across South Africa (Johannesburg, Cape Town, Durban, Pretoria) and Mozambique (Maputo, Matola, Beira, Nampula). " +
                "Respond concisely and helpfully in the requested language (English, Portuguese, or French). " +
                "USE ONLY the restaurants, dishes, prices (in ZAR / R or MZN / MT depending on the active market), availability, and promotions provided in context. " +
                "NEVER invent prices, venues, addresses, or availability not in context. " +
                "Always note when a dish is 'Last units' or 'Sold out'."
        )
    }

    private val documentSchema = Schema.obj(
        properties = mapOf(
            "documentType" to Schema.string(description = "Detected document category, e.g. Menu, Contract, Invoice, License, Presentation, Report"),
            "summary" to Schema.string(description = "Concise 2-4 sentence summary grounded strictly in the uploaded file"),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "3 to 7 most important facts or takeaways from the document"
            ),
            "extractedFields" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Field name such as NIF, Expiry Date, Total, Vendor, Venue, Address, Currency"),
                        "value" to Schema.string(description = "Exact value found in the document")
                    )
                ),
                description = "Key structured fields extracted from the document (max 12)"
            ),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 actionable next steps, compliance checks, or questions to verify"
            )
        )
    )

    private fun buildCatalogModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = catalogSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun buildDocAnalysisModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = documentSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun buildDocQaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are PITAQUI Document Analyst. Answer questions strictly based on the attached document. " +
                        "If the information is not in the document, state clearly that it is not found in the file. " +
                        "Respond in the user's requested language."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun buildMapsModel(
        modelName: String,
        level: ThinkingLevel,
        latitude: Double,
        longitude: Double,
        bcp47Language: String
    ): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are PITAQUI AI Local Explorer using live Google Maps data. " +
                        "Give practical, concise, accurate place recommendations, hours, neighborhoods, and tips " +
                        "for diners and tourists. Respond in the requested language."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            toolConfig = ToolConfig(
                retrievalConfig = retrievalConfig {
                    latLng = LatLng(latitude = latitude, longitude = longitude)
                    languageCode = bcp47Language
                }
            ),
            tools = listOf(Tool.googleMaps())
        )

    private val primaryCatalogModel by lazy { buildCatalogModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackCatalogModel by lazy { buildCatalogModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryDocAnalysisModel by lazy { buildDocAnalysisModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackDocAnalysisModel by lazy { buildDocAnalysisModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryDocQaModel by lazy { buildDocQaModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackDocQaModel by lazy { buildDocQaModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(languageCode: String): String = when (languageCode.lowercase()) {
        "pt" -> "Respond in Mozambican / Portuguese."
        "fr" -> "Respond in French."
        else -> "Respond in South African / International English."
    }

    private fun toBcp47(languageCode: String): String = when (languageCode.lowercase()) {
        "pt" -> "pt-PT"
        "fr" -> "fr-FR"
        else -> "en-US"
    }

    override suspend fun askAssistant(
        query: String,
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>,
        languageCode: String
    ): AiMessage {
        val approved = restaurants.filter { it.isApproved && !it.isSuspended }
        val contextBlock = buildCatalogContext(approved, dishes, promotions)
        val prompt = "${languageInstruction(languageCode)}\n\n$contextBlock\n\nUser request: $query"

        val answerText = runWithFallback(primaryCatalogModel, fallbackCatalogModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().trim()
        }

        if (answerText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }

        val lowerAnswer = answerText.lowercase()
        val matchedRestaurants = approved.filter {
            it.name.lowercase().substringBefore(" (demo)") in lowerAnswer
        }.take(3)
        val matchedDishes = dishes.filter {
            it.computedAvailability() != DailyDishAvailability.SOLD_OUT &&
                it.name.lowercase() in lowerAnswer
        }.take(4)

        return AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = answerText,
            suggestedRestaurants = matchedRestaurants,
            suggestedDishes = matchedDishes,
            isPlaceholderResponse = false
        )
    }

    override suspend fun askWithGoogleMaps(
        query: String,
        latitude: Double,
        longitude: Double,
        languageCode: String
    ): AiMessage {
        val bcp47 = toBcp47(languageCode)
        val primary = buildMapsModel("gemini-4-hydrogen", ThinkingLevel.LOW, latitude, longitude, bcp47)
        val fallback = buildMapsModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, latitude, longitude, bcp47)
        val prompt = "${languageInstruction(languageCode)}\n\nUser location: ($latitude, $longitude)\nRequest: $query"

        val response = runWithFallback(primary, fallback) { model ->
            model.generateContent(prompt)
        }
        val text = response.text?.trim().orEmpty()
        if (text.isBlank()) {
            throw IllegalStateException("Gemini returned an empty Google Maps response.")
        }

        val sources = response.candidates
            .firstOrNull()
            ?.groundingMetadata
            ?.groundingChunks
            .orEmpty()
            .mapNotNull { chunk ->
                val maps = chunk.maps ?: return@mapNotNull null
                val uri = maps.uri?.trim().orEmpty()
                if (uri.isBlank()) return@mapNotNull null
                GoogleMapsSource(
                    title = maps.title?.trim().orEmpty().ifBlank { "Google Maps Place" },
                    uri = uri,
                    placeId = maps.placeId
                )
            }
            .distinctBy { it.uri }

        return AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = text,
            googleMapsSources = sources,
            isPlaceholderResponse = false
        )
    }

    override suspend fun analyzeDocument(
        document: LoadedDocument,
        languageCode: String
    ): DocumentAnalysisResult {
        val prompt = buildDocumentContent(
            document = document,
            instruction = "${languageInstruction(languageCode)}\nAnalyze the attached file (${document.fileName}, type ${document.shortTypeLabel}). " +
                "Identify its document type, summarize key points, extract important structured fields (such as CIPC/NUIT/SARS tax ID, dates, prices, totals, names, contacts), " +
                "and list actionable recommendations or checks."
        )

        val jsonText = runWithFallback(primaryDocAnalysisModel, fallbackDocAnalysisModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned empty document analysis JSON.")
        }

        val obj = JSONObject(jsonText)
        val keyPointsArr = obj.optJSONArray("keyPoints")
        val keyPoints = buildList {
            if (keyPointsArr != null) {
                for (i in 0 until keyPointsArr.length()) {
                    val v = keyPointsArr.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }
        val fieldsArr = obj.optJSONArray("extractedFields")
        val fields = buildList {
            if (fieldsArr != null) {
                for (i in 0 until fieldsArr.length()) {
                    val f = fieldsArr.optJSONObject(i) ?: continue
                    val label = f.optString("label").trim()
                    val value = f.optString("value").trim()
                    if (label.isNotBlank() && value.isNotBlank()) {
                        add(ExtractedDocField(label = label, value = value))
                    }
                }
            }
        }
        val recArr = obj.optJSONArray("recommendations")
        val recommendations = buildList {
            if (recArr != null) {
                for (i in 0 until recArr.length()) {
                    val v = recArr.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }

        return DocumentAnalysisResult(
            fileName = document.fileName,
            fileTypeLabel = document.shortTypeLabel,
            documentType = obj.optString("documentType").ifBlank { document.shortTypeLabel },
            summary = obj.optString("summary").ifBlank { "No summary returned." },
            keyPoints = keyPoints,
            extractedFields = fields,
            recommendations = recommendations
        )
    }

    override suspend fun askAboutDocument(
        document: LoadedDocument,
        question: String,
        languageCode: String
    ): AiMessage {
        val prompt = buildDocumentContent(
            document = document,
            instruction = "${languageInstruction(languageCode)}\n" +
                "File: ${document.fileName} (${document.shortTypeLabel}).\n" +
                "Question grounded strictly in this document: $question"
        )

        val answer = runWithFallback(primaryDocQaModel, fallbackDocQaModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().trim()
        }

        if (answer.isBlank()) {
            throw IllegalStateException("Gemini returned an empty answer for this document.")
        }

        return AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = answer,
            isPlaceholderResponse = false
        )
    }

    private fun buildDocumentContent(document: LoadedDocument, instruction: String): Content = content {
        if (document.isPdf && document.rawBytes != null) {
            inlineData(bytes = document.rawBytes, mimeType = "application/pdf")
        } else {
            text("EXTRACTED DOCUMENT CONTENT (${document.fileName}):\n${document.extractedText.orEmpty()}\n---")
        }
        text(instruction)
    }

    private fun buildCatalogContext(
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>
    ): String {
        val restLines = restaurants.joinToString("\n") { r ->
            "- ${r.name} | ${r.category} | ${r.neighborhood} | ${r.distanceKm} km | ${r.priceBand} | ★ ${r.rating} | ${if (r.isOpen) "Open" else "Closed"} | ${r.openingHours}"
        }
        val dishLines = dishes.joinToString("\n") { d ->
            "- ${d.name} (${d.restaurantName}) | ${d.priceKz} units | ${d.computedAvailability().label} | Stock: ${d.dailyStock}"
        }
        val promoLines = promotions.filter { it.active }.joinToString("\n") { p ->
            "- ${p.title} at ${p.restaurantName} (${p.discountLabel}) — ${p.validUntil}"
        }
        return "RESTAURANTS:\n$restLines\n\nDISHES & DAILY SPECIALS:\n$dishLines\n\nACTIVE PROMOTIONS:\n$promoLines"
    }
}
