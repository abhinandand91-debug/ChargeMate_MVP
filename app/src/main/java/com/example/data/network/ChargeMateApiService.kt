package com.example.data.network

import com.example.data.model.chargemate.EVModel
import com.example.data.model.chargemate.EVProfile
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.*

// Request DTOs
@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class AddStationRequest(
    val stationName: String,
    val address: String,
    val pricePerKwh: Double,
    val isAvailable: Boolean,
    val chargerType: String? = null,
    val powerKw: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val imageUrl: String? = null,
    val description: String? = null,
    val photos: List<String>? = null,
    val amenities: List<String>? = null,
    val is24x7: Boolean? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class UpdatePriceRequest(
    val pricePerKwh: Double,
    val stationName: String? = null,
    val address: String? = null,
    val chargerType: String? = null,
    val powerKw: Double? = null,
    val imageUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isAvailable: Boolean? = null,
    val description: String? = null,
    val photos: List<String>? = null,
    val amenities: List<String>? = null,
    val is24x7: Boolean? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateBookingRequest(
    val stationId: String,
    val selectedKwh: Double,
    val pricePerKwh: Double,
    val chargingMode: String? = null,
    val targetMinutes: Int? = null,
    val targetAmount: Double? = null
)

@JsonClass(generateAdapter = true)
data class UpdateBookingStatusRequest(
    val bookingStatus: String
)

// Response DTOs
@JsonClass(generateAdapter = true)
data class ApiUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class ApiDriverProfile(
    val id: String,
    val vehiclePlate: String,
    val walletBalance: Double
)

@JsonClass(generateAdapter = true)
data class ApiHostProfile(
    val id: String,
    val rating: Double,
    val joinedDate: String
)

@JsonClass(generateAdapter = true)
data class LoginResponse(
    val status: String,
    val token: String?,
    val user: ApiUser?,
    val driverProfile: ApiDriverProfile?,
    val hostProfile: ApiHostProfile?,
    val message: String

)

@JsonClass(generateAdapter = true)
data class ApiMatchDetails(
    val distanceScore: Double,
    val ratingScore: Double,
    val priceScore: Double,
    val reliabilityScore: Double
)

@JsonClass(generateAdapter = true)
data class ApiPendingRevision(
    val id: String,
    val stationName: String? = null,
    val description: String? = null,
    val address: String? = null,
    val pricePerKwh: Double? = null,
    val chargerType: String? = null,
    val powerKw: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val imageUrl: String? = null,
    val photos: List<String>? = null,
    val amenities: List<String>? = null,
    val is24x7: Boolean? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val submittedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiStation(
    val id: String,
    val hostId: String,
    val stationName: String,
    val address: String,
    val pricePerKwh: Double? = null,
    val pricePerHour: Double? = null,
    val isAvailable: Boolean,
    val chargerType: String? = null,
    val powerKw: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val imageUrl: String? = null,
    val description: String? = null,
    val photos: List<String>? = null,
    val amenities: List<String>? = null,
    val is24x7: Boolean? = null,
    val openTime: String? = null,
    val closeTime: String? = null,
    val status: String? = null,
    val rejectionReason: String? = null,
    val pendingRevision: ApiPendingRevision? = null,
    val distance: Double? = null,
    val matchScore: Double? = null,
    val matchDetails: ApiMatchDetails? = null,
    val reasonBadge: String? = null,
    val predictedAvailability: String? = null
)

@JsonClass(generateAdapter = true)
data class TopUpRequest(
    val userId: String,
    val amount: Double
)

@JsonClass(generateAdapter = true)
data class TopUpResponse(
    val success: Boolean? = null,
    val status: String? = null,
    val userId: String? = null,
    val walletBalance: Double,
    val message: String
)

@JsonClass(generateAdapter = true)
data class ToggleIntentResponse(
    val stationId: String,
    val driverId: String,
    val hasIntent: Boolean,
    val intentCount: Int
)

@JsonClass(generateAdapter = true)
data class UpdatePriceResponse(
    val id: String,
    val pricePerKwh: Double? = null,
    val pricePerHour: Double? = null,
    val message: String

)

@JsonClass(generateAdapter = true)
data class ApiBooking(
    val id: String,
    val driverId: String,
    val stationId: String,
    val stationName: String? = null,
    val selectedKwh: Double? = null,
    val selectedHours: Double? = null,
    val pricePerKwh: Double? = null,
    val pricePerHour: Double? = null,
    val totalAmount: Double,
    val bookingStatus: String,
    val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class UpdateBookingStatusResponse(
    val bookingId: String,
    val bookingStatus: String,
    val updatedAt: String?
)

@JsonClass(generateAdapter = true)
data class QrValidationResponse(
    val stationId: String,
    val stationName: String,
    val isAvailable: Boolean,
    val currentLockStatus: String,
    val activeBookingId: String? = null,
    val message: String,
    val queueLength: Int = 0
)

@JsonClass(generateAdapter = true)
data class UpdateStationDetailsResponse(
    val success: Boolean? = null,
    val id: String? = null,
    val pricePerKwh: Double? = null,
    val pricePerHour: Double? = null,
    val stationName: String? = null,
    val address: String? = null,
    val chargerType: String? = null,
    val powerKw: Double? = null,
    val imageUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String? = null,
    val pendingRevision: ApiPendingRevision? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String,
    val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class RegisterResponse(
    val id: String,
    val email: String,
    val name: String,
    val role: String,
    val token: String?
)

@JsonClass(generateAdapter = true)
data class ApiWalletTransaction(
    val id: String,
    val amount: Double,
    val type: String,
    val bookingId: String? = null,
    val createdAt: String
)

// Retrofit Service Interface
interface ChargeMateApiService {

    @POST("api/v1/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<RegisterResponse>

    @GET("api/v1/wallet/transactions")
    suspend fun getWalletTransactions(
        @Header("Authorization") token: String
    ): Response<List<ApiWalletTransaction>>

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @GET("api/v1/driver/stations")
    suspend fun getStations(
        @Header("Authorization") token: String
    ): Response<List<ApiStation>>

    @GET("api/v1/chargers/nearby")
    suspend fun getNearbyChargers(
        @Header("Authorization") token: String,
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radius: Double? = null
    ): Response<List<ApiStation>>

    @GET("api/v1/host/stations")
    suspend fun getHostStations(
        @Header("Authorization") token: String
    ): Response<List<ApiStation>>

    @GET("api/v1/stations/{id}")
    suspend fun getStationById(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<ApiStation>

    @GET("api/v1/stations/{id}/qr-validate")
    suspend fun validateQRCode(
        @Header("Authorization") token: String,
        @Path("id") stationId: String
    ): Response<QrValidationResponse>

    @PATCH("api/v1/host/stations/{id}/publish")
    suspend fun publishStation(
        @Header("Authorization") token: String,
        @Path("id") stationId: String
    ): Response<ApiStation>

    @POST("api/v1/host/stations")
    suspend fun registerStation(
        @Header("Authorization") token: String,
        @Body request: AddStationRequest
    ): Response<ApiStation>

    @PUT("api/v1/host/stations/{id}")
    suspend fun updateStationDetails(
        @Header("Authorization") token: String,
        @Path("id") stationId: String,
        @Body request: UpdatePriceRequest
    ): Response<UpdateStationDetailsResponse>

    @DELETE("api/v1/host/stations/{id}")
    suspend fun deleteStation(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Void>

    @POST("api/v1/bookings")
    suspend fun createBooking(
        @Header("Authorization") token: String,
        @Body request: CreateBookingRequest
    ): Response<ApiBooking>



    @GET("api/v1/bookings")
    suspend fun getBookings(
        @Header("Authorization") token: String
    ): Response<List<ApiBooking>>

    @PATCH("api/v1/bookings/{id}/status")
    suspend fun updateBookingStatus(
        @Header("Authorization") token: String,
        @Path("id") bookingId: String,
        @Body request: UpdateBookingStatusRequest
    ): Response<UpdateBookingStatusResponse>

    @POST("api/v1/wallet/topup")
    suspend fun topUpWallet(
        @Header("Authorization") token: String,
        @Body request: TopUpRequest
    ): Response<TopUpResponse>

    @GET("api/v1/stations/intents")
    suspend fun getStationIntents(
        @Header("Authorization") token: String
    ): Response<Map<String, List<String>>>

    @POST("api/v1/stations/{id}/intent")
    suspend fun toggleIntent(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<ToggleIntentResponse>

    @GET("ev-models")
    suspend fun getEVModels(): Response<List<EVModel>>

    @GET("driver/ev-profiles")
    suspend fun getEVProfiles(
        @Header("Authorization") token: String
    ): Response<List<EVProfile>>

    @POST("driver/ev-profiles")
    suspend fun createEVProfile(
        @Header("Authorization") token: String,
        @Body request: EVProfile
    ): Response<EVProfile>

    @PUT("driver/ev-profiles/{id}")
    suspend fun updateEVProfile(
        @Header("Authorization") token: String,
        @Path("id") profileId: String,
        @Body request: EVProfile
    ): Response<EVProfile>

    @DELETE("driver/ev-profiles/{id}")
    suspend fun deleteEVProfile(
        @Header("Authorization") token: String,
        @Path("id") profileId: String
    ): Response<Void>

    @POST("api/v1/queue/{stationId}/join")
    suspend fun joinQueue(@Header("Authorization") auth: String, @Path("stationId") stationId: String, @Body req: com.example.data.model.chargemate.QueueRequest): Response<com.example.data.model.chargemate.QueueResponse>

    @POST("api/v1/queue/{stationId}/leave")
    suspend fun leaveQueue(@Header("Authorization") auth: String, @Path("stationId") stationId: String): Response<com.example.data.model.chargemate.QueueResponse>

    @PUT("api/v1/queue/{stationId}/eta")
    suspend fun updateQueueEta(@Header("Authorization") auth: String, @Path("stationId") stationId: String, @Body req: com.example.data.model.chargemate.QueueRequest): Response<com.example.data.model.chargemate.QueueResponse>

    @GET("api/v1/queue/{stationId}")
    suspend fun getQueueState(@Header("Authorization") token: String, @Path("stationId") stationId: String): Response<List<com.example.data.model.chargemate.QueueEntry>>

    @POST("api/v1/notifications/device-token")
    suspend fun registerDeviceToken(@Header("Authorization") token: String, @Body request: com.example.data.model.chargemate.DeviceTokenRequest): retrofit2.Response<Void>

    @HTTP(method = "DELETE", path = "api/v1/notifications/device-token", hasBody = true)
    suspend fun unregisterDeviceToken(@Header("Authorization") token: String, @Body request: com.example.data.model.chargemate.DeviceTokenRequest): retrofit2.Response<Void>

    @POST("api/v1/payments/razorpay/order")
    suspend fun createRazorpayOrder(@Header("Authorization") token: String, @Body request: com.example.data.model.chargemate.RazorpayOrderRequest): retrofit2.Response<com.example.data.model.chargemate.RazorpayOrderResponse>

    @POST("api/v1/payments/razorpay/verify")
    suspend fun verifyRazorpayPayment(@Header("Authorization") token: String, @Body request: com.example.data.model.chargemate.RazorpayVerifyRequest): retrofit2.Response<com.example.data.model.chargemate.RazorpayVerifyResponse>
}
