package com.example.data.model

import java.util.Calendar
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Pure, deterministic ranking & balance calculation engine for PITAQUI.
 * Keeps client ranking, unit tests, and server SQL views aligned.
 */
object RankingEngine {

    private const val WEIGHT_VISIT = 1.0
    private const val WEIGHT_LIKE = 3.0
    private const val WEIGHT_SHARE = 4.5
    private const val WEIGHT_COMMENT_REVIEW = 5.0
    private const val WEIGHT_RATING_BONUS = 10.0

    private const val DISH_WEIGHT_RECOMMEND = 5.5
    private const val DISH_WEIGHT_REVIEW = 4.5
    private const val DISH_WEIGHT_COMMENT = 3.5
    private const val DISH_WEIGHT_LIKE = 2.5
    private const val DISH_WEIGHT_SHARE = 4.0
    private const val DISH_WEIGHT_RATING = 12.0

    fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun slotKeyForHour(hour: Int): String = when (hour.coerceIn(0, 23)) {
        in 6..11 -> "MORNING"
        in 12..15 -> "LUNCH"
        in 16..18 -> "SUNSET"
        else -> "DINNER"
    }

    fun slotWindowLabel(slotKey: String): String = when (slotKey.uppercase()) {
        "MORNING" -> "08:00 — 11:30"
        "LUNCH" -> "12:00 — 15:00"
        "SUNSET" -> "16:30 — 19:00"
        else -> "19:30 — 22:30"
    }

