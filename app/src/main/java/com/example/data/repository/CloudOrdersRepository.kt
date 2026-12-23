package com.example.data.repository

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.FoodOrder
import com.example.data.model.FulfillmentType
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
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
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class CloudOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val restaurantId: Long = 0L,
    val restaurantOwnerUid: String = "",
    val restaurantName: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val fulfillmentType: String = FulfillmentType.DELIVERY.name,
    val deliveryAddress: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val restaurantLat: Double? = null,
    val restaurantLng: Double? = null,
    val itemsSummary: String = "",
    val itemCount: Long = 1L,
    val subtotalKz: Long = 0L,
    val deliveryFeeKz: Long = 0L,
    val totalKz: Long = 0L,
    val paymentMethod: String = PaymentMethod.MULTICAIXA_EXPRESS.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val orderStatus: String = OrderStatus.PLACED.name,
    val courierName: String = "",
    val courierPhone: String = "",
    val courierLat: Double? = null,
    val courierLng: Double? = null,
    val etaMinutes: Long = 30L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): FoodOrder = FoodOrder(
        id = id,
        userId = userId,
        orderCode = orderCode,
        restaurantId = restaurantId,
        restaurantOwnerUid = restaurantOwnerUid,
        restaurantName = restaurantName,
        customerName = customerName,
        customerPhone = customerPhone,
        fulfillmentType = FulfillmentType.fromRaw(fulfillmentType),
        deliveryAddress = deliveryAddress,
        deliveryLat = deliveryLat,
        deliveryLng = deliveryLng,
        restaurantLat = restaurantLat,
        restaurantLng = restaurantLng,
        itemsSummary = itemsSummary,
        itemCount = itemCount.toInt().coerceAtLeast(1),
        subtotalKz = subtotalKz.toInt().coerceAtLeast(0),
        deliveryFeeKz = deliveryFeeKz.toInt().coerceAtLeast(0),
        totalKz = totalKz.toInt().coerceAtLeast(0),
        paymentMethod = PaymentMethod.fromRaw(paymentMethod),
        paymentStatus = PaymentStatus.fromRaw(paymentStatus),
        paymentReference = paymentReference,
        orderStatus = OrderStatus.fromRaw(orderStatus),
        courierName = courierName,
        courierPhone = courierPhone,
        courierLat = courierLat,
        courierLng = courierLng,
        etaMinutes = etaMinutes.toInt().coerceIn(0, 240),
        notes = notes,
        createdAtMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtMs = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

class CloudOrdersRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to place or manage orders.")

    fun observeCustomerOrders(userId: String): Flow<List<FoodOrder>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.createdAtMs }
                }
                .catch { error ->
                    unwrapError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeRestaurantOrders(ownerUid: String): Flow<List<FoodOrder>> = flow {
        if (ownerUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("restaurantOwnerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.createdAtMs }
                }
                .catch { error ->
                    unwrapError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<FoodOrder>> = flow {
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toDomain() }
                        .sortedByDescending { it.createdAtMs }
                }
                .catch { error ->
                    unwrapError(error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeOrder(orderId: String): Flow<FoodOrder?> = flow {
        if (orderId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "orders/$orderId"
        emitAll(
            db.document(path)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CloudOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toDomain()
                    } else null
                }
                .catch { error ->
                    unwrapError(error, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    suspend fun createOrder(
        restaurantId: Long,
        restaurantOwnerUid: String,
        restaurantName: String,
        restaurantLat: Double?,
        restaurantLng: Double?,
        customerName: String,
        customerPhone: String,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        deliveryLat: Double?,
        deliveryLng: Double?,
        itemsSummary: String,
        itemCount: Int,
        subtotalKz: Int,
        deliveryFeeKz: Int,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        etaMinutes: Int,
        notes: String
    ): Result<FoodOrder> {
        val path = "orders"
        return try {
            val uid = requireUid()
            val cleanPhone = customerPhone.trim()
            require(cleanPhone.length >= 6) { "Enter a valid phone number." }
            require(itemCount >= 1) { "Add at least one item to your order." }
            val cleanName = customerName.trim().ifBlank { auth.currentUser?.displayName ?: "Customer" }.take(100)
            val safeSubtotal = subtotalKz.coerceAtLeast(0)
            val safeFee = if (fulfillmentType == FulfillmentType.DELIVERY) deliveryFeeKz.coerceAtLeast(0) else 0
            val safeTotal = safeSubtotal + safeFee
            val cleanRef = paymentReference.trim().take(120)
            val initialPayStatus = if (cleanRef.isNotBlank() && paymentMethod != PaymentMethod.CASH) {
                PaymentStatus.AWAITING_CONFIRMATION
            } else {
                PaymentStatus.PENDING
            }
            val code = "ORD-${Random.nextInt(1000, 9999)}"
            val docRef = db.collection(path).document()

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "orderCode" to code,
                "restaurantId" to restaurantId,
                "restaurantOwnerUid" to restaurantOwnerUid.take(128),
                "restaurantName" to restaurantName.trim().take(120),
                "customerName" to cleanName,
                "customerPhone" to cleanPhone.take(32),
                "fulfillmentType" to fulfillmentType.name,
                "deliveryAddress" to deliveryAddress.trim().take(240),
                "itemsSummary" to itemsSummary.trim().take(1000),
                "itemCount" to itemCount.coerceIn(1, 200),
                "subtotalKz" to safeSubtotal,
                "deliveryFeeKz" to safeFee,
                "totalKz" to safeTotal,
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to initialPayStatus.name,
                "paymentReference" to cleanRef,
                "orderStatus" to OrderStatus.PLACED.name,
                "etaMinutes" to etaMinutes.coerceIn(5, 240),
                "notes" to notes.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (deliveryLat != null && deliveryLng != null) {
                payload["deliveryLat"] = deliveryLat.coerceIn(-90.0, 90.0)
                payload["deliveryLng"] = deliveryLng.coerceIn(-180.0, 180.0)
            }
            if (restaurantLat != null && restaurantLng != null && (restaurantLat != 0.0 || restaurantLng != 0.0)) {
                payload["restaurantLat"] = restaurantLat.coerceIn(-90.0, 90.0)
                payload["restaurantLng"] = restaurantLng.coerceIn(-180.0, 180.0)
            }
            docRef.set(payload).await()
            Result.success(
                FoodOrder(
                    id = docRef.id,
                    userId = uid,
                    orderCode = code,
                    restaurantId = restaurantId,
                    restaurantOwnerUid = restaurantOwnerUid,
                    restaurantName = restaurantName,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    fulfillmentType = fulfillmentType,
                    deliveryAddress = deliveryAddress,
                    deliveryLat = deliveryLat,
                    deliveryLng = deliveryLng,
                    restaurantLat = restaurantLat,
                    restaurantLng = restaurantLng,
                    itemsSummary = itemsSummary,
                    itemCount = itemCount,
                    subtotalKz = safeSubtotal,
                    deliveryFeeKz = safeFee,
                    totalKz = safeTotal,
                    paymentMethod = paymentMethod,
                    paymentStatus = initialPayStatus,
                    paymentReference = cleanRef,
                    orderStatus = OrderStatus.PLACED,
                    etaMinutes = etaMinutes.coerceIn(5, 240),
                    notes = notes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitPaymentReference(orderId: String, reference: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUid()
            val cleanRef = reference.trim().take(120)
            require(cleanRef.length >= 3) { "Enter a valid payment reference." }
            db.document(path).update(
                mapOf(
                    "paymentReference" to cleanRef,
                    "paymentStatus" to PaymentStatus.AWAITING_CONFIRMATION.name,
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

    suspend fun cancelCustomerOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "orderStatus" to OrderStatus.CANCELLED.name,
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

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus, etaMinutes: Int? = null): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUid()
            val updates = mutableMapOf<String, Any>(
                "orderStatus" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (etaMinutes != null) {
                updates["etaMinutes"] = etaMinutes.coerceIn(0, 240)
            } else if (newStatus == OrderStatus.DELIVERED || newStatus == OrderStatus.CANCELLED) {
                updates["etaMinutes"] = 0
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePaymentStatus(orderId: String, status: PaymentStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUid()
            db.document(path).update(
                mapOf(
                    "paymentStatus" to status.name,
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

    suspend fun updateCourierDispatch(
        orderId: String,
        courierName: String,
        courierPhone: String,
        etaMinutes: Int,
        courierLat: Double? = null,
        courierLng: Double? = null,
        markOutForDelivery: Boolean = false
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUid()
            val updates = mutableMapOf<String, Any>(
                "courierName" to courierName.trim().take(100),
                "courierPhone" to courierPhone.trim().take(32),
                "etaMinutes" to etaMinutes.coerceIn(0, 240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (courierLat != null && courierLng != null) {
                updates["courierLat"] = courierLat.coerceIn(-90.0, 90.0)
                updates["courierLng"] = courierLng.coerceIn(-180.0, 180.0)
            }
            if (markOutForDelivery) {
                updates["orderStatus"] = OrderStatus.OUT_FOR_DELIVERY.name
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun unwrapError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, op, path)
    }
}
