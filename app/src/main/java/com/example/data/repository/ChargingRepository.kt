package com.example.data.repository

import com.example.data.model.chargemate.ChargingStation
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.EVModel
import com.example.data.model.chargemate.EVProfile
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface representing the repository layer for the ChargeMate application.
 * Declares all the required interactions with charging stations and booking transactions.
 */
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
     * Add a brand new charging station to the memory store.
     */
    fun addChargingStation(station: ChargingStation)

    /**
     * Create a new charging station with default values and add it to the memory store.
     */
    suspend fun registerNewChargingStation(
        hostId: String,
        stationName: String,
        address: String,
        pricePerHour: Double,
        isAvailable: Boolean = true,
        chargerType: String = "Type 2",
        powerKw: Double = 11.0,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        imageUrl: String? = null
    ): ChargingStation

    /**
     * Update the price per hour of an existing charging station.
     */
    suspend fun updatePricePerHour(stationId: String, newPrice: Double): Boolean

    /**
     * Delete an existing charging station.
     */
    suspend fun deleteStation(stationId: String): Boolean

    /**
     * Update full details of an existing charging station.
     */
    suspend fun updateStationDetails(
        stationId: String,
        name: String,
        address: String,
        pricePerHour: Double,
        chargerType: String,
        powerKw: Double,
        imageUrl: String?,
        latitude: Double,
        longitude: Double
    ): Boolean

    /**
     * Create a brand new booking request for an EV driver.
     */
    suspend fun createChargingBooking(
        driverId: String,
        stationId: String,
        selectedHours: Double,
        pricePerHour: Double
    ): ChargingBooking

    /**
     * Create a short HOLD booking to lock the station during checkout.
     */
    suspend fun createHoldBooking(stationId: String): Boolean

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
    suspend fun validateQRCode(stationId: String): com.example.data.network.QrValidationResponse?

    /**
     * Seed initial mock data representing loaded items from the backend server.
     */
    suspend fun seedServerData(isHost: Boolean = false)
}
