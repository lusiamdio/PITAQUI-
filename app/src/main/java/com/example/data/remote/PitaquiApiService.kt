package com.example.data.remote

import androidx.annotation.Keep
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Keep
data class RemoteRestaurantDto(
    val id: Long,
    val name: String,
    val category: String,
    val neighborhood: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val avgPriceKz: Int,
    val rating: Double,
    val open: Boolean
)

@Keep
data class MulticaixaCheckoutRequest(
    val reservationCode: String,
    val amountKz: Int,
    val phoneNumber: String
)

@Keep
data class MulticaixaCheckoutResponse(
    val paymentReference: String,
    val entityCode: String,
    val expiresAtIso: String,
    val status: String
)

@Keep
data class PresignedUploadResponse(
    val uploadUrl: String,
    val publicAssetUrl: String,
    val expiresInSeconds: Int
)

/**
 * Production REST API contract for the optional self-hosted PostgreSQL + PostGIS backend.
 * Real requests require setting PITAQUI_API_BASE_URL and authenticating via Bearer JWT.
 */
interface PitaquiApiService {
    @GET("restaurants")
    suspend fun listRestaurantsNearby(
        @Query("lat") latitude: Double,
        @Query("lng") longitude: Double,
        @Query("radiusKm") radiusKm: Double = 10.0,
        @Query("category") category: String? = null
    ): List<RemoteRestaurantDto>

    @POST("payments/multicaixa-express/checkout")
    suspend fun initMulticaixaCheckout(
        @Header("Authorization") bearerToken: String,
        @Body request: MulticaixaCheckoutRequest
    ): MulticaixaCheckoutResponse

    @POST("media/presign/{folder}")
    suspend fun createPresignedUploadUrl(
        @Header("Authorization") bearerToken: String,
        @Path("folder") folder: String,
        @Query("contentType") contentType: String
    ): PresignedUploadResponse
}
