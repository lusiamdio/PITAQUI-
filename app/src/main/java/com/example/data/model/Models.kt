package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

import com.example.util.MarketRegion

object RestaurantCategories {
    val all = listOf(
        "Traditional & Braai",
        "Seafood & Piri-Piri",
        "Steakhouse & Grill",
        "Fast Food",
        "Casual Dining",
        "Pizzeria",
        "Burgers",
        "Cafe & Bakery",
        "Pastries & Desserts",
        "International",
        "Buffet",
        "Catering"
    )
}

object MenuCategories {
    val all = listOf(
        "Starters",
        "Traditional & Braai",
        "Mains & Seafood",
        "Combos",
        "Daily Specials",
        "Desserts",
        "Drinks"
    )
}

object SouthernAfricaLocations {
    val neighborhoods: List<String> = MarketRegion.allNeighborhoods
    val provinces: List<String> = MarketRegion.allProvinces
    val southAfricaNeighborhoods: List<String> = MarketRegion.SOUTH_AFRICA.neighborhoods
    val mozambiqueNeighborhoods: List<String> = MarketRegion.MOZAMBIQUE.neighborhoods
    val angolaNeighborhoods: List<String> = MarketRegion.ANGOLA.neighborhoods
    val southAfricaCities = MarketRegion.southAfricaCities
    val mozambiqueCities = MarketRegion.mozambiqueCities
    val angolaCities = MarketRegion.angolaCities
    val globalCities = MarketRegion.globalCities
    val allCities = MarketRegion.allCities
}

enum class ReservationStatus(val label: String) {
    PENDING("Pendente"),
    CONFIRMED("Confirmada"),
    PROPOSED_CHANGE("Aguardando alteração"),
    CHECKED_IN("Em check-in"),
    COMPLETED("Concluída"),
    CANCELLED("Cancelada"),
    NO_SHOW("Não compareceu")
}

enum class DailyDishAvailability(val label: String) {
    AVAILABLE("Disponível hoje"),
    LOW_STOCK("Últimas unidades"),
    SOLD_OUT("Esgotado")
}

enum class SubscriptionPlan(val label: String) {
    STARTER("Starter"),
    PROFESSIONAL("Professional"),
    PREMIUM("Premium")
}

enum class AdminRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    ADMIN("Administrador"),
    OPERATIONS("Gestor de Operações"),
    FINANCE("Gestor Financeiro"),
    MODERATOR("Moderador")
}

@Entity(tableName = "restaurants")
data class RestaurantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val ownerName: String,
    val phone: String,
    val email: String,
    val nif: String = "",
    val province: String = "Gauteng",
    val municipality: String,
    val neighborhood: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val category: String,
    val specialty: String,
    val description: String,
    val openingHours: String,
    val priceBand: String,
    val avgPriceKz: Int,
    val rating: Double,
    val reviewCount: Int,
    val isOpen: Boolean,
    val isSponsored: Boolean = false,
    val isApproved: Boolean = true,
    val isSuspended: Boolean = false,
    val imageKey: String,
    val capacity: Int = 48,
    val subscriptionPlan: String = SubscriptionPlan.PROFESSIONAL.name,
    val viewsCount: Int = 0,
    val isDemo: Boolean = false,
    val ownerUid: String = "",
    val storefrontTheme: String = StorefrontTheme.CLASSIC.name,
    val tagline: String = "",
    val announcement: String = "",
    val brandColorHex: String = "#FF6B2C",
    val acceptsDelivery: Boolean = true,
    val acceptsPickup: Boolean = true,
    val deliveryFeeKz: Int = 0,
    val minOrderKz: Int = 0,
    val etaMinutes: Int = 30,
    val paymentMethodsCsv: String = "PAYFAST,OZOW,MPESA,EMOLA,CARD,BANK_REFERENCE,CASH",
    val paymentAccountHint: String = "",
    val likesCount: Int = 0,
    val sharesCount: Int = 0,
    val bestTimeToVisit: String = "",
    val peakHoursCsv: String = "",
    val isTouristFriendly: Boolean = false,
    val languagesSpokenCsv: String = "EN,PT",
    val contractAccepted: Boolean = false,
    val contractVersion: String = "",
    val contractAcceptedAtMs: Long = 0L,
    val documentsStatus: String = "MISSING",
    val submittedDocsJson: String = "",
    val adminReviewNote: String = ""
)

