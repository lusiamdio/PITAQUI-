package com.example.data.repository

import com.example.data.model.AiMessage
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantEntity

/**
 * Contract for PITAQUI AI assistant backed by live Gemini (Firebase AI Logic).
 */
interface AiRepository {
    suspend fun askAssistant(
        query: String,
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>
    ): AiMessage
}
