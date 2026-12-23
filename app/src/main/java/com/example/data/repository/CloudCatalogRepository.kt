package com.example.data.repository

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.MenuItemEntity
import com.example.data.model.PromotionEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionPlan
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

@Keep
@IgnoreExtraProperties
data class CloudRestaurant(
    @DocumentId val id: String = "",
    val numericId: Long = 0L,
    val ownerUid: String = "",
    val name: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val email: String = "",
    val nif: String = "",
    val province: String = "",
    val municipality: String = "",
    val neighborhood: String = "",
    val address: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val category: String = "",
    val specialty: String = "",
    val description: String = "",
    val openingHours: String = "",
    val priceBand: String = "",
    val avgPriceKz: Long = 0L,
    val rating: Double = 0.0,
    val reviewCount: Long = 0L,
    val open: Boolean = true,
    val sponsored: Boolean = false,
    val approved: Boolean = false,
    val suspended: Boolean = false,
    val imageKey: String = "hero_luanda",
    val capacity: Long = 40L,
    val subscriptionPlan: String = SubscriptionPlan.PROFESSIONAL.name,
    val viewsCount: Long = 0L,
    val storefrontTheme: String = "CLASSIC",
    val tagline: String = "",
    val announcement: String = "",
    val brandColorHex: String = "#FF6B2C",
    val acceptsDelivery: Boolean = true,
    val acceptsPickup: Boolean = true,
    val deliveryFeeKz: Long = 0L,
    val minOrderKz: Long = 0L,
    val etaMinutes: Long = 30L,
    val paymentMethodsCsv: String = "MULTICAIXA_EXPRESS,BANK_REFERENCE,CARD,CASH",
    val paymentAccountHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): RestaurantEntity = RestaurantEntity(
        id = numericId,
        name = name,
        ownerName = ownerName,
        phone = phone,
        email = email,
        nif = nif,
        province = province,
        municipality = municipality,
        neighborhood = neighborhood,
        address = address,
        latitude = latitude,
        longitude = longitude,
        distanceKm = 0.0,
        category = category,
        specialty = specialty,
        description = description,
        openingHours = openingHours,
        priceBand = priceBand,
        avgPriceKz = avgPriceKz.toInt(),
        rating = rating,
        reviewCount = reviewCount.toInt(),
        isOpen = open,
        isSponsored = sponsored,
        isApproved = approved,
        isSuspended = suspended,
        imageKey = imageKey,
        capacity = capacity.toInt().coerceAtLeast(1),
        subscriptionPlan = subscriptionPlan,
        viewsCount = viewsCount.toInt(),
        isDemo = false,
        ownerUid = ownerUid,
        storefrontTheme = storefrontTheme,
        tagline = tagline,
        announcement = announcement,
        brandColorHex = brandColorHex,
        acceptsDelivery = acceptsDelivery,
        acceptsPickup = acceptsPickup,
        deliveryFeeKz = deliveryFeeKz.toInt().coerceAtLeast(0),
        minOrderKz = minOrderKz.toInt().coerceAtLeast(0),
        etaMinutes = etaMinutes.toInt().coerceIn(5, 240),
        paymentMethodsCsv = paymentMethodsCsv,
        paymentAccountHint = paymentAccountHint
    )
}

@Keep
@IgnoreExtraProperties
data class CloudMenuItem(
    @DocumentId val id: String = "",
    val numericId: Long = 0L,
    val ownerUid: String = "",
    val restaurantId: Long = 0L,
    val restaurantName: String = "",
    val category: String = "",
    val name: String = "",
    val description: String = "",
    val priceKz: Long = 0L,
    val available: Boolean = true,
    val ingredients: String = "",
    val allergens: String = "",
    val imageKey: String = "hero_luanda",
    val dailyDish: Boolean = false,
    val dailyStock: Long = 0L,
    val dailyTimeWindow: String = "11:30 — 15:30",
    val dailyDateLabel: String = "Hoje",
    val autoSoldOut: Boolean = true,
    val expired: Boolean = false,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): MenuItemEntity = MenuItemEntity(
        id = numericId,
        restaurantId = restaurantId,
        restaurantName = restaurantName,
        category = category,
        name = name,
        description = description,
        priceKz = priceKz.toInt(),
        isAvailable = available,
        ingredients = ingredients,
        allergens = allergens,
        imageKey = imageKey,
        isDailyDish = dailyDish,
        dailyStock = dailyStock.toInt(),
        dailyTimeWindow = dailyTimeWindow,
        dailyDateLabel = dailyDateLabel,
        autoSoldOut = autoSoldOut,
        isExpired = expired,
        viewsCount = viewsCount.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudPromotion(
    @DocumentId val id: String = "",
    val numericId: Long = 0L,
    val ownerUid: String = "",
    val restaurantId: Long = 0L,
    val restaurantName: String = "",
    val title: String = "",
    val subtitle: String = "",
    val promoType: String = "",
    val discountLabel: String = "",
    val validUntil: String = "",
    val active: Boolean = true,
    val imageKey: String = "hero_luanda",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): PromotionEntity = PromotionEntity(
        id = numericId,
        restaurantId = restaurantId,
        restaurantName = restaurantName,
        title = title,
        subtitle = subtitle,
        promoType = promoType,
        discountLabel = discountLabel,
        validUntil = validUntil,
        active = active,
        imageKey = imageKey
    )
}

