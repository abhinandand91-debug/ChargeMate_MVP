package com.example.data.repository

import com.example.data.model.chargemate.ChargingStation
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.EVModel
import com.example.data.model.chargemate.EVProfile
import com.example.data.network.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Fully functional implementation of ChargingRepository that connects to the
 * backend REST APIs (mock-server) using Retrofit and logs network transactions.
 */
class ApiChargingRepository : ChargingRepository {

    companion object {
        val instance: ApiChargingRepository = ApiChargingRepository()
    }

    var authToken: String = ""

    private val _stations = MutableStateFlow<List<ChargingStation>>(emptyList())
    override val stations: StateFlow<List<ChargingStation>> = _stations.asStateFlow()
    
    // Persistent cache of custom-added stations to survive clear/re-seed cycles during testing
    private val customStations = mutableListOf<ChargingStation>()

    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    override val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    private val _stationIntents = MutableStateFlow<Map<String, Set<String>>>(
        mapOf(
            "station_seed_1" to setOf("driver_23", "driver_45", "driver_67"),
            "station_seed_2" to setOf("driver_12"),
            "station_seed_3" to setOf("driver_8", "driver_9", "driver_10", "driver_11", "driver_12")
        )
    )
    override val stationIntents: StateFlow<Map<String, Set<String>>> = _stationIntents.asStateFlow()

    override suspend fun toggleIntent(stationId: String, driverId: String): Boolean {
        try {
            val response = NetworkClient.apiService.toggleIntent("Bearer $authToken", stationId)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val current = _stationIntents.value.toMutableMap()
                val drivers = current[stationId]?.toMutableSet() ?: mutableSetOf()
                if (body.hasIntent) {
                    // Remove driver from all other stations
                    for ((key, set) in current) {
                        if (key != stationId && set.contains(driverId)) {
                            val updatedSet = set.toMutableSet()
                            updatedSet.remove(driverId)
                            current[key] = updatedSet
                        }
                    }
                    drivers.add(driverId)
                } else {
                    drivers.remove(driverId)
                }
                current[stationId] = drivers
                _stationIntents.value = current
                return true
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "toggleIntent API error", e)
        }
        // Fallback to local toggle if API fails or offline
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

    override fun getChargingStations(): List<ChargingStation> {
        return _stations.value
    }

    override fun getStationById(id: String): ChargingStation? {
        return _stations.value.find { it.id == id }
    }

