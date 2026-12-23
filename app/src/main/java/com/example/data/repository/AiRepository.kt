package com.example.data.repository

import com.example.data.model.AiMessage
import com.example.data.model.DocumentAnalysisResult
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantEntity
import com.example.util.LoadedDocument

/**
 * Contract for PITAQUI AI assistant backed by live Gemini (Firebase AI Logic).
 */
interface AiRepository {
    suspend fun askAssistant(
        query: String,
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>,
        languageCode: String = "en"
    ): AiMessage

    suspend fun askWithGoogleMaps(
        query: String,
        latitude: Double,
        longitude: Double,
        languageCode: String = "en"
    ): AiMessage

    suspend fun analyzeDocument(
        document: LoadedDocument,
        languageCode: String = "en"
    ): DocumentAnalysisResult

    suspend fun askAboutDocument(
        document: LoadedDocument,
        question: String,
        languageCode: String = "en"
    ): AiMessage
}