@Keep
@IgnoreExtraProperties
data class CloudReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val restaurantId: Long = 0L,
    val authorName: String = "",
    val foodRating: Long = 5L,
    val serviceRating: Long = 5L,
    val ambianceRating: Long = 5L,
    val valueRating: Long = 5L,
    val overallRating: Double = 5.0,
    val comment: String = "",
    val flagged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): ReviewEntity = ReviewEntity(
        id = abs(id.hashCode().toLong()).coerceAtLeast(1L),
        restaurantId = restaurantId,
        authorName = authorName,
        foodRating = foodRating.toInt(),
        serviceRating = serviceRating.toInt(),
        ambianceRating = ambianceRating.toInt(),
        valueRating = valueRating.toInt(),
        overallRating = overallRating,
        comment = comment,
        verified = true,
        flagged = flagged,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

class CloudCatalogRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Inicie sessão com Google para efectuar esta acção.")

    private fun newNumericId(): Long = System.currentTimeMillis()

    fun observeApprovedRestaurants(): Flow<List<RestaurantEntity>> = flow {
        val path = "restaurants"
        emitAll(
            db.collection(path)
                .whereEqualTo("approved", true)
                .whereEqualTo("suspended", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudRestaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeAllRestaurantsForAdmin(): Flow<List<RestaurantEntity>> = flow {
        val path = "restaurants"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudRestaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeOwnedRestaurants(ownerUid: String): Flow<List<RestaurantEntity>> = flow {
        if (ownerUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "restaurants"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudRestaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeMenuItems(): Flow<List<MenuItemEntity>> = flow {
        val path = "menu_items"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudMenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observePromotions(): Flow<List<PromotionEntity>> = flow {
        val path = "promotions"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudPromotion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeReviews(): Flow<List<ReviewEntity>> = flow {
        val path = "reviews"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<CloudUserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    suspend fun createRestaurant(entity: RestaurantEntity): Result<Long> {
        val path = "restaurants"
        return try {
            val uid = requireUid()
            val numId = if (entity.id > 0L) entity.id else newNumericId()
            val docRef = db.collection(path).document("rest_$numId")
            val payload = mapOf(
                "numericId" to numId,
                "ownerUid" to uid,
                "name" to entity.name.trim().take(120),
                "ownerName" to entity.ownerName.trim().take(100),
                "phone" to entity.phone.trim().take(32),
                "email" to entity.email.trim().take(160),
                "nif" to entity.nif.trim().take(40),
                "province" to entity.province.trim().take(80),
                "municipality" to entity.municipality.trim().take(80),
                "neighborhood" to entity.neighborhood.trim().take(80),
                "address" to entity.address.trim().take(200),
                "latitude" to entity.latitude.coerceIn(-90.0, 90.0),
                "longitude" to entity.longitude.coerceIn(-180.0, 180.0),
                "category" to entity.category.trim().ifBlank { "Restaurantes" }.take(80),
                "specialty" to entity.specialty.trim().take(160),
                "description" to entity.description.trim().take(1000),
                "openingHours" to entity.openingHours.trim().take(80),
                "priceBand" to entity.priceBand.trim().take(60),
                "avgPriceKz" to entity.avgPriceKz.coerceAtLeast(0),
                "rating" to 0.0,
                "reviewCount" to 0,
                "open" to entity.isOpen,
                "sponsored" to false,
                "approved" to false,
                "suspended" to false,
                "imageKey" to entity.imageKey.take(300),
                "capacity" to entity.capacity.coerceIn(1, 2000),
                "subscriptionPlan" to entity.subscriptionPlan.take(40),
                "viewsCount" to 0,
                "storefrontTheme" to entity.storefrontTheme,
                "tagline" to entity.tagline.trim().take(140),
                "announcement" to entity.announcement.trim().take(200),
                "brandColorHex" to entity.brandColorHex.take(7).ifBlank { "#FF6B2C" },
                "acceptsDelivery" to entity.acceptsDelivery,
                "acceptsPickup" to entity.acceptsPickup,
                "deliveryFeeKz" to entity.deliveryFeeKz.coerceIn(0, 500000),
                "minOrderKz" to entity.minOrderKz.coerceIn(0, 5000000),
                "etaMinutes" to entity.etaMinutes.coerceIn(5, 240),
                "paymentMethodsCsv" to entity.paymentMethodsCsv.take(120),
                "paymentAccountHint" to entity.paymentAccountHint.trim().take(160),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(numId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStorefront(entity: RestaurantEntity): Result<Unit> {
        val path = "restaurants/rest_${entity.id}"
        return try {
            requireUid()
            val safeHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(entity.brandColorHex.trim())) {
                entity.brandColorHex.trim().uppercase()
            } else {
                "#FF6B2C"
            }
            db.document(path).update(
                mapOf(
                    "storefrontTheme" to entity.storefrontTheme,
                    "tagline" to entity.tagline.trim().take(140),
                    "announcement" to entity.announcement.trim().take(200),
                    "brandColorHex" to safeHex,
                    "imageKey" to entity.imageKey.take(300),
                    "acceptsDelivery" to entity.acceptsDelivery,
                    "acceptsPickup" to entity.acceptsPickup,
                    "deliveryFeeKz" to entity.deliveryFeeKz.coerceIn(0, 500000),
                    "minOrderKz" to entity.minOrderKz.coerceIn(0, 5000000),
                    "etaMinutes" to entity.etaMinutes.coerceIn(5, 240),
                    "paymentMethodsCsv" to entity.paymentMethodsCsv.take(120),
                    "paymentAccountHint" to entity.paymentAccountHint.trim().take(160),
                    "open" to entity.isOpen,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveRestaurant(numericId: Long): Result<Unit> {
        val path = "restaurants/rest_$numericId"
        return try {
            db.document(path).update(
                mapOf(
                    "approved" to true,
                    "suspended" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSuspendRestaurant(numericId: Long, suspend: Boolean): Result<Unit> {
        val path = "restaurants/rest_$numericId"
        return try {
            db.document(path).update(
                mapOf(
                    "suspended" to suspend,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMenuItem(item: MenuItemEntity): Result<Long> {
        val path = "menu_items"
        return try {
            val uid = requireUid()
            val numId = if (item.id > 0L) item.id else newNumericId()
            val payload = mapOf(
                "numericId" to numId,
                "ownerUid" to uid,
                "restaurantId" to item.restaurantId,
                "restaurantName" to item.restaurantName.trim().take(120),
                "category" to item.category.trim().ifBlank { "Pratos principais" }.take(80),
                "name" to item.name.trim().take(120),
                "description" to item.description.trim().take(800),
                "priceKz" to item.priceKz.coerceAtLeast(0),
                "available" to item.isAvailable,
                "ingredients" to item.ingredients.trim().take(400),
                "allergens" to item.allergens.trim().take(200),
                "imageKey" to item.imageKey.take(300),
                "dailyDish" to item.isDailyDish,
                "dailyStock" to item.dailyStock.coerceIn(0, 10000),
                "dailyTimeWindow" to item.dailyTimeWindow.take(60),
                "dailyDateLabel" to item.dailyDateLabel.take(40),
                "autoSoldOut" to item.autoSoldOut,
                "expired" to item.isExpired,
                "viewsCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(path).document("item_$numId").set(payload).await()
            Result.success(numId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMenuItem(item: MenuItemEntity): Result<Unit> {
        val path = "menu_items/item_${item.id}"
        return try {
            db.document(path).update(
                mapOf(
                    "available" to item.isAvailable,
                    "dailyStock" to item.dailyStock.coerceIn(0, 10000),
                    "autoSoldOut" to item.autoSoldOut,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMenuItem(numericId: Long): Result<Unit> {
        val path = "menu_items/item_$numericId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createPromotion(promo: PromotionEntity): Result<Long> {
        val path = "promotions"
        return try {
            val uid = requireUid()
            val numId = if (promo.id > 0L) promo.id else newNumericId()
            val payload = mapOf(
                "numericId" to numId,
                "ownerUid" to uid,
                "restaurantId" to promo.restaurantId,
                "restaurantName" to promo.restaurantName.trim().take(120),
                "title" to promo.title.trim().take(120),
                "subtitle" to promo.subtitle.trim().take(300),
                "promoType" to promo.promoType.trim().take(60),
                "discountLabel" to promo.discountLabel.trim().take(40),
                "validUntil" to promo.validUntil.trim().take(80),
                "active" to promo.active,
                "imageKey" to promo.imageKey.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(path).document("promo_$numId").set(payload).await()
            Result.success(numId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRole(targetUid: String, newRole: AppRole): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            db.document(path).update(
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCurrencyPreference(currency: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "currency" to currency,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordConsent(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "apdConsentAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreFlowError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, op, path)
    }
}
