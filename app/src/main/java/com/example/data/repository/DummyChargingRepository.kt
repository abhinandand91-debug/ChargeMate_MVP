package com.example.data.repository

import com.example.data.model.chargemate.ChargingStation
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.EVModel
import com.example.data.model.chargemate.EVProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Robust, dummy-friendly in-memory repository for ChargeMate MVP app.
 * Provides StateFlow streams for charging stations and bookings to support real-time UI updates.
 */
class DummyChargingRepository : ChargingRepository {

    companion object {
        val instance: ChargingRepository = DummyChargingRepository()
    }

    // In-memory list of charging stations — starting empty to remove default set data
    private val _stations = MutableStateFlow<List<ChargingStation>>(emptyList())
    override val stations: StateFlow<List<ChargingStation>> = _stations.asStateFlow()

    // In-memory list of charging bookings
    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    override val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    /**
     * Returns the full list of currently available charging stations.
     */
    override fun getChargingStations(): List<ChargingStation> {
        return _stations.value
    }

    /**
     * Retrieve a specific charging station by ID.
     */
    override fun getStationById(id: String): ChargingStation? {
        return _stations.value.find { it.id == id }
    }

    /**
     * Add a brand new charging station to our memory store.
     */
    override fun addChargingStation(station: ChargingStation) {
        val currentList = _stations.value.toMutableList()
        currentList.add(station)
        _stations.value = currentList
    }

    /**
     * Create a new charging station with default values and add it to our memory store.
     */
    override suspend fun registerNewChargingStation(
        hostId: String,
        stationName: String,
        address: String,
        pricePerHour: Double,
        isAvailable: Boolean,
        chargerType: String,
        powerKw: Double,
        latitude: Double,
        longitude: Double,
        imageUrl: String?
    ): ChargingStation {
        val newStation = ChargingStation(
            id = "station_${UUID.randomUUID().toString().take(6)}",
            hostId = hostId,
            stationName = stationName,
            address = address,
            pricePerHour = pricePerHour,
            isAvailable = isAvailable,
            chargerType = chargerType,
            powerKw = powerKw,
            latitude = latitude,
            longitude = longitude,
            imageUrl = imageUrl
        )
        addChargingStation(newStation)
        return newStation
    }

