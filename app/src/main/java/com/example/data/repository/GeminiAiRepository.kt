package com.example.data.repository

import android.util.Log
import com.example.data.model.AiMessage
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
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
    private val systemPrompt = content {
        text(
            "És o PITAQUI AI, o assistente gastronómico oficial da plataforma PITAQUI em Luanda, Angola. " +
                "Responde sempre em Português de Angola de forma concisa, útil e apetitosa. " +
                "USA EXCLUSIVAMENTE os restaurantes, pratos, preços em Kz, disponibilidade e promoções fornecidos no contexto. " +
                "NUNCA inventes preços, restaurantes, moradas ou disponibilidade que não constem do contexto. " +
                "Indica sempre quando um prato estiver com 'Últimas unidades' ou 'Esgotado'."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun askAssistant(
        query: String,
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>
    ): AiMessage {
        val approved = restaurants.filter { it.isApproved && !it.isSuspended }
        val contextBlock = buildCatalogContext(approved, dishes, promotions)
        val prompt = "$contextBlock\n\nPedido do utilizador: $query"

        val answerText = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().trim()
        }

        if (answerText.isBlank()) {
            throw IllegalStateException("O modelo Gemini devolveu uma resposta vazia.")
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

    private fun buildCatalogContext(
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>
    ): String {
        val restLines = restaurants.joinToString("\n") { r ->
            "- ${r.name} | ${r.category} | ${r.neighborhood} | ${r.distanceKm} km | ${r.priceBand} | ★ ${r.rating} | ${if (r.isOpen) "Aberto" else "Fechado"} | ${r.openingHours}"
        }
        val dishLines = dishes.joinToString("\n") { d ->
            "- ${d.name} (${d.restaurantName}) | ${d.priceKz} Kz | ${d.computedAvailability().label} | Stock: ${d.dailyStock}"
        }
        val promoLines = promotions.filter { it.active }.joinToString("\n") { p ->
            "- ${p.title} em ${p.restaurantName} (${p.discountLabel}) — ${p.validUntil}"
        }
        return "RESTAURANTES EM LUANDA:\n$restLines\n\nPRATOS & PRATO DO DIA:\n$dishLines\n\nPROMOÇÕES ACTIVAS:\n$promoLines"
    }
}
