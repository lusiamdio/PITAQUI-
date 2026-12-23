package com.example.data.remote

import androidx.annotation.Keep
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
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
    val ratingAvg: Double,
    val reviewCount: Int,
    val isOpen: Boolean,
    val isSponsored: Boolean,
    val storefrontTheme: String,
    val deliveryFeeKz: Int,
    val etaMinutes: Int,
    val heroImageUrl: String? = null
)

@Keep
data class RemoteDailyDishDto(
    val dishId: Long,
    val restaurantId: Long,
    val restaurantName: String,
    val neighborhood: String,
    val dishName: String,
    val description: String,
    val priceKz: Int,
    val dailyStock: Int,
    val dailyTimeWindow: String,
    val availabilityStatus: String,
    val imageUrl: String? = null
)

@Keep
data class CreateOrderItemRequest(
    val menuItemId: Long,
    val quantity: Int,
    val specialNotes: String = ""
)

@Keep
data class CreateOrderRequest(
    val restaurantId: Long,
    val fulfillmentType: String,
    val customerName: String,
    val customerPhoneE164: String,
    val deliveryAddress: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val paymentMethod: String,
    val paymentReference: String? = null,
    val notes: String = "",
    val items: List<CreateOrderItemRequest>
)

@Keep
data class RemoteOrderDto(
    val id: String,
    val orderCode: String,
    val restaurantId: Long,
    val orderStatus: String,
    val paymentStatus: String,
    val subtotalKz: Int,
    val deliveryFeeKz: Int,
    val discountKz: Int,
    val totalKz: Int,
    val etaMinutes: Int,
    val courierName: String? = null,
    val courierPhone: String? = null,
    val courierLat: Double? = null,
    val courierLng: Double? = null,
    val remainingKm: Double? = null
)

@Keep
data class CourierLocationPingRequest(
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Double? = null,
    val speedKmh: Double? = null,
    val accuracyM: Double? = null
)

@Keep
data class CourierLocationPingResponse(
    val orderId: String,
    val updatedEtaMinutes: Int?
)

@Keep
data class UpdateOrderStatusRequest(
    val orderStatus: String,
    val etaMinutes: Int? = null,
    val cancellationReason: String? = null
)

@Keep
data class CreateReservationRequest(
    val restaurantId: Long,
    val guestName: String,
    val guestPhoneE164: String,
    val reservationDate: String,
    val timeSlot: String,
    val partySize: Int,
    val notes: String = ""
)

@Keep
data class RemoteReservationDto(
    val id: String,
    val code: String,
    val status: String,
    val reservationDate: String,
    val timeSlot: String,
    val partySize: Int
)

@Keep
data class MulticaixaCheckoutRequest(
    val orderId: String? = null,
    val reservationId: String? = null,
    val amountKz: Int,
    val phoneNumberE164: String
)

@Keep
data class MulticaixaCheckoutResponse(
    val paymentId: String,
    val paymentReference: String,
    val entityCode: String,
    val expiresAtIso: String,
    val status: String
)

@Keep
data class RegisterDeviceTokenRequest(
    val fcmToken: String,
    val platform: String = "ANDROID",
    val language: String = "en",
    val appVersion: String? = null
)

@Keep
data class PresignedUploadResponse(
    val uploadUrl: String,
    val publicAssetUrl: String,
    val expiresInSeconds: Int
)

/**
 * Production REST API contract for the PostgreSQL 16 + PostGIS 3.4 backend
 * (see backend/schema_postgres_postgis.sql).
 *
 * Security notes:
 * - Always pass a short-lived Firebase ID token via Authorization: Bearer <jwt>.
 * - Always supply a client-generated UUID in Idempotency-Key for mutating
 *   checkout/order requests to guarantee exactly-once processing.
 */
interface PitaquiApiService {
    @GET("restaurants")
    suspend fun listRestaurantsNearby(
        @Query("lat") latitude: Double,
        @Query("lng") longitude: Double,
        @Query("radiusKm") radiusKm: Double = 10.0,
        @Query("category") category: String? = null,
        @Query("q") search: String? = null,
        @Query("limit") limit: Int = 30
    ): List<RemoteRestaurantDto>

    @GET("daily-dishes")
    suspend fun listLiveDailyDishes(
        @Query("date") isoDate: String? = null,
        @Query("restaurantId") restaurantId: Long? = null
    ): List<RemoteDailyDishDto>

    @POST("orders")
    suspend fun createOrder(
        @Header("Authorization") bearerToken: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateOrderRequest
    ): RemoteOrderDto

    @GET("orders/{orderId}")
    suspend fun getOrder(
        @Header("Authorization") bearerToken: String,
        @Path("orderId") orderId: String
    ): RemoteOrderDto

    @PATCH("orders/{orderId}/status")
    suspend fun updateOrderStatus(
        @Header("Authorization") bearerToken: String,
        @Path("orderId") orderId: String,
        @Body request: UpdateOrderStatusRequest
    ): RemoteOrderDto

    @POST("orders/{orderId}/location")
    suspend fun pushCourierLocation(
        @Header("Authorization") bearerToken: String,
        @Path("orderId") orderId: String,
        @Body request: CourierLocationPingRequest
    ): CourierLocationPingResponse

    @POST("reservations")
    suspend fun createReservation(
        @Header("Authorization") bearerToken: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateReservationRequest
    ): RemoteReservationDto

    @POST("payments/multicaixa-express/checkout")
    suspend fun initMulticaixaCheckout(
        @Header("Authorization") bearerToken: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: MulticaixaCheckoutRequest
    ): MulticaixaCheckoutResponse

    @POST("devices/token")
    suspend fun registerDeviceToken(
        @Header("Authorization") bearerToken: String,
        @Body request: RegisterDeviceTokenRequest
    )

    @POST("media/presign/{folder}")
    suspend fun createPresignedUploadUrl(
        @Header("Authorization") bearerToken: String,
        @Path("folder") folder: String,
        @Query("contentType") contentType: String
    ): PresignedUploadResponse
}
