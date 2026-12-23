package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlin.math.roundToInt
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.DishReviewEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PitaquiDao {
    // Restaurants
    @Query("SELECT * FROM restaurants ORDER BY isSponsored DESC, rating DESC")
    fun observeAllRestaurants(): Flow<List<RestaurantEntity>>

    @Query("SELECT COUNT(*) FROM restaurants")
    suspend fun countRestaurants(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestaurant(restaurant: RestaurantEntity): Long

    @Update
    suspend fun updateRestaurant(restaurant: RestaurantEntity)

    @Query("UPDATE restaurants SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementRestaurantViews(id: Long)

    @Query("UPDATE restaurants SET rating = :rating, reviewCount = :count WHERE id = :id")
    suspend fun updateRestaurantRating(id: Long, rating: Double, count: Int)

    @Query("UPDATE restaurants SET likesCount = MAX(0, likesCount + :delta) WHERE id = :id")
    suspend fun adjustRestaurantLikes(id: Long, delta: Int)

    @Query("UPDATE restaurants SET sharesCount = sharesCount + 1 WHERE id = :id")
    suspend fun incrementRestaurantShares(id: Long)

    @Query("UPDATE restaurants SET peakHoursCsv = :peakHoursCsv WHERE id = :id")
    suspend fun updateRestaurantPeakHours(id: Long, peakHoursCsv: String)

    // Menu Items & Daily Dishes
    @Query("SELECT * FROM menu_items ORDER BY isDailyDish DESC, priceKz ASC")
    fun observeAllMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items WHERE restaurantId = :restaurantId ORDER BY category ASC, name ASC")
    fun observeMenuByRestaurant(restaurantId: Long): Flow<List<MenuItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Delete
    suspend fun deleteMenuItem(item: MenuItemEntity)

    // Reservations
    @Query("SELECT * FROM reservations ORDER BY createdAt DESC")
    fun observeReservations(): Flow<List<ReservationEntity>>

    @Query("SELECT * FROM reservations WHERE restaurantId = :restaurantId AND dateLabel = :dateLabel AND timeSlot = :timeSlot AND status IN ('PENDING','CONFIRMED','CHECKED_IN')")
    suspend fun getActiveReservationsForSlot(restaurantId: Long, dateLabel: String, timeSlot: String): List<ReservationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReservation(reservation: ReservationEntity): Long

    @Update
    suspend fun updateReservation(reservation: ReservationEntity)

    // Promotions
    @Query("SELECT * FROM promotions ORDER BY active DESC, id DESC")
    fun observePromotions(): Flow<List<PromotionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromotion(promo: PromotionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPromotions(promos: List<PromotionEntity>)

    @Update
    suspend fun updatePromotion(promo: PromotionEntity)

    // Reviews
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE restaurantId = :restaurantId AND flagged = 0 ORDER BY createdAt DESC")
    suspend fun getVisibleReviewsForRestaurant(restaurantId: Long): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviews(reviews: List<ReviewEntity>)

    @Update
    suspend fun updateReview(review: ReviewEntity)

    @Delete
    suspend fun deleteReview(review: ReviewEntity)

    // Dish Reviews & Engagement
    @Query("SELECT * FROM dish_reviews ORDER BY createdAt DESC")
    fun observeAllDishReviews(): Flow<List<DishReviewEntity>>

    @Query("SELECT * FROM dish_reviews WHERE dishId = :dishId ORDER BY createdAt DESC")
    suspend fun getDishReviewsForDish(dishId: Long): List<DishReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDishReview(review: DishReviewEntity): Long

    @Query("UPDATE menu_items SET likesCount = MAX(0, likesCount + :delta) WHERE id = :id")
    suspend fun adjustMenuItemLikes(id: Long, delta: Int)

    @Query("UPDATE menu_items SET sharesCount = sharesCount + 1 WHERE id = :id")
    suspend fun incrementMenuItemShares(id: Long)

    @Query("UPDATE menu_items SET recommendationsCount = MAX(0, recommendationsCount + :delta) WHERE id = :id")
    suspend fun adjustMenuItemRecommendations(id: Long, delta: Int)

    @Query("UPDATE menu_items SET rating = :rating, reviewCount = :count, recommendationsCount = :recommends WHERE id = :id")
    suspend fun updateMenuItemStats(id: Long, rating: Double, count: Int, recommends: Int)

    @Transaction
    suspend fun submitDishReviewAtomic(review: DishReviewEntity) {
        insertDishReview(review)
        val all = getDishReviewsForDish(review.dishId)
        if (all.isNotEmpty()) {
            val avg = (all.map { it.rating.toDouble() }.average() * 10.0).roundToInt() / 10.0
            val recs = all.count { it.recommended }
            updateMenuItemStats(review.dishId, avg, all.size, recs)
        }
    }

    // Favorites
    @Query("SELECT * FROM favorites")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(fav: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE restaurantId = :restaurantId")
    suspend fun deleteFavorite(restaurantId: Long)

    // Notifications
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    // Corporate Requests
    @Query("SELECT * FROM corporate_requests ORDER BY createdAt DESC")
    fun observeCorporateRequests(): Flow<List<CorporateRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCorporateRequest(req: CorporateRequestEntity)

    @Update
    suspend fun updateCorporateRequest(req: CorporateRequestEntity)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    // Subscription Plans
    @Query("SELECT * FROM subscription_configs ORDER BY monthlyPriceKz ASC")
    fun observeSubscriptionConfigs(): Flow<List<SubscriptionConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscriptionConfigs(configs: List<SubscriptionConfigEntity>)

    @Update
    suspend fun updateSubscriptionConfig(config: SubscriptionConfigEntity)

    // Wipe user-scoped data on account deletion
    @Query("DELETE FROM favorites")
    suspend fun clearFavorites()

    @Query("DELETE FROM reservations")
    suspend fun clearReservations()

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()

    @Transaction
    suspend fun createReservationAtomic(
        reservation: ReservationEntity,
        maxCapacity: Int,
        notification: NotificationEntity
    ): Long? {
        val active = getActiveReservationsForSlot(
            reservation.restaurantId,
            reservation.dateLabel,
            reservation.timeSlot
        )
        val reservedSeats = active.sumOf { it.partySize }
        if (reservedSeats + reservation.partySize > maxCapacity) {
            return null
        }
        val id = insertReservation(reservation)
        insertNotification(notification)
        return id
    }

    @Transaction
    suspend fun submitReviewAtomic(review: ReviewEntity) {
        insertReview(review)
        val visible = getVisibleReviewsForRestaurant(review.restaurantId)
        if (visible.isNotEmpty()) {
            val avg = (visible.map { it.overallRating }.average() * 10.0).roundToInt() / 10.0
            updateRestaurantRating(review.restaurantId, avg, visible.size)
        }
    }
}
