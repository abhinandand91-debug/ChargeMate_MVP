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

    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    override val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    override fun getChargingStations(): List<ChargingStation> {
        return _stations.value
    }

    override fun getStationById(id: String): ChargingStation? {
        return _stations.value.find { it.id == id }
    }

    override fun addChargingStation(station: ChargingStation) {
        val current = _stations.value.toMutableList()
        current.add(station)
        _stations.value = current
    }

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
        android.util.Log.d("ApiChargingRepository", "registerNewChargingStation called: $stationName")
        return try {
            val response = NetworkClient.apiService.registerStation(
                token = "Bearer $authToken",
                request = AddStationRequest(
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
            )
            if (response.isSuccessful && response.body() != null) {
                val apiStation = response.body()!!
                val station = ChargingStation(
                    id = apiStation.id,
                    hostId = apiStation.hostId,
                    stationName = apiStation.stationName,
                    address = apiStation.address,
                    pricePerHour = apiStation.pricePerHour,
                    isAvailable = apiStation.isAvailable,
                    chargerType = apiStation.chargerType ?: chargerType,
                    powerKw = apiStation.powerKw ?: powerKw,
                    latitude = apiStation.latitude ?: latitude,
                    longitude = apiStation.longitude ?: longitude,
                    imageUrl = apiStation.imageUrl ?: imageUrl
                )
                addChargingStation(station)
                android.util.Log.d("ApiChargingRepository", "Successfully registered station with backend: ${station.id}")
                station
            } else {
                android.util.Log.e("ApiChargingRepository", "Register station failed on server: ${response.code()} - falling back locally")
                val fallback = ChargingStation("station_api_fallback_${UUID.randomUUID().toString().take(6)}", hostId, stationName, address, pricePerHour, isAvailable, chargerType, powerKw, latitude, longitude, imageUrl)
                addChargingStation(fallback)
                fallback
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Register station network error - falling back locally", e)
            val fallback = ChargingStation("station_api_fallback_${UUID.randomUUID().toString().take(6)}", hostId, stationName, address, pricePerHour, isAvailable, chargerType, powerKw, latitude, longitude, imageUrl)
            addChargingStation(fallback)
            fallback
        }
    }

    override suspend fun updatePricePerHour(stationId: String, newPrice: Double): Boolean {
        android.util.Log.d("ApiChargingRepository", "updatePricePerHour called: stationId=$stationId, newPrice=$newPrice")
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
                    current[index] = current[index].copy(pricePerHour = newPrice)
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
        android.util.Log.d("ApiChargingRepository", "updateStationDetails called: stationId=$stationId")
        return try {
            val response = NetworkClient.apiService.updateStationDetails(
                token = "Bearer $authToken",
                stationId = stationId,
                request = UpdatePriceRequest(
                    pricePerHour = pricePerHour,
                    stationName = name,
                    address = address,
                    chargerType = chargerType,
                    powerKw = powerKw,
                    imageUrl = imageUrl,
                    latitude = latitude,
                    longitude = longitude
                )
            )
            if (response.isSuccessful) {
                val current = _stations.value.toMutableList()
                val index = current.indexOfFirst { it.id == stationId }
                if (index != -1) {
                    current[index] = current[index].copy(
                        stationName = name,
                        address = address,
                        pricePerHour = pricePerHour,
                        chargerType = chargerType,
                        powerKw = powerKw,
                        imageUrl = imageUrl,
                        latitude = latitude,
                        longitude = longitude
                    )
                    _stations.value = current
                }
                android.util.Log.d("ApiChargingRepository", "Successfully updated station details for $stationId on server")
                true
            } else {
                android.util.Log.e("ApiChargingRepository", "Update station details failed on server: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Update station details network exception", e)
            false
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
        selectedHours: Double,
        pricePerHour: Double
    ): ChargingBooking {
        android.util.Log.d("ApiChargingRepository", "createChargingBooking called for station: $stationId")
        return try {
            val response = NetworkClient.apiService.createBooking(
                token = "Bearer $authToken",
                request = CreateBookingRequest(stationId, selectedHours, pricePerHour)
            )
            if (response.isSuccessful && response.body() != null) {
                val apiBooking = response.body()!!
                val booking = ChargingBooking(
                    id = apiBooking.id,
                    driverId = apiBooking.driverId,
                    stationId = apiBooking.stationId,
                    selectedHours = apiBooking.selectedHours,
                    pricePerHour = apiBooking.pricePerHour,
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
                    "This charging station has already been booked by another driver! Please select a different time or station."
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

    override suspend fun createHoldBooking(stationId: String): Boolean {
        android.util.Log.d("ApiChargingRepository", "createHoldBooking called for station: $stationId")
        return try {
            val response = NetworkClient.apiService.createHoldBooking(
                token = "Bearer $authToken",
                request = CreateHoldRequest(stationId)
            )
            if (response.isSuccessful && response.body() != null) {
                val apiBooking = response.body()!!
                val booking = ChargingBooking(
                    id = apiBooking.id,
                    driverId = apiBooking.driverId,
                    stationId = apiBooking.stationId,
                    selectedHours = apiBooking.selectedHours,
                    pricePerHour = apiBooking.pricePerHour,
                    totalAmount = apiBooking.totalAmount,
                    bookingStatus = apiBooking.bookingStatus,
                    createdAt = apiBooking.createdAt
                )
                val current = _bookings.value.toMutableList()
                current.removeAll { it.id == booking.id || (it.stationId == stationId && it.bookingStatus == "HOLD") }
                current.add(booking)
                _bookings.value = current
                android.util.Log.d("ApiChargingRepository", "Successfully created HOLD booking on server: ${booking.id}")
                true
            } else {
                android.util.Log.e("ApiChargingRepository", "Create HOLD booking failed on server: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "Create HOLD booking exception", e)
            false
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
        _stations.value = emptyList()
        _bookings.value = emptyList()
        authToken = ""
    }

    override suspend fun validateQRCode(stationId: String): com.example.data.network.QrValidationResponse? {
        return try {
            val response = NetworkClient.apiService.validateQRCode("Bearer $authToken", stationId)
            if (response.isSuccessful && response.body() != null) {
                response.body()!!
            } else {
                android.util.Log.e("ApiChargingRepository", "QR validation failed with code: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("ApiChargingRepository", "QR validation network exception", e)
            null
        }
    }

    override suspend fun seedServerData(isHost: Boolean) {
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
                        hostId = it.hostId,
                        stationName = it.stationName,
                        address = it.address,
                        pricePerHour = it.pricePerHour,
                        isAvailable = it.isAvailable,
                        chargerType = it.chargerType ?: "Type 2",
                        powerKw = it.powerKw ?: 11.0,
                        latitude = it.latitude ?: 18.5204,
                        longitude = it.longitude ?: 73.8567,
                        imageUrl = it.imageUrl
                    )
                }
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
                        selectedHours = it.selectedHours,
                        pricePerHour = it.pricePerHour,
                        totalAmount = it.totalAmount,
                        bookingStatus = it.bookingStatus,
                        createdAt = it.createdAt
                    )
                }
                android.util.Log.d("ApiChargingRepository", "Fetched ${apiBookings.size} bookings successfully from live server")
            } else {
                android.util.Log.e("ApiChargingRepository", "Fetch bookings failed on live server: ${bookingsResponse.code()}")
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
}
