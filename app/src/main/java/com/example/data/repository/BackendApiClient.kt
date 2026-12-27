package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.config.RuntimeConfig
import com.example.data.model.PartnerDocType
import com.example.data.model.PayoutMethod
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val MAX_UPLOAD_BYTES = 10 * 1024 * 1024 // 10 MB

data class BackendHealth(
    val ok: Boolean,
    val stripeConfigured: Boolean,
    val stripeWebhookConfigured: Boolean,
    val payfastConfigured: Boolean = false,
    val ozowConfigured: Boolean = false,
    val mpesaConfigured: Boolean = false,
    val emolaConfigured: Boolean = false,
    val multicaixaConfigured: Boolean,
    val firebaseAuthConfigured: Boolean,
    val storageReady: Boolean
)

data class CloudUploadedDoc(
    val docId: String,
    val cloudUrl: String,
    val checksumSha256: String,
    val sizeBytes: Long,
    val mimeType: String,
    val fileName: String
)

data class StripeIntentResponse(
    val paymentIntentId: String,
    val clientSecret: String,
    val publishableKey: String,
    val status: String
)

data class MulticaixaInitiatedResponse(
    val paymentReference: String,
    val status: String
)

data class GatewayInitiatedResponse(
    val paymentReference: String,
    val redirectUrl: String = "",
    val status: String = "AWAITING_CONFIRMATION"
)

/**
 * Authenticated OkHttp client connecting Android to the hosted PITAQUI backend (/backend/server).
 * Attaches the user's real Firebase Auth ID token — never holds private Stripe, Multicaixa, or DB keys.
 */
class BackendApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun baseUrl(): String =
        RuntimeConfig.apiBaseUrl.trim().trimEnd('/').removeSuffix("/v1")

    val isBackendConfigured: Boolean
        get() = baseUrl().startsWith("https://") && !baseUrl().contains("PLACEHOLDER")

    private suspend fun requireIdToken(): String {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google before connecting to payment or document services.")
        return user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not obtain Firebase ID token.")
    }

    suspend fun fetchHealth(): Result<BackendHealth> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/v1/health")
                .get()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw IllegalStateException("Backend health check failed (HTTP ${res.code})")
                val obj = JSONObject(raw)
                BackendHealth(
                    ok = obj.optBoolean("ok", false),
                    stripeConfigured = obj.optBoolean("stripeConfigured", false),
                    stripeWebhookConfigured = obj.optBoolean("stripeWebhookConfigured", false),
                    payfastConfigured = obj.optBoolean("payfastConfigured", false),
                    ozowConfigured = obj.optBoolean("ozowConfigured", false),
                    mpesaConfigured = obj.optBoolean("mpesaConfigured", false),
                    emolaConfigured = obj.optBoolean("emolaConfigured", false),
                    multicaixaConfigured = obj.optBoolean("multicaixaConfigured", false),
                    firebaseAuthConfigured = obj.optBoolean("firebaseAuthConfigured", false),
                    storageReady = obj.optBoolean("storageReady", false)
                )
            }
        }
    }

    suspend fun uploadComplianceDocument(
        context: Context,
        uri: Uri,
        restaurantId: Long,
        docType: PartnerDocType,
        fileName: String,
        mimeType: String
    ): Result<CloudUploadedDoc> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isBackendConfigured) {
                throw IllegalStateException("Backend URL not configured. Set PITAQUI_API_BASE_URL in Settings → Secrets.")
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val data = stream.readBytes()
                if (data.size > MAX_UPLOAD_BYTES) {
                    throw IllegalArgumentException("Compliance document exceeds the 10 MB limit.")
                }
                data
            } ?: throw IllegalStateException("Unable to read selected document.")

            if (bytes.isEmpty()) throw IllegalArgumentException("Selected document is empty.")

            val safeMime = mimeType.lowercase().ifBlank { "application/pdf" }
            require(safeMime in setOf("application/pdf", "image/jpeg", "image/png", "image/webp")) {
                "Only PDF, JPEG, PNG, and WEBP compliance documents are supported."
            }

            val token = requireIdToken()
            val payload = JSONObject()
                .put("restaurantId", restaurantId.coerceAtLeast(1L))
                .put("docType", docType.name)
                .put("fileName", fileName.take(120))
                .put("mimeType", safeMime)
                .put("contentBase64", Base64.encodeToString(bytes, Base64.NO_WRAP))

            val req = Request.Builder()
                .url("${baseUrl()}/v1/compliance-docs/upload")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!res.isSuccessful) {
                    throw IllegalStateException(obj.optString("error").ifBlank { "Upload failed (HTTP ${res.code})" })
                }
                val resolvedUrl = obj.optString("cloudUrl").let { u ->
                    if (u.startsWith("/")) "${baseUrl()}$u" else u
                }
                CloudUploadedDoc(
                    docId = obj.optString("docId"),
                    cloudUrl = resolvedUrl,
                    checksumSha256 = obj.optString("checksumSha256"),
                    sizeBytes = obj.optLong("sizeBytes", bytes.size.toLong()),
                    mimeType = obj.optString("mimeType", safeMime),
                    fileName = obj.optString("fileName", fileName)
                )
            }
        }
    }

    suspend fun uploadMediaPhoto(
        context: Context,
        uri: Uri,
        restaurantId: Long,
        fileName: String,
        mimeType: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isBackendConfigured) {
                throw IllegalStateException("Backend URL not configured.")
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val data = stream.readBytes()
                if (data.size > 5 * 1024 * 1024) {
                    throw IllegalArgumentException("Image exceeds the 5 MB limit.")
                }
                data
            } ?: throw IllegalStateException("Unable to read selected image.")
            if (bytes.isEmpty()) throw IllegalArgumentException("Selected image is empty.")
            val safeMime = mimeType.lowercase().ifBlank { "image/jpeg" }
            require(safeMime in setOf("image/jpeg", "image/png", "image/webp")) {
                "Only JPEG, PNG, and WEBP images are supported."
            }
            val token = requireIdToken()
            val payload = JSONObject()
                .put("restaurantId", restaurantId.coerceAtLeast(1L))
                .put("fileName", fileName.take(120))
                .put("mimeType", safeMime)
                .put("contentBase64", Base64.encodeToString(bytes, Base64.NO_WRAP))
            val req = Request.Builder()
                .url("${baseUrl()}/v1/media/upload")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!res.isSuccessful) {
                    throw IllegalStateException(obj.optString("error").ifBlank { "Image upload failed (HTTP ${res.code})" })
                }
                val resolvedUrl = obj.optString("cloudUrl").let { u ->
                    if (u.startsWith("/")) "${baseUrl()}$u" else u
                }
                if (resolvedUrl.isBlank()) throw IllegalStateException("Server did not return an image URL.")
                resolvedUrl
            }
        }
    }

    suspend fun createStripePaymentIntent(
        orderId: String,
        restaurantId: Long,
        restaurantOwnerUid: String,
        amountKz: Int,
        currency: String = "zar"
    ): Result<StripeIntentResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireIdToken()
            val payload = JSONObject()
                .put("orderId", orderId)
                .put("restaurantId", restaurantId)
                .put("restaurantOwnerUid", restaurantOwnerUid)
                .put("amountKz", amountKz)
                .put("currency", currency.lowercase())

            val req = Request.Builder()
                .url("${baseUrl()}/v1/payments/stripe/payment-intent")
                .header("Authorization", "Bearer $token")
                .header("Idempotency-Key", "pi_$orderId")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!res.isSuccessful) {
                    throw IllegalStateException(obj.optString("error").ifBlank { "Stripe payment init failed (HTTP ${res.code})" })
                }
                StripeIntentResponse(
                    paymentIntentId = obj.optString("paymentIntentId"),
                    clientSecret = obj.optString("clientSecret"),
                    publishableKey = obj.optString("publishableKey"),
                    status = obj.optString("status")
                )
            }
        }
    }

    suspend fun initiateMulticaixaExpress(
        orderId: String,
        restaurantId: Long,
        restaurantOwnerUid: String,
        amountKz: Int,
        customerPhone: String
    ): Result<MulticaixaInitiatedResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireIdToken()
            val payload = JSONObject()
                .put("orderId", orderId)
                .put("restaurantId", restaurantId)
                .put("restaurantOwnerUid", restaurantOwnerUid)
                .put("amountKz", amountKz)
                .put("customerPhone", customerPhone)

            val req = Request.Builder()
                .url("${baseUrl()}/v1/payments/multicaixa/initiate")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!res.isSuccessful) {
                    throw IllegalStateException(obj.optString("error").ifBlank { "Multicaixa init failed (HTTP ${res.code})" })
                }
                MulticaixaInitiatedResponse(
                    paymentReference = obj.optString("paymentReference"),
                    status = obj.optString("status", "AWAITING_CONFIRMATION")
                )
            }
        }
    }

    suspend fun initiatePayFast(
        orderId: String,
        restaurantId: Long,
        restaurantOwnerUid: String,
        amountKz: Int,
        itemName: String = "PITAQUI Order"
    ): Result<GatewayInitiatedResponse> = initiateGateway(
        path = "/v1/payments/payfast/initiate",
        label = "PayFast",
        payload = JSONObject()
            .put("orderId", orderId)
            .put("restaurantId", restaurantId)
            .put("restaurantOwnerUid", restaurantOwnerUid)
            .put("amountKz", amountKz)
            .put("itemName", itemName)
    )

    suspend fun initiateOzow(
        orderId: String,
        restaurantId: Long,
        restaurantOwnerUid: String,
        amountKz: Int
    ): Result<GatewayInitiatedResponse> = initiateGateway(
        path = "/v1/payments/ozow/initiate",
        label = "Ozow Instant EFT",
        payload = JSONObject()
            .put("orderId", orderId)
            .put("restaurantId", restaurantId)
            .put("restaurantOwnerUid", restaurantOwnerUid)
            .put("amountKz", amountKz)
    )

    suspend fun initiateMpesa(
        orderId: String,
        restaurantId: Long,
        restaurantOwnerUid: String,
        amountKz: Int,
        customerPhone: String
    ): Result<GatewayInitiatedResponse> = initiateGateway(
        path = "/v1/payments/mpesa/initiate",
        label = "M-Pesa Mozambique",
        payload = JSONObject()
            .put("orderId", orderId)
            .put("restaurantId", restaurantId)
            .put("restaurantOwnerUid", restaurantOwnerUid)
            .put("amountKz", amountKz)
            .put("customerPhone", customerPhone)
    )

    suspend fun initiateEmola(
        orderId: String,
        restaurantId: Long,
        restaurantOwnerUid: String,
        amountKz: Int,
        customerPhone: String
    ): Result<GatewayInitiatedResponse> = initiateGateway(
        path = "/v1/payments/emola/initiate",
        label = "e-Mola Mozambique",
        payload = JSONObject()
            .put("orderId", orderId)
            .put("restaurantId", restaurantId)
            .put("restaurantOwnerUid", restaurantOwnerUid)
            .put("amountKz", amountKz)
            .put("customerPhone", customerPhone)
    )

    private suspend fun initiateGateway(
        path: String,
        label: String,
        payload: JSONObject
    ): Result<GatewayInitiatedResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireIdToken()
            val req = Request.Builder()
                .url("${baseUrl()}$path")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!res.isSuccessful) {
                    throw IllegalStateException(obj.optString("error").ifBlank { "$label init failed (HTTP ${res.code})" })
                }
                GatewayInitiatedResponse(
                    paymentReference = obj.optString("paymentReference"),
                    redirectUrl = obj.optString("redirectUrl", ""),
                    status = obj.optString("status", "AWAITING_CONFIRMATION")
                )
            }
        }
    }

    suspend fun requestServerVerifiedPayout(
        restaurantId: Long,
        restaurantName: String,
        amountKz: Int,
        method: PayoutMethod,
        accountHint: String,
        notes: String,
        idempotencyKey: String
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireIdToken()
            val payload = JSONObject()
                .put("restaurantId", restaurantId)
                .put("restaurantName", restaurantName)
                .put("amountKz", amountKz)
                .put("method", method.name)
                .put("accountHint", accountHint)
                .put("notes", notes)

            val req = Request.Builder()
                .url("${baseUrl()}/v1/payouts/request")
                .header("Authorization", "Bearer $token")
                .header("Idempotency-Key", idempotencyKey)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
                if (!res.isSuccessful) {
                    throw IllegalStateException(obj.optString("error").ifBlank { "Payout request rejected (HTTP ${res.code})" })
                }
                obj
            }
        }
    }

    companion object {
        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }
    }
}