@Entity(
    tableName = "menu_items",
    indices = [
        Index(value = ["restaurantId"]),
        Index(value = ["isDailyDish", "isAvailable"])
    ]
)
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val restaurantId: Long,
    val restaurantName: String,
    val category: String,
    val name: String,
    val description: String,
    val priceKz: Int,
    val isAvailable: Boolean = true,
    val ingredients: String = "",
    val allergens: String = "",
    val imageKey: String,
    val isDailyDish: Boolean = false,
    val dailyStock: Int = 0,
    val dailyTimeWindow: String = "11:30 — 15:30",
    val dailyDateLabel: String = "Hoje",
    val autoSoldOut: Boolean = true,
    val isExpired: Boolean = false,
    val viewsCount: Int = 40,
    val likesCount: Int = 0,
    val sharesCount: Int = 0,
    val recommendationsCount: Int = 0,
    val reviewCount: Int = 0,
    val rating: Double = 0.0,
    val isTouristFavorite: Boolean = false
) {
    fun computedAvailability(): DailyDishAvailability {
        if (!isAvailable || isExpired || (isDailyDish && dailyStock <= 0)) {
            return DailyDishAvailability.SOLD_OUT
        }
        return if (isDailyDish && dailyStock <= 5) {
            DailyDishAvailability.LOW_STOCK
        } else {
            DailyDishAvailability.AVAILABLE
        }
    }
}

@Entity(
    tableName = "reservations",
    indices = [
        Index(value = ["restaurantId", "dateLabel", "timeSlot", "status"]),
        Index(value = ["createdAt"])
    ]
)
data class ReservationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val restaurantId: Long,
    val restaurantOwnerUid: String = "",
    val restaurantName: String,
    val guestName: String,
    val guestPhone: String,
    val dateLabel: String,
    val timeSlot: String,
    val partySize: Int,
    val notes: String = "",
    val status: String = ReservationStatus.PENDING.name,
    val proposedTimeSlot: String? = null,
    val instructions: String = "Apresente o código na recepção até 15 minutos após a hora marcada.",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "promotions",
    indices = [Index(value = ["restaurantId", "active"])]
)
data class PromotionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val restaurantId: Long,
    val restaurantName: String,
    val title: String,
    val subtitle: String,
    val promoType: String,
    val discountLabel: String,
    val validUntil: String,
    val active: Boolean = true,
    val imageKey: String
)

@Entity(
    tableName = "reviews",
    indices = [Index(value = ["restaurantId", "flagged", "createdAt"])]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val restaurantId: Long,
    val authorName: String,
    val foodRating: Int,
    val serviceRating: Int,
    val ambianceRating: Int,
    val valueRating: Int,
    val overallRating: Double,
    val comment: String,
    val verified: Boolean = true,
    val flagged: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "dish_reviews",
    indices = [
        Index(value = ["dishId", "createdAt"]),
        Index(value = ["restaurantId", "createdAt"])
    ]
)
data class DishReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dishId: Long,
    val restaurantId: Long,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val recommended: Boolean = true,
    val bestTimeSlot: String = "LUNCH",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val restaurantId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["isRead", "createdAt"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String,
    val timeLabel: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "corporate_requests",
    indices = [Index(value = ["status", "createdAt"])]
)
data class CorporateRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyName: String,
    val contactName: String,
    val phone: String,
    val serviceType: String,
    val restaurantName: String,
    val headcount: Int,
    val budgetKz: Int,
    val preferredDate: String,
    val details: String,
    val status: String = "Em análise",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorRole: String,
    val action: String,
    val target: String,
    val timeLabel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subscription_configs")
data class SubscriptionConfigEntity(
    @PrimaryKey val planKey: String,
    val displayName: String,
    val monthlyPriceKz: Int,
    val freeTrialDays: Int,
    val summary: String
)

data class UserProfile(
    val isOnboardingDone: Boolean = false,
    val isSignedIn: Boolean = false,
    val isGuest: Boolean = true,
    val fullName: String = "Guest",
    val email: String = "",
    val phone: String = "",
    val preferredLocation: String = "Sandton — Johannesburg",
    val culinaryPreferences: String = "",
    val notifyReservations: Boolean = true,
    val notifyDailyDishes: Boolean = true,
    val notifyPromotions: Boolean = true,
    val darkMode: Boolean = false,
    val currency: String = "ZAR",
    val language: String = "",
    val consentAccepted: Boolean = false,
    val isTouristMode: Boolean = false
)

data class AiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val suggestedRestaurants: List<RestaurantEntity> = emptyList(),
    val suggestedDishes: List<MenuItemEntity> = emptyList(),
    val googleMapsSources: List<GoogleMapsSource> = emptyList(),
    val isPlaceholderResponse: Boolean = false
)
