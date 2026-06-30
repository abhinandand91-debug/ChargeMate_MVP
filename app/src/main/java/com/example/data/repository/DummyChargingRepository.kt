package com.example.data.repository

import com.example.data.model.chargemate.ChargingStation
import com.example.data.model.chargemate.ChargingBooking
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
    override fun registerNewChargingStation(
        hostId: String,
        stationName: String,
        address: String,
        pricePerHour: Double,
        isAvailable: Boolean,
        chargerType: String,
        powerKw: Double
    ): ChargingStation {
        val newStation = ChargingStation(
            id = "station_${UUID.randomUUID().toString().take(6)}",
            hostId = hostId,
            stationName = stationName,
            address = address,
            pricePerHour = pricePerHour,
            isAvailable = isAvailable,
            chargerType = chargerType,
            powerKw = powerKw
        )
        addChargingStation(newStation)
        return newStation
    }

    /**
     * Update the price per hour of an existing charging station.
     */
    override fun updatePricePerHour(stationId: String, newPrice: Double): Boolean {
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

    /**
     * Create a brand new booking request for an EV driver.
     */
    override fun createChargingBooking(
        driverId: String,
        stationId: String,
        selectedHours: Double,
        pricePerHour: Double
    ): ChargingBooking {
        val newBooking = ChargingBooking(
            id = "booking_${UUID.randomUUID().toString().take(6)}",
            driverId = driverId,
            stationId = stationId,
            selectedHours = selectedHours,
            pricePerHour = pricePerHour,
            totalAmount = selectedHours * pricePerHour,
            bookingStatus = "PENDING"
        )
        val currentBookings = _bookings.value.toMutableList()
        currentBookings.add(newBooking)
        _bookings.value = currentBookings
        return newBooking
    }

    /**
     * Allows hosts to update the booking status (e.g. APPROVED, COMPLETED, CANCELLED).
     */
    override fun updateBookingStatus(bookingId: String, newStatus: String): Boolean {
        val currentBookings = _bookings.value.toMutableList()
        val index = currentBookings.indexOfFirst { it.id == bookingId }
        return if (index != -1) {
            val updatedBooking = currentBookings[index].copy(bookingStatus = newStatus)
            currentBookings[index] = updatedBooking
            _bookings.value = currentBookings
            true
        } else {
            false
        }
    }

    override fun clearAllData() {
        _stations.value = emptyList()
        _bookings.value = emptyList()
    }

    override fun seedServerData() {
        _stations.value = listOf(
            ChargingStation(
                id = "station_1",
                hostId = "host_alice",
                stationName = "Sunnyvale Green Driveway Charge",
                address = "148 S Sunnyvale Ave, Sunnyvale, CA 94086",
                pricePerHour = 3.50,
                isAvailable = true,
                chargerType = "Type 2",
                powerKw = 11.0
            ),
            ChargingStation(
                id = "station_2",
                hostId = "host_bob",
                stationName = "Metro Mall Commercial Hub",
                address = "550 El Camino Real, Redwoods, CA 94087",
                pricePerHour = 5.00,
                isAvailable = true,
                chargerType = "NACS",
                powerKw = 50.0
            ),
            ChargingStation(
                id = "station_3",
                hostId = "host_alice",
                stationName = "Residential Driveway Charger",
                address = "812 Mary Ave, Sunnyvale, CA 94086",
                pricePerHour = 2.25,
                isAvailable = false,
                chargerType = "CCS2",
                powerKw = 7.4
            )
        )
    }
}
