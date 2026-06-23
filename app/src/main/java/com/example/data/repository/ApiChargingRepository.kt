package com.example.data.repository

import com.example.data.model.chargemate.ChargingStation
import com.example.data.model.chargemate.ChargingBooking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Placeholder implementation of ChargingRepository that would connect with real backend REST APIs / web services.
 * Currently serves as a stub implementation supporting the interface design.
 */
class ApiChargingRepository : ChargingRepository {

    private val _stations = MutableStateFlow<List<ChargingStation>>(emptyList())
    override val stations: StateFlow<List<ChargingStation>> = _stations.asStateFlow()

    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    override val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    override fun getChargingStations(): List<ChargingStation> {
        // Real API implementation would deliver live cached/fresh items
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

    override fun registerNewChargingStation(
        hostId: String,
        stationName: String,
        address: String,
        pricePerHour: Double,
        isAvailable: Boolean
    ): ChargingStation {
        val newStation = ChargingStation(
            id = "station_api_${UUID.randomUUID().toString().take(6)}",
            hostId = hostId,
            stationName = stationName,
            address = address,
            pricePerHour = pricePerHour,
            isAvailable = isAvailable
        )
        addChargingStation(newStation)
        return newStation
    }

    override fun updatePricePerHour(stationId: String, newPrice: Double): Boolean {
        val current = _stations.value.toMutableList()
        val index = current.indexOfFirst { it.id == stationId }
        return if (index != -1) {
            current[index] = current[index].copy(pricePerHour = newPrice)
            _stations.value = current
            true
        } else {
            false
        }
    }

    override fun createChargingBooking(
        driverId: String,
        stationId: String,
        selectedHours: Double,
        pricePerHour: Double
    ): ChargingBooking {
        val newBooking = ChargingBooking(
            id = "booking_api_${UUID.randomUUID().toString().take(6)}",
            driverId = driverId,
            stationId = stationId,
            selectedHours = selectedHours,
            pricePerHour = pricePerHour,
            totalAmount = selectedHours * pricePerHour,
            bookingStatus = "PENDING"
        )
        val current = _bookings.value.toMutableList()
        current.add(newBooking)
        _bookings.value = current
        return newBooking
    }

    override fun updateBookingStatus(bookingId: String, newStatus: String): Boolean {
        val current = _bookings.value.toMutableList()
        val index = current.indexOfFirst { it.id == bookingId }
        return if (index != -1) {
            current[index] = current[index].copy(bookingStatus = newStatus)
            _bookings.value = current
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
        // Real API would fetch fresh data from a server, for now we match mock initial seed
        _stations.value = listOf(
            ChargingStation(
                id = "station_1",
                hostId = "host_alice",
                stationName = "Api Sunnyvale Green Driveway Charge",
                address = "148 S Sunnyvale Ave, Sunnyvale, CA 94086",
                pricePerHour = 3.50,
                isAvailable = true
            )
        )
    }
}
