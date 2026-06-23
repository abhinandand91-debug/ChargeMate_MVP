package com.example.data.repository

import android.util.Log
import com.example.data.database.BookingDao
import com.example.data.database.ChargerDao
import com.example.data.model.Booking
import com.example.data.model.ChargingStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class ChargerRepository(
    private val chargerDao: ChargerDao,
    private val bookingDao: BookingDao
) {
    val allStations: Flow<List<ChargingStation>> = chargerDao.getAllStations()
    val allBookings: Flow<List<Booking>> = bookingDao.getAllBookings()

    fun getStationsByHost(hostName: String): Flow<List<ChargingStation>> {
        return chargerDao.getStationsByHost(hostName)
    }

    suspend fun getStationById(id: Int): ChargingStation? = withContext(Dispatchers.IO) {
        chargerDao.getStationById(id)
    }

    suspend fun insertStation(station: ChargingStation): Long = withContext(Dispatchers.IO) {
        chargerDao.insertStation(station)
    }

    suspend fun updateStation(station: ChargingStation) = withContext(Dispatchers.IO) {
        chargerDao.updateStation(station)
    }

    suspend fun deleteStation(station: ChargingStation) = withContext(Dispatchers.IO) {
        chargerDao.deleteStation(station)
    }

    suspend fun getBookingById(id: Int): Booking? = withContext(Dispatchers.IO) {
        bookingDao.getBookingById(id)
    }

    suspend fun insertBooking(booking: Booking): Long = withContext(Dispatchers.IO) {
        bookingDao.insertBooking(booking)
    }

    suspend fun updateBooking(booking: Booking) = withContext(Dispatchers.IO) {
        bookingDao.updateBooking(booking)
    }

    /**
     * Seeds initial EV charging stations to provide an immediate immersive experience.
     * Represents a mix of high-speed chargers and cozy residential driveways.
     */
    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        val existing = chargerDao.getAllStations().first()
        if (existing.isEmpty()) {
            val defaultStations = listOf(
                ChargingStation(
                    name = "Oakwood Residential Oasis",
                    address = "452 Oakwood Ave, Silicon Valley",
                    pricePerKwh = 0.25,
                    maxPowerKw = 22.0,
                    connectorType = "NACS (Tesla)",
                    description = "Cozy residential charging space. Perfect for overnight or weekday work hours. Quiet neighborhood with a small park nearby.",
                    hostName = "John Miller",
                    hostContact = "+1 (555) 349-1022",
                    latitude = 37.7749,
                    longitude = -122.4194,
                    isAvailable = true,
                    averageRating = 4.9f,
                    isResidential = true
                ),
                ChargingStation(
                    name = "Downtown Direct Turbo-Charge",
                    address = "88 Plaza Drive (Level 2), Tech District",
                    pricePerKwh = 0.45,
                    maxPowerKw = 150.0,
                    connectorType = "CCS2",
                    description = "Super fast 150kW commercial DC charger. Right next to 'Daily Grind Coffee Shop'. Discounted coffee while you charge!",
                    hostName = "Downtown Parking Co.",
                    hostContact = "+1 (555) 833-2811",
                    latitude = 37.7833,
                    longitude = -122.4167,
                    isAvailable = true,
                    averageRating = 4.7f,
                    isResidential = false
                ),
                ChargingStation(
                    name = "Scenic Hilltop Solar Plug",
                    address = "12 Skyview Ridge, Marin",
                    pricePerKwh = 0.18,
                    maxPowerKw = 11.0,
                    connectorType = "Type 2",
                    description = "100% solar powered Level 2 driveway charger. Enjoy majestic panoramic valley views. Dedicated security gate.",
                    hostName = "Sophia Lin",
                    hostContact = "+1 (555) 293-8472",
                    latitude = 37.8044,
                    longitude = -122.2712,
                    isAvailable = true,
                    averageRating = 4.8f,
                    isResidential = true
                ),
                ChargingStation(
                    name = "Suburban Driveway Spark",
                    address = "1028 Maple Lane, Heights District",
                    pricePerKwh = 0.22,
                    maxPowerKw = 9.6,
                    connectorType = "NACS (Tesla)",
                    description = "Private carport charging station. Host offers free high-speed Wi-Fi network and a shaded lounge area.",
                    hostName = "Mark & Sarah Green",
                    hostContact = "+1 (555) 902-1249",
                    latitude = 37.6879,
                    longitude = -122.4702,
                    isAvailable = true,
                    averageRating = 4.6f,
                    isResidential = true
                ),
                ChargingStation(
                    name = "Metro Central CCS Fast Hub",
                    address = "705 Broadway Blvd, Transit Center",
                    pricePerKwh = 0.38,
                    maxPowerKw = 50.0,
                    connectorType = "CCS2",
                    description = "Convenient 50kW public charging. Located opposite Metro Mall. High turnover and generally easy to book.",
                    hostName = "EcoCharge Corp",
                    hostContact = "+1 (555) 441-3990",
                    latitude = 37.7858,
                    longitude = -122.4008,
                    isAvailable = false, // Out of service or occupied for demo
                    averageRating = 4.2f,
                    isResidential = false
                )
            )
            for (station in defaultStations) {
                chargerDao.insertStation(station)
            }
            Log.d("ChargerRepository", "Initial charging stations successfully seeded to Room database.")
        }
    }

    // =========================================================================
    // Future API / Backend Integration Placeholders
    // =========================================================================

    /**
     * Placeholder method representing future network synchronization.
     * To connect with a live backend (such as Node.js or Spring Boot API),
     * you would inject a Retrofit/Ktor network api client here, execute
     * the remote endpoint, and store the updated results in the local cache database.
     */
    suspend fun syncWithRemoteBackend() {
        try {
            // val remoteStations = newsApiService.getStationsNearby(...)
            // chargerDao.insertAll(remoteStations)
            Log.d("ChargerRepository", "Backend Sync Requested: Offline-first Room cache is ready.")
        } catch (e: Exception) {
            Log.e("ChargerRepository", "Network sync failed, displaying offline database", e)
        }
    }
}
