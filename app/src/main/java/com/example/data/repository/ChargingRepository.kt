package com.example.data.repository

import com.example.data.model.chargemate.QueueEntry
import com.example.data.model.chargemate.ChargingStation
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.EVModel
import com.example.data.model.chargemate.EVProfile
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface representing the repository layer for the ChargeMate application.
 * Declares all the required interactions with charging stations and booking transactions.
 */
data class UpdateStationResult(
    val success: Boolean,
    val message: String? = null,
    val pendingRevision: com.example.data.model.chargemate.PendingRevision? = null
)

interface ChargingRepository {
    /**
     * Observable stream of all charging stations.
     */
    val stations: StateFlow<List<ChargingStation>>

    /**
     * Observable stream of all charging bookings.
     */
    val bookings: StateFlow<List<ChargingBooking>>

    /**
     * Returns the full list of currently available charging stations.
     */
    fun getChargingStations(): List<ChargingStation>

    /**
     * Retrieve a specific charging station by ID.
     */
    fun getStationById(id: String): ChargingStation?

    /**
     * Create a new charging station with default values and add it to the memory store.
     */
    suspend fun registerNewChargingStation(
        hostId: String,
        stationName: String,
        address: String,
        pricePerKwh: Double,
        isAvailable: Boolean = true,
        chargerType: String = "Type 2",
        powerKw: Double = 11.0,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        imageUrl: String? = null,
        description: String? = null,
        photos: List<String> = emptyList(),
        amenities: List<String> = emptyList(),
        is24x7: Boolean = true,
        openTime: String? = null,
        closeTime: String? = null,
        status: String = "PUBLISHED"
    ): ChargingStation

    /**
     * Update the price per kWh of an existing charging station.
     */
    suspend fun updatePricePerKwh(stationId: String, newPrice: Double): Boolean

    /**
     * Top up the wallet for a driver.
     */
    suspend fun topUpWallet(driverId: String, amount: Double): Double?

    /**
     * Delete an existing charging station.
     */
    suspend fun deleteStation(stationId: String): Boolean
    
    suspend fun publishStation(stationId: String): Result<ChargingStation>

    /**
     * Update full details of an existing charging station.
     */
    suspend fun updateStationDetails(
        stationId: String,
        name: String,
        address: String,
        pricePerKwh: Double,
        chargerType: String,
        powerKw: Double,
        imageUrl: String?,
        latitude: Double,
        longitude: Double,
        isAvailable: Boolean? = null,
        description: String? = null,
        photos: List<String>? = null,
        amenities: List<String>? = null,
        is24x7: Boolean? = null,
        openTime: String? = null,
        closeTime: String? = null,
        status: String? = null
    ): UpdateStationResult

    /**
     * Create a brand new booking request for an EV driver.
     */
    suspend fun createChargingBooking(
        driverId: String,
        stationId: String,
        selectedKwh: Double,
        pricePerKwh: Double,
        chargingMode: String? = null,
        targetMinutes: Int? = null,
        targetAmount: Double? = null
    ): ChargingBooking



    /**
     * Allows hosts to update the booking status (e.g. APPROVED, COMPLETED, CANCELLED).
     */
    suspend fun updateBookingStatus(bookingId: String, newStatus: String): Boolean



    /**
     * Clear all current cached data representing server reset.
     */
    fun clearAllData()

    /**
     * Fetch all available EV models.
     */
    suspend fun getEVModels(): List<EVModel>

    /**
     * Fetch all saved EV profiles for a driver.
     */
    suspend fun getEVProfiles(userId: String): List<EVProfile>

    /**
     * Create a new EV profile.
     */
    suspend fun createEVProfile(profile: EVProfile): EVProfile?

    /**
     * Update an existing EV profile.
     */
    suspend fun updateEVProfile(profile: EVProfile): EVProfile?

    /**
     * Delete an existing EV profile.
     */
    suspend fun deleteEVProfile(profileId: String, userId: String): Boolean

    /**
     * Validate a scanned QR code with the server before entering the booking/selection flow.
     */
    suspend fun validateQRCode(stationId: String, driverId: String = ""): com.example.data.network.QrValidationResponse?

    /**
     * Set a station's availability status.
     */
    fun setStationAvailability(stationId: String, isAvailable: Boolean)

    /**
     * Observable stream of station intents, mapping stationId to the set of driverIds who expressed intent.
     */
    val stationIntents: StateFlow<Map<String, Set<String>>>

    /**
     * Toggles driver's intent for a station.
     */
    suspend fun toggleIntent(stationId: String, driverId: String): Boolean

    /**
     * Get ranked nearby chargers using smart matching engine
     */
    suspend fun getNearbyChargers(lat: Double, lng: Double, radius: Double? = null): List<ChargingStation>

    /**
     * Seed initial mock data representing loaded items from the backend server.
     */
    suspend fun seedServerData(isHost: Boolean = false, hostId: String? = null)

    suspend fun joinQueue(stationId: String, driverId: String, estimatedArrival: Long): Int?
    suspend fun leaveQueue(stationId: String, driverId: String): Boolean
    suspend fun updateQueueEta(stationId: String, driverId: String, estimatedArrival: Long): Int?
    suspend fun getQueueState(stationId: String): List<com.example.data.model.chargemate.QueueEntry>

}