    /**
     * Update the price per hour of an existing charging station.
     */
    override suspend fun updatePricePerHour(stationId: String, newPrice: Double): Boolean {
        val currentList = _stations.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == stationId }
        return if (index != -1) {
            val updatedStation = currentList[index].copy(pricePerHour = newPrice)
            currentList[index] = updatedStation
            _stations.value = currentList
            true
        } else {
            false
        }
    }

    override suspend fun updateStationDetails(
        stationId: String,
        name: String,
        address: String,
        pricePerHour: Double,
        chargerType: String,
        powerKw: Double,
        imageUrl: String?,
        latitude: Double,
        longitude: Double
    ): Boolean {
        val currentList = _stations.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == stationId }
        return if (index != -1) {
            val updatedStation = currentList[index].copy(
                stationName = name,
                address = address,
                pricePerHour = pricePerHour,
                chargerType = chargerType,
                powerKw = powerKw,
                imageUrl = imageUrl,
                latitude = latitude,
                longitude = longitude
            )
            currentList[index] = updatedStation
            _stations.value = currentList
            true
        } else {
            false
        }
    }

    /**
     * Create a brand new booking request for an EV driver.
     */
    override suspend fun createChargingBooking(
        driverId: String,
        stationId: String,
        selectedHours: Double,
        pricePerHour: Double
    ): ChargingBooking {
        val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val newBooking = ChargingBooking(
            id = "booking_${UUID.randomUUID().toString().take(6)}",
            driverId = driverId,
            stationId = stationId,
            selectedHours = selectedHours,
            pricePerHour = pricePerHour,
            totalAmount = selectedHours * pricePerHour,
            bookingStatus = "PENDING",
            createdAt = isoFormat.format(java.util.Date())
        )
        val currentBookings = _bookings.value.toMutableList()
        currentBookings.add(newBooking)
        _bookings.value = currentBookings
        return newBooking
    }

    /**
     * Allows hosts to update the booking status (e.g. APPROVED, COMPLETED, CANCELLED).
     */
    override suspend fun updateBookingStatus(bookingId: String, newStatus: String): Boolean {
        val currentBookings = _bookings.value.toMutableList()
        val index = currentBookings.indexOfFirst { it.id == bookingId }
        return if (index != -1) {
            val booking = currentBookings[index]
            val updatedBooking = booking.copy(bookingStatus = newStatus)
            currentBookings[index] = updatedBooking
            _bookings.value = currentBookings

            // Automatically update station's availability
            val currentStations = _stations.value.toMutableList()
            val sIndex = currentStations.indexOfFirst { it.id == booking.stationId }
            if (sIndex != -1) {
                val isAvail = when (newStatus) {
                    "APPROVED" -> false // Active charging starts, station becomes occupied (Busy)
                    "COMPLETED", "CANCELLED" -> true // Charging stops/locks, station becomes free again
                    else -> currentStations[sIndex].isAvailable
                }
                currentStations[sIndex] = currentStations[sIndex].copy(isAvailable = isAvail)
                _stations.value = currentStations
            }
            true
        } else {
            false
        }
    }

    private val _evModels = listOf(
        EVModel("tata_nexon_ev", "Tata", "Nexon EV", "MR/LR", listOf("Type2", "CCS2"), 7.2, 50.0),
        EVModel("tata_punch_ev", "Tata", "Punch EV", "Standard/LR", listOf("Type2", "CCS2"), 7.2, 50.0),
        EVModel("mg_zs_ev", "MG", "ZS EV", "India", listOf("Type2", "CCS2"), 7.4, 50.0),
        EVModel("mg_windsor_ev", "MG", "Windsor EV", "India", listOf("Type2", "CCS2"), 7.4, 50.0),
        EVModel("mahindra_xuv400", "Mahindra", "XUV400 EV", "EC/EL", listOf("Type2", "CCS2"), 7.2, 50.0),
        EVModel("hyundai_kona_ev", "Hyundai", "Kona Electric", "India", listOf("Type2", "CCS2"), 7.2, 50.0)
    )

    private val _evProfiles = mutableListOf<EVProfile>()

    override fun clearAllData() {
        _stations.value = emptyList()
        _bookings.value = emptyList()
        synchronized(_evProfiles) {
            _evProfiles.clear()
        }
    }

    override suspend fun getEVModels(): List<EVModel> {
        return _evModels
    }

    override suspend fun getEVProfiles(userId: String): List<EVProfile> {
        return synchronized(_evProfiles) {
            _evProfiles.filter { it.userId == userId }
        }
    }

    override suspend fun createEVProfile(profile: EVProfile): EVProfile? {
        val finalProfile = profile.copy(id = "profile_${UUID.randomUUID().toString().take(6)}")
        synchronized(_evProfiles) {
            _evProfiles.add(finalProfile)
        }
        return finalProfile
    }

    override suspend fun updateEVProfile(profile: EVProfile): EVProfile? {
        synchronized(_evProfiles) {
            val index = _evProfiles.indexOfFirst { it.id == profile.id && it.userId == profile.userId }
            if (index != -1) {
                _evProfiles[index] = profile
                return profile
            }
        }
        return null
    }

    override suspend fun deleteEVProfile(profileId: String, userId: String): Boolean {
        return synchronized(_evProfiles) {
            val index = _evProfiles.indexOfFirst { it.id == profileId && it.userId == userId }
            if (index != -1) {
                _evProfiles.removeAt(index)
                true
            } else {
                false
            }
        }
    }

    override suspend fun seedServerData() {
        // No hardcoded default stations seeded by default.
        // Drivers only see stations when they are explicitly published by hosts.
        _stations.value = emptyList()
    }
}
