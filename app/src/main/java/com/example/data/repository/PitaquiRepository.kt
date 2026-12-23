package com.example.data.repository

import com.example.data.local.PitaquiDao
import com.example.data.local.UserPreferences
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.DishReviewEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RankingEngine
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt
import kotlin.random.Random

class PitaquiRepository(
    private val dao: PitaquiDao,
    private val prefs: UserPreferences
) {
    val restaurants: Flow<List<RestaurantEntity>> = dao.observeAllRestaurants()
    val menuItems: Flow<List<MenuItemEntity>> = dao.observeAllMenuItems()
    val reservations: Flow<List<ReservationEntity>> = dao.observeReservations()
    val promotions: Flow<List<PromotionEntity>> = dao.observePromotions()
    val reviews: Flow<List<ReviewEntity>> = dao.observeAllReviews()
    val dishReviews: Flow<List<DishReviewEntity>> = dao.observeAllDishReviews()
    val favoriteIds: Flow<Set<Long>> = dao.observeFavorites().map { list -> list.map { it.restaurantId }.toSet() }
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val corporateRequests: Flow<List<CorporateRequestEntity>> = dao.observeCorporateRequests()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val subscriptionConfigs: Flow<List<SubscriptionConfigEntity>> = dao.observeSubscriptionConfigs()
    val userProfile: Flow<UserProfile> = prefs.profileFlow

    suspend fun completeOnboardingAsGuest() = prefs.completeOnboardingAsGuest()

    suspend fun signInProfile(fullName: String, email: String, phone: String) =
        prefs.signInProfile(fullName, email, phone)

    suspend fun updateProfile(
        fullName: String,
        email: String,
        phone: String,
        location: String,
        culinaryPreferences: String
    ) = prefs.updateProfile(fullName, email, phone, location, culinaryPreferences)

    suspend fun setLocation(location: String) = prefs.setLocation(location)

    suspend fun setNotificationPrefs(res: Boolean, daily: Boolean, promos: Boolean) =
        prefs.setNotificationPrefs(res, daily, promos)

    suspend fun setDarkMode(enabled: Boolean) = prefs.setDarkMode(enabled)

    suspend fun setCurrency(currencyCode: String) = prefs.setCurrency(currencyCode)

    suspend fun setLanguage(languageCode: String) = prefs.setLanguage(languageCode)

    suspend fun setConsentAccepted(accepted: Boolean) = prefs.setConsentAccepted(accepted)

    suspend fun setTouristMode(enabled: Boolean) = prefs.setTouristMode(enabled)

    suspend fun deleteAccount() {
        dao.clearFavorites()
        dao.clearReservations()
        dao.clearNotifications()
        prefs.deleteAccount()
    }

    suspend fun toggleFavorite(restaurantId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.deleteFavorite(restaurantId)
        else dao.insertFavorite(FavoriteEntity(restaurantId))
    }

    suspend fun recordRestaurantView(restaurantId: Long, currentPeakCsv: String = "") {
        dao.incrementRestaurantViews(restaurantId)
        val updated = RankingEngine.recordPeakSlot(currentPeakCsv, RankingEngine.currentHourOfDay())
        dao.updateRestaurantPeakHours(restaurantId, updated)
    }

    suspend fun adjustRestaurantLikes(restaurantId: Long, liked: Boolean) {
        dao.adjustRestaurantLikes(restaurantId, if (liked) 1 else -1)
    }

    suspend fun incrementRestaurantShares(restaurantId: Long) {
        dao.incrementRestaurantShares(restaurantId)
    }

    suspend fun adjustMenuItemLikes(dishId: Long, liked: Boolean) {
        dao.adjustMenuItemLikes(dishId, if (liked) 1 else -1)
    }

    suspend fun incrementMenuItemShares(dishId: Long) {
        dao.incrementMenuItemShares(dishId)
    }

    suspend fun adjustMenuItemRecommendations(dishId: Long, recommended: Boolean) {
        dao.adjustMenuItemRecommendations(dishId, if (recommended) 1 else -1)
    }

    suspend fun submitDishReview(review: DishReviewEntity) {
        dao.submitDishReviewAtomic(review)
    }

    /**
     * Validates restaurant capacity for the selected date/time slot before creating a reservation.
     * Reservations start as PENDING (never auto-confirmed without validation).
     */
    suspend fun createReservation(
        restaurant: RestaurantEntity,
        guestName: String,
        guestPhone: String,
        dateLabel: String,
        timeSlot: String,
        partySize: Int,
        notes: String
    ): Result<ReservationEntity> {
        if (!restaurant.isApproved || restaurant.isSuspended) {
            return Result.failure(IllegalStateException("Este restaurante não está disponível para reservas."))
        }
        val active = dao.getActiveReservationsForSlot(restaurant.id, dateLabel, timeSlot)
        val reservedSeats = active.sumOf { it.partySize }
        if (reservedSeats + partySize > restaurant.capacity) {
            val remaining = (restaurant.capacity - reservedSeats).coerceAtLeast(0)
            return Result.failure(
                IllegalStateException("Capacidade excedida para as $timeSlot ($remaining lugares disponíveis).")
            )
        }
        val cleanPhone = guestPhone.trim()
        if (cleanPhone.length < 6) {
            return Result.failure(IllegalArgumentException("Indique um número de telefone válido."))
        }
        val code = "PTQ-${Random.nextInt(3000, 9999)}"
        val reservation = ReservationEntity(
            code = code,
            restaurantId = restaurant.id,
            restaurantOwnerUid = restaurant.ownerUid,
            restaurantName = restaurant.name,
            guestName = guestName.trim().ifBlank { "Cliente PITAQUI" },
            guestPhone = cleanPhone,
            dateLabel = dateLabel,
            timeSlot = timeSlot,
            partySize = partySize,
            notes = notes,
            status = ReservationStatus.PENDING.name
        )
        val notif = NotificationEntity(
            title = "Pedido de reserva enviado",
            body = "${restaurant.name} recebeu o pedido $code para $partySize pessoas ($dateLabel às $timeSlot).",
            category = "Reserva",
            timeLabel = "Agora"
        )
        val id = dao.createReservationAtomic(reservation, restaurant.capacity, notif)
        if (id == null) {
            val active = dao.getActiveReservationsForSlot(restaurant.id, dateLabel, timeSlot)
            val remaining = (restaurant.capacity - active.sumOf { it.partySize }).coerceAtLeast(0)
            return Result.failure(
                IllegalStateException("Capacidade excedida para as $timeSlot ($remaining lugares disponíveis).")
            )
        }
        return Result.success(reservation.copy(id = id))
    }

    suspend fun updateReservationStatus(
        reservation: ReservationEntity,
        newStatus: ReservationStatus,
        proposedTime: String? = null
    ) {
        val updatedTime = if (newStatus == ReservationStatus.CONFIRMED && reservation.proposedTimeSlot != null) {
            reservation.proposedTimeSlot
        } else {
            reservation.timeSlot
        }
        dao.updateReservation(
            reservation.copy(
                status = newStatus.name,
                timeSlot = updatedTime,
                proposedTimeSlot = if (newStatus == ReservationStatus.PROPOSED_CHANGE) proposedTime else null
            )
        )
        val notifBody = when (newStatus) {
            ReservationStatus.CONFIRMED -> "${reservation.restaurantName} confirmou a reserva ${reservation.code} às $updatedTime."
            ReservationStatus.PROPOSED_CHANGE -> "${reservation.restaurantName} propôs alterar ${reservation.code} para as ${proposedTime ?: reservation.timeSlot}."
            ReservationStatus.CANCELLED -> "A reserva ${reservation.code} em ${reservation.restaurantName} foi cancelada."
            else -> "Estado da reserva ${reservation.code} actualizado para ${newStatus.label}."
        }
        dao.insertNotification(
            NotificationEntity(
                title = "Actualização de Reserva",
                body = notifBody,
                category = "Reserva",
                timeLabel = "Agora"
            )
        )
    }

    suspend fun submitReview(
        restaurantId: Long,
        authorName: String,
        food: Int,
        service: Int,
        ambiance: Int,
        value: Int,
        comment: String
    ) {
        val overall = ((food + service + ambiance + value) / 4.0 * 10.0).roundToInt() / 10.0
        dao.submitReviewAtomic(
            ReviewEntity(
                restaurantId = restaurantId,
                authorName = authorName.ifBlank { "Cliente Verificado" },
                foodRating = food,
                serviceRating = service,
                ambianceRating = ambiance,
                valueRating = value,
                overallRating = overall,
                comment = comment.trim(),
                verified = true
            )
        )
    }

    suspend fun toggleFlagReview(review: ReviewEntity, actorRole: String) {
        dao.updateReview(review.copy(flagged = !review.flagged))
        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = actorRole,
                action = if (!review.flagged) "Avaliação moderada/oculta" else "Avaliação restaurada",
                target = "Avaliação de ${review.authorName}",
                timeLabel = "Agora"
            )
        )
    }

    suspend fun addMenuItem(item: MenuItemEntity) {
        val finalItem = if (item.isDailyDish && item.autoSoldOut && item.dailyStock <= 0) {
            item.copy(isAvailable = false)
        } else item
        dao.insertMenuItem(finalItem)
        if (finalItem.isDailyDish) {
            dao.insertNotification(
                NotificationEntity(
                    title = "Novo Prato do Dia publicado",
                    body = "${finalItem.restaurantName}: ${finalItem.name} por ${finalItem.priceKz} Kz.",
                    category = "Prato do Dia",
                    timeLabel = "Agora"
                )
            )
        }
    }

    suspend fun updateMenuItem(item: MenuItemEntity) {
        val finalItem = if (item.isDailyDish && item.autoSoldOut && item.dailyStock <= 0) {
            item.copy(isAvailable = false)
        } else item
        dao.updateMenuItem(finalItem)
    }

    suspend fun deleteMenuItem(item: MenuItemEntity) = dao.deleteMenuItem(item)

    suspend fun addPromotion(promo: PromotionEntity) {
        dao.insertPromotion(promo)
        dao.insertNotification(
            NotificationEntity(
                title = "Nova promoção em ${promo.restaurantName}",
                body = "${promo.title} (${promo.discountLabel}) — ${promo.validUntil}.",
                category = "Promoção",
                timeLabel = "Agora"
            )
        )
    }

    suspend fun registerRestaurant(restaurant: RestaurantEntity) {
        dao.insertRestaurant(restaurant.copy(isApproved = false, isSuspended = false, isDemo = false))
        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = "PITAQUI Business",
                action = "Novo restaurante submetido para aprovação",
                target = restaurant.name,
                timeLabel = "Agora"
            )
        )
    }

    suspend fun updateRestaurant(restaurant: RestaurantEntity) {
        dao.updateRestaurant(restaurant)
    }

    suspend fun approveRestaurant(restaurant: RestaurantEntity, actorRole: String) {
        dao.updateRestaurant(restaurant.copy(isApproved = true, isSuspended = false))
        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = actorRole,
                action = "Restaurante aprovado e publicado",
                target = restaurant.name,
                timeLabel = "Agora"
            )
        )
    }

    suspend fun toggleSuspendRestaurant(restaurant: RestaurantEntity, actorRole: String) {
        val suspended = !restaurant.isSuspended
        dao.updateRestaurant(restaurant.copy(isSuspended = suspended))
        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = actorRole,
                action = if (suspended) "Restaurante suspenso" else "Restaurante reactivado",
                target = restaurant.name,
                timeLabel = "Agora"
            )
        )
    }

    suspend fun updateSubscriptionConfig(config: SubscriptionConfigEntity, actorRole: String) {
        dao.updateSubscriptionConfig(config)
        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = actorRole,
                action = "Plano ${config.displayName} actualizado",
                target = "${config.monthlyPriceKz} Kz/mês • Teste ${config.freeTrialDays} dias",
                timeLabel = "Agora"
            )
        )
    }

    suspend fun submitCorporateRequest(req: CorporateRequestEntity) {
        dao.insertCorporateRequest(req)
        dao.insertAuditLog(
            AuditLogEntity(
                actorRole = "PITAQUI Corporate",
                action = "Nova solicitação empresarial B2B",
                target = "${req.companyName} (${req.headcount} pessoas)",
                timeLabel = "Agora"
            )
        )
    }

    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()

    suspend fun markNotificationRead(id: Long) = dao.markNotificationRead(id)
}