    fun addChargingStation(station: ChargingStation) {
        synchronized(customStations) {
            if (!customStations.any { it.id == station.id }) {
                customStations.add(station)
            }
        }
        val current = _stations.value.toMutableList()
        if (!current.any { it.id == station.id }) {
            current.add(station)
            _stations.value = current
        }
    }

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
        imageUrl: String?,
        description: String?,
        photos: List<String>,
        amenities: List<String>,
        is24x7: Boolean,
        openTime: String?,
        closeTime: String?,
        status: String
    ): ChargingStation {
        android.util.Log.d("ApiChargingRepository", "registerNewChargingStation called: $stationName")
        return try {
            val response = NetworkClient.apiService.registerStation(
                token = "Bearer $authToken",
                request = AddStationRequest(
                    stationName = stationName,
                    address = address,
                    pricePerKwh = pricePerKwh,
                    isAvailable = isAvailable,
                    chargerType = chargerType,
                    powerKw = powerKw,
                    latitude = latitude,
                    longitude = longitude,
                    imageUrl = imageUrl,
                    description = description,
                    photos = photos,
                    amenities = amenities,
                    is24x7 = is24x7,
                    openTime = openTime,
                    closeTime = closeTime,
                    status = status
                )
            )
            if (response.isSuccessful && response.body() != null) {
                val apiStation = response.body()!!
                val station = ChargingStation(
                    id = apiStation.id,
                    hostId = hostId,
                    stationName = apiStation.stationName,
                    address = apiStation.address,
                    pricePerKwh = apiStation.pricePerKwh ?: apiStation.pricePerHour ?: pricePerKwh,
                    isAvailable = apiStation.isAvailable,
                    chargerType = apiStation.chargerType ?: chargerType,
                    powerKw = apiStation.powerKw ?: powerKw,
                    latitude = apiStation.latitude ?: latitude,
                    longitude = apiStation.longitude ?: longitude,
                    imageUrl = apiStation.imageUrl ?: imageUrl,
                    description = apiStation.description,
                    photos = apiStation.photos ?: emptyList(),
                    amenities = apiStation.amenities ?: emptyList(),
                    is24x7 = apiStation.is24x7 ?: true,
                    openTime = apiStation.openTime,
                    closeTime = apiStation.closeTime,
                    status = apiStation.status ?: "PUBLISHED"
                )
                addChargingStation(station)
                android.util.Log.d("ApiChargingRepository", "Successfully registered station with backend: ${station.id}")
                station
            } else {
                android.util.Log.e("ApiChargingRepository", "Register station failed on server: ${response.code()} - falling back locally")
                val fallback = ChargingStation("station_api_fallback_${UUID.randomUUID().toString().take(6)}", hostId, stationName, address, pricePerKwh, isAvailable, chargerType, powerKw, latitude, longitude, imageUrl, description, photos, amenities, is24x7, openTime, closeTime, status)
                addChargingStation(fallback)
                fallback
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Register station network error - falling back locally", e)
            val fallback = ChargingStation("station_api_fallback_${UUID.randomUUID().toString().take(6)}", hostId, stationName, address, pricePerKwh, isAvailable, chargerType, powerKw, latitude, longitude, imageUrl, description, photos, amenities, is24x7, openTime, closeTime, status)
            addChargingStation(fallback)
            fallback
        }
    }

    override suspend fun updatePricePerKwh(stationId: String, newPrice: Double): Boolean {
        android.util.Log.d("ApiChargingRepository", "updatePricePerKwh called: stationId=$stationId, newPrice=$newPrice")
        return try {
            val response = NetworkClient.apiService.updateStationDetails(
                token = "Bearer $authToken",
                stationId = stationId,
                request = UpdatePriceRequest(newPrice)
            )
            if (response.isSuccessful) {
                val current = _stations.value.toMutableList()
                val index = current.indexOfFirst { it.id == stationId }
                if (index != -1) {
                    current[index] = current[index].copy(pricePerKwh = newPrice)
                    _stations.value = current
                }
                android.util.Log.d("ApiChargingRepository", "Successfully updated price for station $stationId on server")
                true
            } else {
                android.util.Log.e("ApiChargingRepository", "Update price failed on server: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Update price network exception", e)
            false
        }
    }

    override suspend fun topUpWallet(driverId: String, amount: Double): Double? {
        return try {
            val response = NetworkClient.apiService.topUpWallet(
                token = "Bearer $authToken",
                request = TopUpRequest(userId = driverId, amount = amount)
            )
            if (response.isSuccessful && response.body() != null) {
                response.body()!!.walletBalance
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "topUpWallet network exception", e)
            null
        }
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
        longitude: Double,
        isAvailable: Boolean?,
        description: String?,
        photos: List<String>?,
        amenities: List<String>?,
        is24x7: Boolean?,
        openTime: String?,
        closeTime: String?,
        status: String?
    ): UpdateStationResult {
        android.util.Log.d("ApiChargingRepository", "updateStationDetails called: stationId=$stationId")
        return try {
            val response = NetworkClient.apiService.updateStationDetails(
                token = "Bearer $authToken",
                stationId = stationId,
                request = UpdatePriceRequest(
                    pricePerKwh = pricePerKwh,
                    stationName = name,
                    address = address,
                    chargerType = chargerType,
                    powerKw = powerKw,
                    imageUrl = imageUrl,
                    latitude = latitude,
                    longitude = longitude,
                    isAvailable = isAvailable,
                    description = description,
                    photos = photos,
                    amenities = amenities,
                    is24x7 = is24x7,
                    openTime = openTime,
                    closeTime = closeTime,
                    status = status
                )
            )
            if (response.isSuccessful) {
                val body = response.body()
                val mappedRevision = body?.pendingRevision?.let { pr ->
                    com.example.data.model.chargemate.PendingRevision(
                        id = pr.id,
                        stationName = pr.stationName,
                        pricePerKwh = pr.pricePerKwh,
                        submittedAt = pr.submittedAt
                    )
                }
                val current = _stations.value.toMutableList()
                val index = current.indexOfFirst { it.id == stationId }
                if (index != -1) {
                    current[index] = current[index].copy(
                        // If this edit was queued for review (station was already
                        // PUBLISHED), the live fields the driver sees do NOT change --
                        // only attach the pendingRevision badge. Otherwise (station was
                        // DRAFT/PENDING_REVIEW/REJECTED) apply the edit directly, same
                        // as before.
                        stationName = if (mappedRevision != null) current[index].stationName else name,
                        address = if (mappedRevision != null) current[index].address else address,
                        pricePerKwh = if (mappedRevision != null) current[index].pricePerKwh else pricePerKwh,
                        chargerType = if (mappedRevision != null) current[index].chargerType else chargerType,
                        powerKw = if (mappedRevision != null) current[index].powerKw else powerKw,
                        imageUrl = if (mappedRevision != null) current[index].imageUrl else imageUrl,
                        latitude = if (mappedRevision != null) current[index].latitude else latitude,
                        longitude = if (mappedRevision != null) current[index].longitude else longitude,
                        status = body?.status ?: current[index].status,
                        pendingRevision = mappedRevision ?: current[index].pendingRevision
                    )
                    _stations.value = current
                }
                android.util.Log.d("ApiChargingRepository", "Successfully updated station details for $stationId on server")
                UpdateStationResult(success = true, message = body?.message, pendingRevision = mappedRevision)
            } else {
                android.util.Log.e("ApiChargingRepository", "Update station details failed on server: ${response.code()}")
                UpdateStationResult(success = false, message = "Failed to update station")
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Update station details network exception", e)
            UpdateStationResult(success = false, message = e.message)
        }
    }

    override suspend fun publishStation(stationId: String): Result<ChargingStation> {
        return try {
            val response = NetworkClient.apiService.publishStation(
                token = "Bearer $authToken",
                stationId = stationId
            )
            if (response.isSuccessful && response.body() != null) {
                val apiStation = response.body()!!
                val station = ChargingStation(
                    id = apiStation.id,
                    hostId = apiStation.hostId,
                    stationName = apiStation.stationName,
                    address = apiStation.address,
                    pricePerKwh = apiStation.pricePerKwh ?: apiStation.pricePerHour ?: 0.0,
                    isAvailable = apiStation.isAvailable,
                    chargerType = apiStation.chargerType ?: "Type 2",
                    powerKw = apiStation.powerKw ?: 11.0,
                    latitude = apiStation.latitude ?: 0.0,
                    longitude = apiStation.longitude ?: 0.0,
                    imageUrl = apiStation.imageUrl,
                    description = apiStation.description,
                    photos = apiStation.photos ?: emptyList(),
                    amenities = apiStation.amenities ?: emptyList(),
                    is24x7 = apiStation.is24x7 ?: true,
                    openTime = apiStation.openTime,
                    closeTime = apiStation.closeTime,
                    status = apiStation.status ?: "PUBLISHED"
                )
                
                // Update in memory
                val currentList = _stations.value.toMutableList()
                val idx = currentList.indexOfFirst { it.id == stationId }
                if (idx != -1) {
                    currentList[idx] = station
                    _stations.value = currentList
                }
                Result.success(station)
            } else {
                val errorBody = response.errorBody()?.string()
                var errMsg = "Publish failed: ${response.code()}"
                try {
                    if (errorBody != null) {
                        val json = org.json.JSONObject(errorBody)
                        if (json.has("missing")) {
                            val missing = json.getJSONArray("missing")
                            val missingList = mutableListOf<String>()
                            for (i in 0 until missing.length()) {
                                missingList.add(missing.getString(i))
                            }
                            errMsg = "Missing required fields: ${missingList.joinToString(", ")}"
                        } else if (json.has("error")) {
                            errMsg = json.getString("error")
                        }
                    }
                } catch (e: Exception) {}
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteStation(stationId: String): Boolean {
        android.util.Log.d("ApiChargingRepository", "deleteStation called: stationId=$stationId")
        return try {
            val response = NetworkClient.apiService.deleteStation(
                token = "Bearer $authToken",
                id = stationId
            )
            if (response.isSuccessful) {
                val current = _stations.value.toMutableList()
                current.removeAll { it.id == stationId }
                _stations.value = current
                synchronized(customStations) {
                    customStations.removeAll { it.id == stationId }
                }
                android.util.Log.d("ApiChargingRepository", "Successfully deleted station $stationId on server")
                true
            } else {
                android.util.Log.e("ApiChargingRepository", "Delete station failed on server: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Delete station network exception", e)
            false
        }
    }

    override suspend fun createChargingBooking(
        driverId: String,
        stationId: String,
        selectedKwh: Double,
        pricePerKwh: Double,
        chargingMode: String?,
        targetMinutes: Int?,
        targetAmount: Double?
    ): ChargingBooking {
        android.util.Log.d("ApiChargingRepository", "createChargingBooking called for station: $stationId")
        return try {
            val response = NetworkClient.apiService.createBooking(
                token = "Bearer $authToken",
                request = CreateBookingRequest(stationId, selectedKwh, pricePerKwh, chargingMode, targetMinutes, targetAmount)
            )
            if (response.isSuccessful && response.body() != null) {
                val apiBooking = response.body()!!
                val booking = ChargingBooking(
                    id = apiBooking.id,
                    driverId = apiBooking.driverId,
                    stationId = apiBooking.stationId,
                    selectedKwh = apiBooking.selectedKwh ?: apiBooking.selectedHours ?: 2.0,
                    pricePerKwh = apiBooking.pricePerKwh ?: apiBooking.pricePerHour ?: 3.0,
                    totalAmount = apiBooking.totalAmount,
                    bookingStatus = apiBooking.bookingStatus,
                    createdAt = apiBooking.createdAt
                )
                val current = _bookings.value.toMutableList()
                current.add(booking)
                _bookings.value = current
                android.util.Log.d("ApiChargingRepository", "Successfully created booking on server: ${booking.id}")
                booking
            } else {
                android.util.Log.e("ApiChargingRepository", "Create booking failed on server: ${response.code()}")
                val errorBody = response.errorBody()?.string() ?: ""
                val msg = if (response.code() == 409) {
                    "HTTP 409 Conflict: This station is already booked or you are not at the front of the queue."
                } else {
                    "Booking failed: ${response.code()} $errorBody"
                }
                throw Exception(msg)
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Create booking exception", e)
            throw e
        }
    }



    override suspend fun updateBookingStatus(bookingId: String, newStatus: String): Boolean {
        android.util.Log.d("ApiChargingRepository", "updateBookingStatus called: bookingId=$bookingId, status=$newStatus")
        return try {
            val response = NetworkClient.apiService.updateBookingStatus(
                token = "Bearer $authToken",
                bookingId = bookingId,
                request = UpdateBookingStatusRequest(newStatus)
            )
            if (response.isSuccessful) {
                val current = _bookings.value.toMutableList()
                val index = current.indexOfFirst { it.id == bookingId }
                if (index != -1) {
                    current[index] = current[index].copy(bookingStatus = newStatus)
                    _bookings.value = current
                }
                android.util.Log.d("ApiChargingRepository", "Successfully updated booking $bookingId to status $newStatus on server")
                true
            } else {
                android.util.Log.e("ApiChargingRepository", "Update booking status failed on server: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Update booking status network exception", e)
            false
        }
    }



    override fun clearAllData() {
        android.util.Log.d("ApiChargingRepository", "clearAllData - clearing caches and session token")
        // Keep fallback stations across logouts for testing
        val fallbacks = _stations.value.filter { it.id.startsWith("station_api_fallback_") || it.id.startsWith("station_") }
        val custom = synchronized(customStations) { customStations.toList() }
        _stations.value = (fallbacks + custom).distinctBy { it.id }
        _bookings.value = _bookings.value.filter { it.id.startsWith("booking_") }
        _stationIntents.value = emptyMap()
        authToken = ""
    }

    override suspend fun validateQRCode(stationId: String, driverId: String): com.example.data.network.QrValidationResponse? {
        return try {
            val response = NetworkClient.apiService.validateQRCode("Bearer $authToken", stationId)
            if (response.isSuccessful && response.body() != null) {
                response.body()!!
            } else {
                android.util.Log.e("ApiChargingRepository", "QR validation failed with code: ${response.code()}")
                fallbackValidateQr(stationId, driverId)
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "QR validation network exception", e)
            fallbackValidateQr(stationId, driverId)
        }
    }

    private fun fallbackValidateQr(stationId: String, driverId: String): com.example.data.network.QrValidationResponse? {
        val station = getStationById(stationId) ?: return null
        val activeBooking = _bookings.value.find { b ->
            b.stationId == stationId && b.bookingStatus == "ACTIVE"
        }
        val isAvailable = activeBooking == null
        return com.example.data.network.QrValidationResponse(
            stationId = stationId,
            stationName = station.stationName,
            isAvailable = isAvailable,
            currentLockStatus = if (isAvailable) "LOCKED" else "UNLOCKED",
            activeBookingId = activeBooking?.id,
            message = if (isAvailable) "Ready to unlock" else "Station is busy",
            queueLength = 0
        )
    }

    override fun setStationAvailability(stationId: String, isAvailable: Boolean) {
        val currentList = _stations.value.map {
            if (it.id == stationId) it.copy(isAvailable = isAvailable) else it
        }
        _stations.value = currentList
    }

    override suspend fun getNearbyChargers(lat: Double, lng: Double, radius: Double?): List<ChargingStation> {
        return try {
            val response = NetworkClient.apiService.getNearbyChargers("Bearer $authToken", lat, lng, radius)
            val apiList = if (response.isSuccessful && response.body() != null) {
                response.body()!!.map { apiStation ->
                    ChargingStation(
                        id = apiStation.id,
                        hostId = apiStation.hostId,
                        stationName = apiStation.stationName,
                        address = apiStation.address,
                        pricePerKwh = apiStation.pricePerKwh ?: apiStation.pricePerHour ?: 0.0,
                        isAvailable = apiStation.isAvailable,
                        chargerType = apiStation.chargerType ?: "Type 2",
                        powerKw = apiStation.powerKw ?: 11.0,
                        latitude = apiStation.latitude ?: lat,
                        longitude = apiStation.longitude ?: lng,
                        imageUrl = apiStation.imageUrl,
                        distance = apiStation.distance,
                        matchScore = apiStation.matchScore,
                        matchDetails = apiStation.matchDetails?.let {
                            com.example.data.model.chargemate.MatchDetails(
                                distanceScore = it.distanceScore,
                                ratingScore = it.ratingScore,
                                priceScore = it.priceScore,
                                reliabilityScore = it.reliabilityScore
                            )
                        },
                        reasonBadge = apiStation.reasonBadge,
                        predictedAvailability = apiStation.predictedAvailability
                    )
                }
            } else {
                emptyList()
            }
            
            // Merge with local fallback stations not present in the API response
            val apiIds = apiList.map { it.id }.toSet()
            val localOnlyStations = _stations.value.filter { it.id !in apiIds }
            apiList + localOnlyStations
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "getNearbyChargers failed", e)
            _stations.value
        }
    }

    override suspend fun seedServerData(isHost: Boolean, hostId: String?) {
        android.util.Log.d("ApiChargingRepository", "seedServerData - fetching live data from mock-server (isHost=$isHost)...")
        try {
            val stationsResponse = if (isHost) {
                NetworkClient.apiService.getHostStations("Bearer $authToken")
            } else {
                NetworkClient.apiService.getStations("Bearer $authToken")
            }

            if (stationsResponse.isSuccessful && stationsResponse.body() != null) {
                val apiStations = stationsResponse.body()!!
                _stations.value = apiStations.map {
                    ChargingStation(
                        id = it.id,
                        hostId = if (isHost && hostId != null) hostId else it.hostId,
                        stationName = it.stationName,
                        address = it.address,
                        pricePerKwh = it.pricePerKwh ?: it.pricePerHour ?: 3.0,
                        isAvailable = it.isAvailable,
                        chargerType = it.chargerType ?: "Type 2",
                        powerKw = it.powerKw ?: 11.0,
                        latitude = it.latitude ?: 18.5204,
                        longitude = it.longitude ?: 73.8567,
                        imageUrl = it.imageUrl,
                        description = it.description,
                        photos = it.photos ?: emptyList(),
                        amenities = it.amenities ?: emptyList(),
                        is24x7 = it.is24x7 ?: true,
                        openTime = it.openTime,
                        closeTime = it.closeTime,
                        status = it.status ?: "PUBLISHED",
                        rejectionReason = it.rejectionReason,
                        pendingRevision = it.pendingRevision?.let { pr ->
                            com.example.data.model.chargemate.PendingRevision(
                                id = pr.id,
                                stationName = pr.stationName,
                                pricePerKwh = pr.pricePerKwh,
                                submittedAt = pr.submittedAt
                            )
                        }
                    )
                }
                
                val customFiltered = synchronized(customStations) { customStations.toList() }
                _stations.value = (_stations.value + customFiltered).distinctBy { it.id }
                
                android.util.Log.d("ApiChargingRepository", "Fetched ${apiStations.size} stations successfully from live server")
            } else {
                android.util.Log.e("ApiChargingRepository", "Fetch stations failed on live server: ${stationsResponse.code()}")
            }

            val bookingsResponse = NetworkClient.apiService.getBookings("Bearer $authToken")
            if (bookingsResponse.isSuccessful && bookingsResponse.body() != null) {
                val apiBookings = bookingsResponse.body()!!
                _bookings.value = apiBookings.map {
                    ChargingBooking(
                        id = it.id,
                        driverId = it.driverId,
                        stationId = it.stationId,
                        selectedKwh = it.selectedKwh ?: it.selectedHours ?: 2.0,
                        pricePerKwh = it.pricePerKwh ?: it.pricePerHour ?: 3.0,
                        totalAmount = it.totalAmount,
                        bookingStatus = it.bookingStatus,
                        createdAt = it.createdAt
                    )
                }
                android.util.Log.d("ApiChargingRepository", "Fetched ${apiBookings.size} bookings successfully from live server")
            } else {
                android.util.Log.e("ApiChargingRepository", "Fetch bookings failed on live server: ${bookingsResponse.code()}")
            }

            try {
                val intentsResponse = NetworkClient.apiService.getStationIntents("Bearer $authToken")
                if (intentsResponse.isSuccessful && intentsResponse.body() != null) {
                    _stationIntents.value = intentsResponse.body()!!.mapValues { it.value.toSet() }
                    android.util.Log.d("ApiChargingRepository", "Fetched station intents successfully from live server")
                }
            } catch (e: Exception) {
                android.util.Log.e("ApiChargingRepository", "Fetch station intents failed from live server", e)
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "seedServerData network exception", e)
        }
    }

    override suspend fun getEVModels(): List<EVModel> {
        return try {
            val response = NetworkClient.apiService.getEVModels()
            if (response.isSuccessful && response.body() != null) {
                response.body()!!
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "getEVModels failed", e)
            emptyList()
        }
    }

    override suspend fun getEVProfiles(userId: String): List<EVProfile> {
        return try {
            val response = NetworkClient.apiService.getEVProfiles("Bearer $authToken")
            if (response.isSuccessful && response.body() != null) {
                response.body()!!
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "getEVProfiles failed", e)
            emptyList()
        }
    }

    override suspend fun createEVProfile(profile: EVProfile): EVProfile? {
        return try {
            val response = NetworkClient.apiService.createEVProfile("Bearer $authToken", profile)
            if (response.isSuccessful) {
                response.body()
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "createEVProfile failed", e)
            null
        }
    }

    override suspend fun updateEVProfile(profile: EVProfile): EVProfile? {
        return try {
            val response = NetworkClient.apiService.updateEVProfile("Bearer $authToken", profile.id, profile)
            if (response.isSuccessful) {
                response.body()
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "updateEVProfile failed", e)
            null
        }
    }

    override suspend fun deleteEVProfile(profileId: String, userId: String): Boolean {
        return try {
            val response = NetworkClient.apiService.deleteEVProfile("Bearer $authToken", profileId)
            response.isSuccessful
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "deleteEVProfile failed", e)
            false
        }
    }

    override suspend fun joinQueue(stationId: String, driverId: String, estimatedArrival: Long): Int? {
        return try {
            val res = NetworkClient.apiService.joinQueue("Bearer $authToken", stationId, com.example.data.model.chargemate.QueueRequest(estimatedArrival))
            if (res.isSuccessful) res.body()?.position else null
        } catch (e: Exception) { null }
    }

    override suspend fun leaveQueue(stationId: String, driverId: String): Boolean {
        return try {
            NetworkClient.apiService.leaveQueue("Bearer $authToken", stationId).isSuccessful
        } catch (e: Exception) { false }
    }

    override suspend fun updateQueueEta(stationId: String, driverId: String, estimatedArrival: Long): Int? {
        return try {
            val res = NetworkClient.apiService.updateQueueEta("Bearer $authToken", stationId, com.example.data.model.chargemate.QueueRequest(estimatedArrival))
            if (res.isSuccessful) res.body()?.position else null
        } catch (e: Exception) { null }
    }

    override suspend fun getQueueState(stationId: String): List<com.example.data.model.chargemate.QueueEntry> {
        return try {
            val res = NetworkClient.apiService.getQueueState("Bearer $authToken", stationId)
            if (res.isSuccessful) res.body() ?: emptyList() else emptyList()
        } catch (e: Exception) { emptyList() }
    }
}
