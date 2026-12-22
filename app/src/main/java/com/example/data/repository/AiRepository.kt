package com.example.data.repository

import com.example.data.model.AiMessage
import com.example.data.model.DailyDishAvailability
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantEntity
import java.util.UUID

/**
 * Abstraction for PITAQUI AI assistant.
 * Can be backed by Firebase AI Logic (Gemini) once Firebase is enabled by the user.
 */
interface AiRepository {
    suspend fun askAssistant(
        query: String,
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>
    ): AiMessage
}

/**
 * Local placeholder implementation used because Firebase setup was declined.
 * Never invents prices, restaurants, or availability — strictly filters live records
 * from the in-app Room database and clearly labels responses as demonstration output.
 */
class PlaceholderAiRepository : AiRepository {
    override suspend fun askAssistant(
        query: String,
        restaurants: List<RestaurantEntity>,
        dishes: List<MenuItemEntity>,
        promotions: List<PromotionEntity>
    ): AiMessage {
        val q = query.lowercase()
        val approved = restaurants.filter { it.isApproved && !it.isSuspended }
        val availableDishes = dishes.filter { it.computedAvailability() != DailyDishAvailability.SOLD_OUT }

        // Extract optional Kz budget (e.g. "5.000", "5000", "10.000")
        val budgetMatch = Regex("(\\d+[.,]?\\d*)").find(q)
        val parsedBudget = budgetMatch?.value?.replace(".", "")?.replace(",", "")?.toIntOrNull()
        val budgetLimit = if (parsedBudget != null && parsedBudget >= 1000) parsedBudget else null

        val matchingDishes: List<MenuItemEntity>
        val matchingRestaurants: List<RestaurantEntity>
        val answerText: String

        when {
            "promo" in q || "desconto" in q || "oferta" in q -> {
                val activePromos = promotions.filter { it.active }
                val promoRestIds = activePromos.map { it.restaurantId }.toSet()
                matchingRestaurants = approved.filter { it.id in promoRestIds }
                matchingDishes = emptyList()
                answerText = if (activePromos.isNotEmpty()) {
                    val summary = activePromos.joinToString("\n") {
                        "• ${it.restaurantName}: ${it.title} (${it.discountLabel}) — ${it.validUntil}"
                    }
                    "[Resposta de demonstração] Encontrei ${activePromos.size} promoções activas no catálogo local:\n$summary"
                } else {
                    "[Resposta de demonstração] Não há promoções activas registadas neste momento."
                }
            }
            "mesa" in q || "reserv" in q || "pessoas" in q || "noite" in q -> {
                matchingRestaurants = approved.filter { it.isOpen }.sortedByDescending { it.rating }.take(3)
                matchingDishes = emptyList()
                answerText = "[Resposta de demonstração] Para reservar mesa em Luanda, estes espaços estão abertos e aceitam pedidos com validação de capacidade:\n" +
                    matchingRestaurants.joinToString("\n") { "• ${it.name} (${it.neighborhood}) — ${it.openingHours}" }
            }
            "peixe" in q || "marisco" in q || "mufete" in q || "grelhado" in q -> {
                matchingDishes = availableDishes.filter {
                    val blob = (it.name + " " + it.description).lowercase()
                    "peixe" in blob || "marisco" in blob || "mufete" in blob || "garoupa" in blob || "cacusso" in blob
                }.take(4)
                matchingRestaurants = approved.filter { r ->
                    r.category.contains("Peixe", true) || matchingDishes.any { it.restaurantId == r.id }
                }.take(3)
                answerText = "[Resposta de demonstração] Aqui estão pratos de peixe e marisco disponíveis no catálogo local (nenhum preço inventado):"
            }
            "tradicional" in q || "muamba" in q || "calulu" in q || "funge" in q || "angolana" in q -> {
                matchingDishes = availableDishes.filter {
                    it.category.contains("tradicional", true) ||
                        it.name.contains("muamba", true) ||
                        it.name.contains("calulu", true) ||
                        it.name.contains("mufete", true) ||
                        it.name.contains("funge", true)
                }.take(4)
                matchingRestaurants = approved.filter { it.category.contains("Tradicional", true) }
                answerText = "[Resposta de demonstração] Seleccionei opções de comida tradicional angolana disponíveis hoje no catálogo local:"
            }
            budgetLimit != null -> {
                matchingDishes = availableDishes.filter { it.priceKz <= budgetLimit }.sortedBy { it.priceKz }.take(5)
                matchingRestaurants = approved.filter { it.avgPriceKz <= budgetLimit }.sortedBy { it.distanceKm }.take(3)
                answerText = if (matchingDishes.isNotEmpty()) {
                    "[Resposta de demonstração] Encontrei ${matchingDishes.size} pratos disponíveis até ${formatKzSimple(budgetLimit)} no catálogo local de Luanda:"
                } else {
                    "[Resposta de demonstração] Não encontrei pratos disponíveis até ${formatKzSimple(budgetLimit)} no catálogo local actual."
                }
            }
            else -> {
                matchingDishes = availableDishes.filter { it.isDailyDish }.take(3)
                matchingRestaurants = approved.sortedByDescending { it.rating }.take(3)
                answerText = "[Resposta de demonstração] Com base no catálogo local de Luanda, aqui estão os Pratos do Dia disponíveis e os restaurantes melhor avaliados. Experimente perguntar por orçamento (ex.: \"menos de 5.000 Kz\"), \"peixe grelhado\", \"tradicional\" ou \"promoções\"."
            }
        }

        return AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = false,
            text = answerText,
            suggestedRestaurants = matchingRestaurants,
            suggestedDishes = matchingDishes,
            isPlaceholderResponse = true
        )
    }

    private fun formatKzSimple(amount: Int): String {
        val raw = amount.toString()
        val sb = StringBuilder()
        var count = 0
        for (i in raw.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(' ')
            sb.append(raw[i])
            count++
        }
        return "${sb.reverse()} Kz"
    }
}
