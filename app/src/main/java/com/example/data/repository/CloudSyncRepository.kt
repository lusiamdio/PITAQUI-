package com.example.data.repository

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.AuditLogEntity
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.ReviewEntity
import com.example.data.model.SubscriptionConfigEntity
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val preferredLocation: String = "Sandton — Johannesburg",
    val culinaryPreferences: String = "",
    val role: String = "CONSUMER",
    val currency: String = "ZAR",
    val apdConsentAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudReservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val restaurantId: Long = 0L,
    val restaurantOwnerUid: String = "",
    val restaurantName: String = "",
    val guestName: String = "",
    val guestPhone: String = "",
    val dateLabel: String = "",
    val timeSlot: String = "",
    val partySize: Long = 2L,
    val notes: String = "",
    val status: String = ReservationStatus.PENDING.name,
    val proposedTimeSlot: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCorporateRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companyName: String = "",
    val contactName: String = "",
    val phone: String = "",
    val serviceType: String = "",
    val restaurantName: String = "",
    val headcount: Long = 10L,
    val budgetKz: Long = 0L,
    val preferredDate: String = "",
    val details: String = "",
    val status: String = "Under review",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): CorporateRequestEntity = CorporateRequestEntity(
        id = kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L),
        companyName = companyName,
        contactName = contactName,
        phone = phone,
        serviceType = serviceType,
        restaurantName = restaurantName,
        headcount = headcount.toInt().coerceAtLeast(1),
        budgetKz = budgetKz.toInt().coerceAtLeast(0),
        preferredDate = preferredDate,
        details = details,
        status = status.ifBlank { "Under review" }
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val target: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): AuditLogEntity {
        val ms = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val timeFmt = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault()).format(java.util.Date(ms))
        return AuditLogEntity(
            id = kotlin.math.abs(id.hashCode().toLong()).coerceAtLeast(1L),
            actorRole = actorRole,
            action = action,
            target = target,
            timeLabel = timeFmt
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudSubscriptionConfig(
    @DocumentId val id: String = "",
    val planKey: String = "",
    val displayName: String = "",
    val monthlyPriceKz: Long = 0L,
    val freeTrialDays: Long = 0L,
    val summary: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): SubscriptionConfigEntity = SubscriptionConfigEntity(
        planKey = planKey.ifBlank { id },
        displayName = displayName,
        monthlyPriceKz = monthlyPriceKz.toInt().coerceAtLeast(0),
        freeTrialDays = freeTrialDays.toInt().coerceAtLeast(0),
        summary = summary
    )
}

enum class AppRole(val label: String) {
    CONSUMER("Consumidor"),
    BUSINESS("Parceiro Business"),
    CORPORATE("Corporate B2B"),
    ADMIN("Super Admin");

    companion object {
        fun fromRaw(raw: String?): AppRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CONSUMER
    }
}

class CloudSyncRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val profileSyncMutex = Mutex()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Inicie sessão com Google para sincronizar na nuvem.")

    suspend fun ensureUserProfile(
        preferredDisplayName: String = "",
        preferredPhone: String = "",
        preferredLocation: String = "",
        preferBusinessRole: Boolean = false,
        acceptConsent: Boolean = false
    ): Result<CloudUserProfile> = profileSyncMutex.withLock {
        val user = auth.currentUser ?: return@withLock Result.failure(IllegalStateException("Não autenticado"))
        val uid = user.uid
        val path = "users/$uid"
        val displayName = preferredDisplayName.trim()
            .ifBlank { user.displayName?.trim().orEmpty() }
            .ifBlank { "PITAQUI Guest" }
            .take(100)
        val email = (user.email ?: "").take(160)
        val phone = preferredPhone.trim()
            .ifBlank { user.phoneNumber?.trim().orEmpty() }
            .take(32)
        val location = preferredLocation.trim()
            .ifBlank { "Sandton — Johannesburg" }
            .take(100)
        val bootstrapAdmin = isBootstrapAdmin()
        try {
            val docRef = db.collection("users").document(uid)
            // Atomic server read-before-create prevents racing set() calls from turning into
            // illegal updates that touch immutable createdAt fields.
            val profile = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    val existing = snap.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val existingRole = existing?.role ?: AppRole.CONSUMER.name
                    val shouldUpgradeToBusiness =
                        preferBusinessRole && existingRole == AppRole.CONSUMER.name
                    val nextName = preferredDisplayName.trim().take(100)
                    val nextPhone = preferredPhone.trim().take(32)
                    val nextLoc = preferredLocation.trim().take(100)
                    val updates = mutableMapOf<String, Any>()
                    if (nextName.isNotBlank() && nextName != existing?.fullName) updates["fullName"] = nextName
                    if (nextPhone.isNotBlank() && nextPhone != existing?.phone) updates["phone"] = nextPhone
                    if (nextLoc.isNotBlank() && nextLoc != existing?.preferredLocation) updates["preferredLocation"] = nextLoc
                    if (acceptConsent && existing?.apdConsentAt == null) updates["apdConsentAt"] = FieldValue.serverTimestamp()
                    if (shouldUpgradeToBusiness) updates["role"] = AppRole.BUSINESS.name
                    if (updates.isNotEmpty()) {
                        updates["updatedAt"] = FieldValue.serverTimestamp()
                        tx.update(docRef, updates)
                    }
                    val finalRole = when {
                        bootstrapAdmin -> AppRole.ADMIN.name
                        shouldUpgradeToBusiness -> AppRole.BUSINESS.name
                        else -> existingRole
                    }
                    (existing ?: CloudUserProfile(id = uid, userId = uid)).copy(
                        fullName = if (nextName.isNotBlank()) nextName else (existing?.fullName ?: displayName),
                        phone = if (nextPhone.isNotBlank()) nextPhone else (existing?.phone ?: phone),
                        preferredLocation = if (nextLoc.isNotBlank()) nextLoc else (existing?.preferredLocation ?: location),
                        role = finalRole
                    )
                } else {
                    val targetRole = if (preferBusinessRole) AppRole.BUSINESS.name else AppRole.CONSUMER.name
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "fullName" to displayName,
                        "email" to email,
                        "phone" to phone,
                        "preferredLocation" to location,
                        "culinaryPreferences" to "",
                        "role" to targetRole,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (acceptConsent) {
                        payload["apdConsentAt"] = FieldValue.serverTimestamp()
                    }
                    tx.set(docRef, payload)
                    CloudUserProfile(
                        id = uid,
                        userId = uid,
                        fullName = displayName,
                        email = email,
                        phone = phone,
                        preferredLocation = location,
                        role = if (bootstrapAdmin) AppRole.ADMIN.name else targetRole
                    )
                }
            }.await()
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun upgradeToBusinessPartner(
        displayName: String = "",
        phone: String = "",
        preferredLocation: String = ""
    ): Result<AppRole> = ensureUserProfile(
        preferredDisplayName = displayName,
        preferredPhone = phone,
        preferredLocation = preferredLocation,
        preferBusinessRole = true,
        acceptConsent = true
    ).map { profile ->
        AppRole.fromRaw(profile.role).let { role ->
            if (isBootstrapAdmin()) AppRole.ADMIN else role
        }
    }

    fun isBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals("simao.lusimadio@gmail.com", ignoreCase = true)
    }

    fun observeMyReservations(): Flow<List<CloudReservation>> = flow {
        val uid = requireUserId()
        val path = "reservations"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(CloudReservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRestaurantReservations(ownerUid: String): Flow<List<CloudReservation>> = flow {
        if (ownerUid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "reservations"
        emitAll(
            db.collection(path)
                .whereEqualTo("restaurantOwnerUid", ownerUid)
                .snapshots()
                .map { snap -> snap.toObjects(CloudReservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    suspend fun updateCloudReservationStatus(
        reservationId: String,
        newStatus: ReservationStatus,
        proposedTimeSlot: String? = null
    ): Result<Unit> {
        val path = "reservations/$reservationId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (proposedTimeSlot != null) {
                updates["proposedTimeSlot"] = proposedTimeSlot.take(16)
            }
            if (newStatus == ReservationStatus.CONFIRMED && proposedTimeSlot != null) {
                updates["timeSlot"] = proposedTimeSlot.take(16)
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

    suspend fun syncReservationCreate(res: ReservationEntity): Result<String> {
        val path = "reservations"
        return try {
            val uid = requireUserId()
            val cleanPhone = res.guestPhone.trim()
            require(cleanPhone.length >= 6) { "Indique um número de telefone válido." }
            val docRef = db.collection(path).document()
            val payload = mapOf(
                "userId" to uid,
                "code" to res.code,
                "restaurantId" to res.restaurantId,
                "restaurantOwnerUid" to res.restaurantOwnerUid.take(128),
                "restaurantName" to res.restaurantName,
                "guestName" to res.guestName.take(100),
                "guestPhone" to cleanPhone.take(32),
                "dateLabel" to res.dateLabel.take(40),
                "timeSlot" to res.timeSlot.take(16),
                "partySize" to res.partySize.coerceIn(1, 50),
                "notes" to res.notes.take(400),
                "status" to ReservationStatus.PENDING.name,
                "proposedTimeSlot" to res.proposedTimeSlot,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncReviewCreate(review: ReviewEntity): Result<Unit> {
        val path = "reviews"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "restaurantId" to review.restaurantId,
                "authorName" to review.authorName.take(100),
                "foodRating" to review.foodRating.coerceIn(1, 5),
                "serviceRating" to review.serviceRating.coerceIn(1, 5),
                "ambianceRating" to review.ambianceRating.coerceIn(1, 5),
                "valueRating" to review.valueRating.coerceIn(1, 5),
                "overallRating" to review.overallRating.coerceIn(1.0, 5.0),
                "comment" to review.comment.ifBlank { "Great experience!" }.take(800),
                "flagged" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCorporateRequest(req: CorporateRequestEntity): Result<Unit> {
        val path = "corporate_requests"
        return try {
            val uid = requireUserId()
            val cleanPhone = req.phone.trim()
            require(cleanPhone.length >= 6) { "Indique um número de telefone válido." }
            val payload = mapOf(
                "userId" to uid,
                "companyName" to req.companyName.take(140),
                "contactName" to req.contactName.take(100),
                "phone" to cleanPhone.take(32),
                "serviceType" to req.serviceType.take(80),
                "restaurantName" to req.restaurantName.take(140),
                "headcount" to req.headcount.coerceIn(1, 5000),
                "budgetKz" to req.budgetKz.coerceAtLeast(0),
                "preferredDate" to req.preferredDate.take(60),
                "details" to req.details.take(800),
                "status" to "Em análise",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCloudFavorite(restaurantId: Long, save: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val path = "users/$uid/favorites/$restaurantId"
        return try {
            val ref = db.collection("users").document(uid).collection("favorites").document(restaurantId.toString())
            if (save) {
                ref.set(
                    mapOf(
                        "restaurantId" to restaurantId.toString(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logAdminAction(actorRole: String, action: String, target: String): Result<Unit> {
        val path = "audit_logs"
        return try {
            val uid = requireUserId()
            db.collection(path).document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorRole" to actorRole.take(60),
                    "action" to action.take(200),
                    "target" to target.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCorporateRequests(isAdmin: Boolean, uid: String): Flow<List<CorporateRequestEntity>> = flow {
        val path = "corporate_requests"
        val query = if (isAdmin) db.collection(path) else db.collection(path).whereEqualTo("userId", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CloudCorporateRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .map { it.toEntity() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeAuditLogsForAdmin(): Flow<List<AuditLogEntity>> = flow {
        val path = "audit_logs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .map { it.toEntity() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    suspend fun updateCloudUserProfile(
        fullName: String,
        email: String,
        phone: String,
        preferredLocation: String,
        culinaryPreferences: String
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val cleanName = fullName.trim().ifBlank { user.displayName?.trim().orEmpty() }.ifBlank { "PITAQUI Guest" }.take(100)
            val updates = mapOf<String, Any>(
                "fullName" to cleanName,
                "email" to email.trim().take(160),
                "phone" to phone.trim().take(32),
                "preferredLocation" to preferredLocation.trim().take(100),
                "culinaryPreferences" to culinaryPreferences.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes the signed-in user's private cloud profile + favorites subcollection and removes
     * their Firebase Auth account (Google Play Account Deletion policy).
     * Never fakes success when Firebase requires recent re-authentication.
     */
    suspend fun deleteCloudAccount(): Result<Unit> {
        val user = auth.currentUser ?: return Result.success(Unit)
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val favsSnap = db.collection("users").document(uid).collection("favorites").get().await()
            if (!favsSnap.isEmpty) {
                val batch = db.batch()
                favsSnap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            db.document(path).delete().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(
                IllegalStateException("For your security, please sign out, sign in with Google again, and retry account deletion.")
            )
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSubscriptionConfigs(): Flow<List<SubscriptionConfigEntity>> = flow {
        val path = "subscription_configs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudSubscriptionConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun upsertSubscriptionConfig(config: SubscriptionConfigEntity): Result<Unit> {
        val cleanKey = config.planKey.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
        val path = "subscription_configs/$cleanKey"
        return try {
            requireUserId()
            val payload = mapOf<String, Any>(
                "planKey" to cleanKey,
                "displayName" to config.displayName.trim().take(80),
                "monthlyPriceKz" to config.monthlyPriceKz.coerceIn(0, 10_000_000),
                "freeTrialDays" to config.freeTrialDays.coerceIn(0, 365),
                "summary" to config.summary.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
