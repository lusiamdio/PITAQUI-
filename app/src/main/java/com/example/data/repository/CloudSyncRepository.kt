package com.example.data.repository

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.CorporateRequestEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.ReservationStatus
import com.example.data.model.ReviewEntity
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
    val preferredLocation: String = "Definir localização",
    val culinaryPreferences: String = "",
    val role: String = "CONSUMER",
    val currency: String = "AOA",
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

    suspend fun ensureUserProfile(): Result<CloudUserProfile> = profileSyncMutex.withLock {
        val user = auth.currentUser ?: return@withLock Result.failure(IllegalStateException("Não autenticado"))
        val uid = user.uid
        val path = "users/$uid"
        val displayName = user.displayName?.trim().orEmpty().ifBlank { "Cliente PITAQUI" }.take(100)
        val email = (user.email ?: "").take(160)
        val phone = user.phoneNumber?.trim().orEmpty().take(32)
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
                    val role = if (bootstrapAdmin) AppRole.ADMIN.name else (existing?.role ?: AppRole.CONSUMER.name)
                    (existing ?: CloudUserProfile(id = uid, userId = uid)).copy(role = role)
                } else {
                    val payload = mapOf(
                        "userId" to uid,
                        "fullName" to displayName,
                        "email" to email,
                        "phone" to phone,
                        "preferredLocation" to "Definir localização",
                        "culinaryPreferences" to "",
                        "role" to AppRole.CONSUMER.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(docRef, payload)
                    CloudUserProfile(
                        id = uid,
                        userId = uid,
                        fullName = displayName,
                        email = email,
                        phone = phone,
                        role = if (bootstrapAdmin) AppRole.ADMIN.name else AppRole.CONSUMER.name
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
                "comment" to review.comment.ifBlank { "Boa experiência!" }.take(800),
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
}
