package com.example.data.repository

import com.example.data.model.chargemate.QueueEntry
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

    // Persistent cache of custom-added stations to survive clear/re-seed cycles during testing
    private val customStations = mutableListOf<ChargingStation>()

    // In-memory list of charging bookings
    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    override val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    // In-memory list of station intents, mapping stationId to the set of driverIds who expressed intent
    private val _stationIntents = MutableStateFlow<Map<String, Set<String>>>(
        mapOf(
            "station_seed_1" to setOf("driver_23", "driver_45", "driver_67"),
            "station_seed_2" to setOf("driver_12"),
            "station_seed_3" to setOf("driver_8", "driver_9", "driver_10", "driver_11", "driver_12")
        )
    )
    override val stationIntents: StateFlow<Map<String, Set<String>>> = _stationIntents.asStateFlow()

    override suspend fun toggleIntent(stationId: String, driverId: String): Boolean {
        val current = _stationIntents.value.toMutableMap()
        val drivers = current[stationId]?.toMutableSet() ?: mutableSetOf()
        if (drivers.contains(driverId)) {
            drivers.remove(driverId)
        } else {
            // Remove driver from all other stations
            for ((key, set) in current) {
                if (key != stationId && set.contains(driverId)) {
                    val updatedSet = set.toMutableSet()
                    updatedSet.remove(driverId)
                    current[key] = updatedSet
                }
            }
            drivers.add(driverId)
        }
        current[stationId] = drivers
        _stationIntents.value = current
        return true
    }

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
    fun addChargingStation(station: ChargingStation) {
        synchronized(customStations) {
            if (!customStations.any { it.id == station.id }) {
                customStations.add(station)
            }
        }
        val currentList = _stations.value.toMutableList()
        if (!currentList.any { it.id == station.id }) {
            currentList.add(station)
        }
        _stations.value = currentList
    }

    /**
     * Create a new charging station with default values and add it to our memory store.
     */
    override suspend fun registerNewChargingStation(
        hostId: String,
        stationName: String,
        address: String,
        pricePerKwh: Double,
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
            pricePerKwh = pricePerKwh,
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
     * Update the price per kWh of an existing charging station.
     */
    override suspend fun updatePricePerKwh(stationId: String, newPrice: Double): Boolean {
        val currentList = _stations.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == stationId }
        return if (index != -1) {
            val updatedStation = currentList[index].copy(pricePerKwh = newPrice)
            currentList[index] = updatedStation
            _stations.value = currentList
            true
        } else {
            false
        }
    }

    override suspend fun topUpWallet(driverId: String, amount: Double): Double? {
        // Local/offline top up simply returns null or calculates new value (ViewModel handles local addition if offline)
        return null
    }

    override suspend fun updateStationDetails(
        stationId: String,
        name: String,
        address: String,
        pricePerKwh: Double,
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
                pricePerKwh = pricePerKwh,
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

    override suspend fun deleteStation(stationId: String): Boolean {
        val currentList = _stations.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == stationId }
        return if (index != -1) {
            currentList.removeAt(index)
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
        selectedKwh: Double,
        pricePerKwh: Double
    ): ChargingBooking {
        val isAlreadyBooked = _bookings.value.any { it.stationId == stationId && (it.bookingStatus == "PENDING" || it.bookingStatus == "APPROVED") }
        if (isAlreadyBooked) {
            throw java.lang.IllegalStateException("This charging station has already been booked by another driver!")
        }
        val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val newBooking = ChargingBooking(
            id = "booking_${UUID.randomUUID().toString().take(6)}",
            driverId = driverId,
            stationId = stationId,
            selectedKwh = selectedKwh,
            pricePerKwh = pricePerKwh,
            totalAmount = selectedKwh * pricePerKwh,
            bookingStatus = "PENDING",
            createdAt = isoFormat.format(java.util.Date())
        )
        val currentBookings = _bookings.value.toMutableList()
        currentBookings.add(newBooking)
        _bookings.value = currentBookings
        return newBooking
    }

    override suspend fun createHoldBooking(stationId: String, driverId: String, kwh: Double): Boolean {
        val currentBookings = _bookings.value.toMutableList()
        // Remove existing hold bookings by the same driver to prevent duplicates
        currentBookings.removeAll { it.stationId == stationId && it.bookingStatus == "HOLD" && it.driverId == driverId }

        val isAlreadyBooked = currentBookings.any { 
            it.stationId == stationId && (it.bookingStatus == "PENDING" || it.bookingStatus == "APPROVED" || it.bookingStatus == "HOLD") 
        }
        if (isAlreadyBooked) {
            return false
        }
        val station = getStationById(stationId)
        val rate = station?.pricePerKwh ?: 3.5
        val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val newBooking = ChargingBooking(
            id = "booking_hold_${UUID.randomUUID().toString().take(6)}",
            driverId = driverId,
            stationId = stationId,
            selectedKwh = kwh,
            pricePerKwh = rate,
            totalAmount = kwh * rate,
            bookingStatus = "HOLD",
            createdAt = isoFormat.format(java.util.Date())
        )
        currentBookings.add(newBooking)
        _bookings.value = currentBookings
        return true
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

    override suspend fun updateBookingDetails(
        bookingId: String,
        selectedKwh: Double,
        totalAmount: Double,
        newStatus: String
    ): Boolean {
        val currentBookings = _bookings.value.toMutableList()
        val index = currentBookings.indexOfFirst { it.id == bookingId }
        return if (index != -1) {
            val booking = currentBookings[index]
            val updatedBooking = booking.copy(
                selectedKwh = selectedKwh,
                totalAmount = totalAmount,
                bookingStatus = newStatus
            )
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
        EVModel("hyundai_kona_ev", "Hyundai", "Kona Electric", "India", listOf("Type2", "CCS2"), 7.2, 50.0),
        EVModel("tesla_model_y_nacs", "Tesla", "Model Y (NACS)", "Long Range", listOf("NACS"), 11.5, 250.0)
    )

    private val _evProfiles = mutableListOf<EVProfile>()

        override fun clearAllData() {
        // Retain custom user-created data for testing across logouts
        _stations.value = synchronized(customStations) { customStations.toList() }
        // Retain bookings and EV profiles so they survive logout
        _stationIntents.value = emptyMap()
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

    private fun isBookingHoldActive(booking: ChargingBooking): Boolean {
        if (booking.bookingStatus == "APPROVED" || booking.bookingStatus == "COMPLETED") return true
        if (booking.bookingStatus == "HOLD" || booking.bookingStatus == "PENDING") {
            val createdAtStr = booking.createdAt ?: return false
            return try {
                val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                val createdDate = format.parse(createdAtStr) ?: return false
                val holdDuration = (1.0 * 60 * 60 * 1000L).toLong() // 1 hour checkout hold
                val elapsed = System.currentTimeMillis() - createdDate.time
                elapsed < holdDuration
            } catch (e: Exception) {
                false
            }
        }
        return false
    }

    override suspend fun validateQRCode(stationId: String, driverId: String): com.example.data.network.QrValidationResponse? {
        val station = getStationById(stationId) ?: return null
        val activeBooking = _bookings.value.find { b ->
            b.stationId == stationId && (
                b.bookingStatus == "PENDING" || 
                b.bookingStatus == "APPROVED" ||
                (b.bookingStatus == "HOLD" && b.driverId != driverId && isBookingHoldActive(b))
            )
        }
        return com.example.data.network.QrValidationResponse(
            stationId = stationId,
            stationName = station.stationName,
            isAvailable = activeBooking == null,
            currentLockStatus = if (activeBooking != null) "LOCKED_IN_USE" else "UNLOCKED_READY",
            activeBookingId = activeBooking?.id,
            message = if (activeBooking != null) {
                "Cannot proceed: The IoT power relay at this station is active and delivering energy to another vehicle."
            } else {
                "Physical charger is ready to be coupled."
            }
        )
    }

    override fun setStationAvailability(stationId: String, isAvailable: Boolean) {
        val currentList = _stations.value.map {
            if (it.id == stationId) it.copy(isAvailable = isAvailable) else it
        }
        _stations.value = currentList
    }

    override suspend fun getNearbyChargers(lat: Double, lng: Double, radius: Double?): List<ChargingStation> {
        // Dummy implementation just returns all available stations as if they are nearby
        return _stations.value.filter { it.isAvailable }.mapIndexed { index, station ->
            station.copy(
                distance = (index + 1) * 2.0,
                matchScore = 100.0 - (index * 10),
                reasonBadge = if (index == 0) "Top Pick" else "Good option",
                predictedAvailability = if (index % 2 == 0) "likely_free" else "usually_busy"
            )
        }
    }

    override suspend fun seedServerData(isHost: Boolean, hostId: String?) {
        if (com.example.BuildConfig.DEBUG) {
            val baseList = listOf(
                ChargingStation(
                    id = "station_seed_1",
                    hostId = "host_alice84",
                    stationName = "Pune Central AC Socket",
                    address = "Pune Central Mall, Ganeshkhind Road, Pune",
                    pricePerKwh = 1.5,
                    isAvailable = true,
                    chargerType = "15A Socket (Bring Own Portable)",
                    powerKw = 3.3,
                    latitude = 18.5312,
                    longitude = 73.8344,
                    imageUrl = "https://images.unsplash.com/photo-1563720223185-11003d516935?auto=format&fit=crop&w=600&q=80"
                ),
                ChargingStation(
                    id = "station_seed_2",
                    hostId = "host_alice84",
                    stationName = "Koregaon Park Socket Hub",
                    address = "Lane 7, Koregaon Park, Pune",
                    pricePerKwh = 2.0,
                    isAvailable = true,
                    chargerType = "Type 2 Socket (Bring Own Cable)",
                    powerKw = 7.2,
                    latitude = 18.5362,
                    longitude = 73.8930,
                    imageUrl = "https://images.unsplash.com/photo-1620216518990-2178351b8c63?auto=format&fit=crop&w=600&q=80"
                ),
                ChargingStation(
                    id = "station_seed_3",
                    hostId = "host_bob99",
                    stationName = "Deccan Gymkhana Domestic Socket",
                    address = "Karve Road, Deccan Gymkhana, Pune",
                    pricePerKwh = 1.0,
                    isAvailable = true,
                    chargerType = "Normal 3-Pin Socket (BYO Charger)",
                    powerKw = 2.5,
                    latitude = 18.5144,
                    longitude = 73.8440,
                    imageUrl = "https://images.unsplash.com/photo-1593941707882-a5bba14938c7?auto=format&fit=crop&w=600&q=80"
                )
            )
            val mappedBase = if (hostId != null) baseList.map { it.copy(hostId = hostId) } else baseList
            val filteredBase = mappedBase.filter { !isHost || it.hostId == hostId || (hostId == null && it.hostId == "host_alice84") }
            val customFiltered = synchronized(customStations) { customStations.toList() }
            _stations.value = filteredBase + customFiltered
        } else {
            // No hardcoded default stations seeded by default in release builds.
            _stations.value = synchronized(customStations) { customStations.toList() }
        }
    }

    override suspend fun joinQueue(stationId: String, driverId: String, estimatedArrival: Long): Int? = 1
    override suspend fun leaveQueue(stationId: String, driverId: String): Boolean = true
    override suspend fun updateQueueEta(stationId: String, driverId: String, estimatedArrival: Long): Int? = 1
    override suspend fun getQueueState(stationId: String): List<com.example.data.model.chargemate.QueueEntry> = emptyList()
}
