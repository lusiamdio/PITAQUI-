package com.example

import com.example.data.model.DishRankingMode
import com.example.data.model.DishReviewEntity
import com.example.data.model.FoodOrder
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PartnerDocType
import com.example.data.model.PaymentStatus
import com.example.data.model.PayoutRequest
import com.example.data.model.PayoutStatus
import com.example.data.model.RankingEngine
import com.example.data.model.RestaurantEntity
import com.example.data.model.RestaurantRankingMode
import com.example.data.model.SubmittedPartnerDocument
import com.example.data.model.encodePartnerDocs
import com.example.data.model.isStorefrontComplianceReady
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RankingAndPayoutTest {

    private fun makeRestaurant(
        id: Long,
        name: String,
        views: Int = 0,
        likes: Int = 0,
        shares: Int = 0,
        reviews: Int = 0,
        rating: Double = 4.0,
        peakHoursCsv: String = "",
        touristFriendly: Boolean = false,
        languages: String = "PT",
        contractAccepted: Boolean = false,
        submittedDocsJson: String = ""
    ) = RestaurantEntity(
        id = id,
        name = name,
        ownerName = "Owner $id",
        phone = "+24490000000$id",
        email = "rest$id@pitaqui.ao",
        municipality = "Luanda",
        neighborhood = "Ilha do Cabo",
        address = "Av. Marginal $id",
        latitude = -8.8,
        longitude = 13.2,
        distanceKm = 2.0,
        category = "Comida Tradicional",
        specialty = "Grill",
        description = "Test venue",
        openingHours = "11:00 — 23:00",
        priceBand = "$$",
        avgPriceKz = 6000,
        rating = rating,
        reviewCount = reviews,
        isOpen = true,
        imageKey = "hero_luanda",
        viewsCount = views,
        likesCount = likes,
        sharesCount = shares,
        peakHoursCsv = peakHoursCsv,
        isTouristFriendly = touristFriendly,
        languagesSpokenCsv = languages,
        contractAccepted = contractAccepted,
        submittedDocsJson = submittedDocsJson
    )

    private fun makeDish(
        id: Long,
        name: String,
        priceKz: Int = 4000,
        likes: Int = 0,
        shares: Int = 0,
        recommends: Int = 0,
        reviews: Int = 0,
        rating: Double = 4.0,
        touristFavorite: Boolean = false
    ) = MenuItemEntity(
        id = id,
        restaurantId = 1L,
        restaurantName = "Test",
        category = "Pratos tradicionais",
        name = name,
        description = "Dish desc",
        priceKz = priceKz,
        imageKey = "muamba",
        likesCount = likes,
        sharesCount = shares,
        recommendationsCount = recommends,
        reviewCount = reviews,
        rating = rating,
        isTouristFavorite = touristFavorite
    )

    @Test
    fun rankRestaurants_ordersMostVisitedLeastVisitedAndTouristPicks() {
        val busy = makeRestaurant(1, "Busy Spot", views = 200, likes = 40, shares = 15, reviews = 10, rating = 4.6)
        val gem = makeRestaurant(2, "Hidden Gem", views = 8, likes = 1, shares = 0, reviews = 1, rating = 4.9)
        val tourist = makeRestaurant(
            3, "Multilingual Bay", views = 50, likes = 10, shares = 5, reviews = 4, rating = 4.8,
            touristFriendly = true, languages = "PT,EN,FR"
        )
        val list = listOf(gem, busy, tourist)

        val mostVisited = RankingEngine.rankRestaurants(list, RestaurantRankingMode.MOST_VISITED)
        assertEquals(1L, mostVisited.first().id)

        val leastVisited = RankingEngine.rankRestaurants(list, RestaurantRankingMode.LEAST_VISITED)
        assertEquals(2L, leastVisited.first().id)

        val touristPicks = RankingEngine.rankRestaurants(list, RestaurantRankingMode.TOURIST_PICKS)
        assertEquals(3L, touristPicks.first().id)
    }

    @Test
    fun rankRestaurants_bestTimeBoostsMatchingPeakSlot() {
        val lunchSpot = makeRestaurant(1, "Lunch", views = 50, rating = 4.5, peakHoursCsv = "LUNCH:12")
        val dinnerSpot = makeRestaurant(2, "Dinner", views = 50, rating = 4.5, peakHoursCsv = "DINNER:12")

        val rankedAtLunch = RankingEngine.rankRestaurants(
            listOf(dinnerSpot, lunchSpot),
            RestaurantRankingMode.BEST_TIME,
            currentHour = 13
        )
        assertEquals(1L, rankedAtLunch.first().id)

        val rankedAtDinner = RankingEngine.rankRestaurants(
            listOf(dinnerSpot, lunchSpot),
            RestaurantRankingMode.BEST_TIME,
            currentHour = 20
        )
        assertEquals(2L, rankedAtDinner.first().id)
    }

    @Test
    fun rankDishes_handlesRecommendationsCommentsLikesAndLowestPrice() {
        val cheap = makeDish(1, "Soup", priceKz = 1800, likes = 2)
        val loved = makeDish(2, "Mufete", priceKz = 6500, likes = 30, shares = 12)
        val recommended = makeDish(3, "Muamba", priceKz = 5500, recommends = 25, reviews = 8, rating = 4.9)

        val dishReviews = mapOf(
            1L to listOf(
                DishReviewEntity(id = 1, dishId = 1, restaurantId = 1, authorName = "A", rating = 4, comment = "Good", recommended = false),
                DishReviewEntity(id = 2, dishId = 1, restaurantId = 1, authorName = "B", rating = 5, comment = "Hot", recommended = false),
                DishReviewEntity(id = 3, dishId = 1, restaurantId = 1, authorName = "C", rating = 5, comment = "Fresh", recommended = false)
            )
        )
        val dishes = listOf(cheap, loved, recommended)

        assertEquals(3L, RankingEngine.rankDishes(dishes, DishRankingMode.MOST_RECOMMENDED, dishReviews).first().id)
        assertEquals(2L, RankingEngine.rankDishes(dishes, DishRankingMode.MOST_LIKED, dishReviews).first().id)
        assertEquals(1L, RankingEngine.rankDishes(dishes, DishRankingMode.LOWEST_PRICE, dishReviews).first().id)
        assertEquals(3L, RankingEngine.rankDishes(dishes, DishRankingMode.TOP_RANKED, dishReviews).first().id)
    }

    private fun makeOrder(
        id: String,
        totalKz: Int,
        paymentStatus: PaymentStatus,
        orderStatus: OrderStatus
    ) = FoodOrder(
        id = id,
        userId = "u1",
        orderCode = "ORD-$id",
        restaurantId = 1L,
        restaurantOwnerUid = "owner1",
        restaurantName = "Test",
        customerName = "Guest",
        customerPhone = "+244900000000",
        fulfillmentType = com.example.data.model.FulfillmentType.DELIVERY,
        itemsSummary = "1x Dish",
        itemCount = 1,
        subtotalKz = totalKz,
        deliveryFeeKz = 0,
        totalKz = totalKz,
        paymentMethod = com.example.data.model.PaymentMethod.MULTICAIXA_EXPRESS,
        paymentStatus = paymentStatus,
        orderStatus = orderStatus
    )

    @Test
    fun computeAvailablePayoutKz_onlyCountsPaidNonCancelledMinusActivePayouts() {
        val orders = listOf(
            makeOrder("1", totalKz = 10000, paymentStatus = PaymentStatus.PAID, orderStatus = OrderStatus.DELIVERED),
            makeOrder("2", totalKz = 5000, paymentStatus = PaymentStatus.PAID, orderStatus = OrderStatus.CANCELLED),
            makeOrder("3", totalKz = 8000, paymentStatus = PaymentStatus.AWAITING_CONFIRMATION, orderStatus = OrderStatus.PLACED),
            makeOrder("4", totalKz = 4000, paymentStatus = PaymentStatus.PAID, orderStatus = OrderStatus.ACCEPTED)
        )
        val payouts = listOf(
            PayoutRequest(id = "p1", amountKz = 3000, status = PayoutStatus.PAID),
            PayoutRequest(id = "p2", amountKz = 2000, status = PayoutStatus.PENDING),
            PayoutRequest(id = "p3", amountKz = 5000, status = PayoutStatus.REJECTED)
        )
        // Paid non-cancelled = 14000; reserved/paid = 3000 + 2000 = 5000 -> available = 9000
        assertEquals(9000, RankingEngine.computeAvailablePayoutKz(orders, payouts))
    }

    @Test
    fun storefrontComplianceReady_requiresContractAndAllFiveDocuments() {
        val allDocs = PartnerDocType.requiredTypes.map { type ->
            SubmittedPartnerDocument(type = type, fileName = "${type.name}.pdf", uriString = "content://docs/${type.name}")
        }
        val missingContract = makeRestaurant(1, "A", contractAccepted = false, submittedDocsJson = encodePartnerDocs(allDocs))
        val missingOneDoc = makeRestaurant(2, "B", contractAccepted = true, submittedDocsJson = encodePartnerDocs(allDocs.drop(1)))
        val ready = makeRestaurant(3, "C", contractAccepted = true, submittedDocsJson = encodePartnerDocs(allDocs))

        assertFalse(isStorefrontComplianceReady(missingContract))
        assertFalse(isStorefrontComplianceReady(missingOneDoc))
        assertTrue(isStorefrontComplianceReady(ready))
    }
}