    fun parsePeakHourBuckets(csv: String): Map<String, Int> {
        if (csv.isBlank()) return emptyMap()
        val result = mutableMapOf<String, Int>()
        csv.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val key = parts[0].trim().uppercase()
                val count = parts[1].trim().toIntOrNull() ?: 0
                if (key in setOf("MORNING", "LUNCH", "SUNSET", "DINNER") && count >= 0) {
                    result[key] = (result[key] ?: 0) + count
                }
            }
        }
        return result
    }

    fun recordPeakSlot(currentCsv: String, hourOfDay: Int): String {
        val buckets = parsePeakHourBuckets(currentCsv).toMutableMap()
        val slot = slotKeyForHour(hourOfDay)
        buckets[slot] = (buckets[slot] ?: 0) + 1
        return listOf("MORNING", "LUNCH", "SUNSET", "DINNER")
            .filter { (buckets[it] ?: 0) > 0 }
            .joinToString(",") { "$it:${buckets[it]}" }
    }

    /**
     * Weighted engagement/visit score combining views, likes, shares, comments/reviews, and rating.
     */
    fun computeRestaurantVisitScore(
        restaurant: RestaurantEntity,
        commentReviewCount: Int = restaurant.reviewCount
    ): Double {
        val effectiveReviews = maxOf(restaurant.reviewCount, commentReviewCount)
        return restaurant.viewsCount * WEIGHT_VISIT +
            restaurant.likesCount * WEIGHT_LIKE +
            restaurant.sharesCount * WEIGHT_SHARE +
            effectiveReviews * WEIGHT_COMMENT_REVIEW +
            (restaurant.rating.coerceIn(0.0, 5.0) * WEIGHT_RATING_BONUS)
    }

    /**
     * Derives the best time slot to visit from tracked peak-hour activity, fallback to openingHours / label.
     */
    fun computeBestTimeSlotKey(
        restaurant: RestaurantEntity,
        reviews: List<ReviewEntity> = emptyList()
    ): String {
        val buckets = parsePeakHourBuckets(restaurant.peakHoursCsv).toMutableMap()
        reviews.forEach { review ->
            val cal = Calendar.getInstance().apply { timeInMillis = review.createdAt }
            val slot = slotKeyForHour(cal.get(Calendar.HOUR_OF_DAY))
            buckets[slot] = (buckets[slot] ?: 0) + 1
        }
        if (buckets.isNotEmpty()) {
            return buckets.maxByOrNull { it.value }?.key ?: "LUNCH"
        }
        val manual = restaurant.bestTimeToVisit.uppercase()
        return when {
            "08" in manual || "09" in manual || "10" in manual || "MORNING" in manual || "MANHÃ" in manual -> "MORNING"
            "16" in manual || "17" in manual || "18" in manual || "SUNSET" in manual || "TARDE" in manual -> "SUNSET"
            "19" in manual || "20" in manual || "21" in manual || "22" in manual || "DINNER" in manual || "JANTAR" in manual -> "DINNER"
            else -> "LUNCH"
        }
    }

    fun computeBestTimeWindowLabel(
        restaurant: RestaurantEntity,
        reviews: List<ReviewEntity> = emptyList()
    ): String {
        if (restaurant.bestTimeToVisit.isNotBlank()) return restaurant.bestTimeToVisit
        val slotKey = computeBestTimeSlotKey(restaurant, reviews)
        return slotWindowLabel(slotKey)
    }

    /**
     * Scores how favorable it is to visit a restaurant at `currentHour` based on engagement,
     * rating, and alignment with the venue's best-time window.
     */
    fun computeBestTimeScore(
        restaurant: RestaurantEntity,
        reviews: List<ReviewEntity> = emptyList(),
        currentHour: Int = currentHourOfDay()
    ): Double {
        val currentSlot = slotKeyForHour(currentHour)
        val peakSlot = computeBestTimeSlotKey(restaurant, reviews)
        val slotMatchBoost = if (currentSlot == peakSlot) 35.0 else 10.0
        val engagementBonus = ln((computeRestaurantVisitScore(restaurant, reviews.size) + 1.0)) * 6.0
        val openBonus = if (restaurant.isOpen) 25.0 else -15.0
        val ratingScore = restaurant.rating.coerceIn(0.0, 5.0) * 14.0
        val touristBoost = if (restaurant.isTouristFriendly) 8.0 else 0.0
        return slotMatchBoost + engagementBonus + openBonus + ratingScore + touristBoost
    }

    fun spokenLanguagesList(restaurant: RestaurantEntity): List<String> =
        restaurant.languagesSpokenCsv
            .split(",")
            .map { it.trim().uppercase() }
            .filter { it in setOf("EN", "PT", "FR", "ES") }
            .ifEmpty { listOf("PT") }

    fun rankRestaurants(
        restaurants: List<RestaurantEntity>,
        mode: RestaurantRankingMode,
        reviewsByRestaurant: Map<Long, List<ReviewEntity>> = emptyMap(),
        currentHour: Int = currentHourOfDay(),
        touristModeActive: Boolean = false
    ): List<RestaurantEntity> {
        val base = when (mode) {
            RestaurantRankingMode.FEATURED -> restaurants.sortedByDescending { r ->
                val touristBoost = if (touristModeActive && r.isTouristFriendly) 40.0 else 0.0
                val sponsoredBoost = if (r.isSponsored) 50.0 else 0.0
                sponsoredBoost + touristBoost + computeRestaurantVisitScore(r, reviewsByRestaurant[r.id]?.size ?: r.reviewCount)
            }
            RestaurantRankingMode.MOST_VISITED -> restaurants.sortedByDescending { r ->
                computeRestaurantVisitScore(r, reviewsByRestaurant[r.id]?.size ?: r.reviewCount)
            }
            RestaurantRankingMode.LEAST_VISITED -> restaurants.sortedWith(
                compareBy<RestaurantEntity> { r ->
                    computeRestaurantVisitScore(r, reviewsByRestaurant[r.id]?.size ?: r.reviewCount)
                }.thenByDescending { it.rating }
            )
            RestaurantRankingMode.BEST_TIME -> restaurants.sortedByDescending { r ->
                computeBestTimeScore(r, reviewsByRestaurant[r.id].orEmpty(), currentHour)
            }
            RestaurantRankingMode.TOURIST_PICKS -> restaurants.sortedByDescending { r ->
                val langCount = spokenLanguagesList(r).size
                val friendlyBoost = if (r.isTouristFriendly) 100.0 else 0.0
                friendlyBoost + (langCount * 15.0) +
                    computeRestaurantVisitScore(r, reviewsByRestaurant[r.id]?.size ?: r.reviewCount) * 0.4 +
                    (r.rating.coerceIn(0.0, 5.0) * 18.0)
            }
        }
        return base
    }

    /**
     * Weighted dish ranking score based on reviews, comments, recommendations, likes, and shares.
     */
    fun computeDishRankingScore(
        dish: MenuItemEntity,
        dishReviews: List<DishReviewEntity> = emptyList()
    ): Double {
        val reviewCount = maxOf(dish.reviewCount, dishReviews.size)
        val commentsCount = dishReviews.count { it.comment.isNotBlank() }
        val recommendsFromReviews = dishReviews.count { it.recommended }
        val totalRecommends = maxOf(dish.recommendationsCount, recommendsFromReviews)
        val avgRating = when {
            dishReviews.isNotEmpty() -> dishReviews.map { it.rating.toDouble() }.average()
            dish.rating > 0.0 -> dish.rating
            else -> 0.0
        }
        return (avgRating.coerceIn(0.0, 5.0) * DISH_WEIGHT_RATING) +
            (reviewCount * DISH_WEIGHT_REVIEW) +
            (commentsCount * DISH_WEIGHT_COMMENT) +
            (totalRecommends * DISH_WEIGHT_RECOMMEND) +
            (dish.likesCount * DISH_WEIGHT_LIKE) +
            (dish.sharesCount * DISH_WEIGHT_SHARE)
    }

    fun rankDishes(
        dishes: List<MenuItemEntity>,
        mode: DishRankingMode,
        dishReviewsByDish: Map<Long, List<DishReviewEntity>> = emptyMap(),
        touristModeActive: Boolean = false
    ): List<MenuItemEntity> = when (mode) {
        DishRankingMode.TOP_RANKED -> dishes.sortedByDescending { dish ->
            val touristBoost = if (touristModeActive && dish.isTouristFavorite) 25.0 else 0.0
            touristBoost + computeDishRankingScore(dish, dishReviewsByDish[dish.id].orEmpty())
        }
        DishRankingMode.MOST_RECOMMENDED -> dishes.sortedByDescending { dish ->
            val revRecs = dishReviewsByDish[dish.id]?.count { it.recommended } ?: 0
            maxOf(dish.recommendationsCount, revRecs)
        }
        DishRankingMode.MOST_COMMENTED -> dishes.sortedByDescending { dish ->
            val revComments = dishReviewsByDish[dish.id]?.count { it.comment.isNotBlank() } ?: 0
            maxOf(revComments, dish.reviewCount)
        }
        DishRankingMode.MOST_LIKED -> dishes.sortedByDescending { dish ->
            dish.likesCount + dish.sharesCount
        }
        DishRankingMode.LOWEST_PRICE -> dishes.sortedBy { it.priceKz }
    }

    fun roundedAverage(values: List<Int>): Double {
        if (values.isEmpty()) return 0.0
        return (values.average() * 10.0).roundToInt() / 10.0
    }

    /**
     * Computes withdrawable balance for a restaurant strictly from PAID orders
     * minus already PENDING, APPROVED, or PAID payout requests.
     */
    fun computeAvailablePayoutKz(
        orders: List<FoodOrder>,
        payouts: List<PayoutRequest>
    ): Int {
        val grossPaidKz = orders
            .filter { it.paymentStatus == PaymentStatus.PAID && it.orderStatus != OrderStatus.CANCELLED }
            .sumOf { it.totalKz.coerceAtLeast(0) }
        val reservedOrPaidOutKz = payouts
            .filter { it.status != PayoutStatus.REJECTED }
            .sumOf { it.amountKz.coerceAtLeast(0) }
        return (grossPaidKz - reservedOrPaidOutKz).coerceAtLeast(0)
    }
}
