package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.ChargingStation
import com.example.data.repository.ChargingRepository
import com.example.data.repository.DummyChargingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * DriverViewModel manages station searches, route and distance previews, energy calculations,
 * and time/rate confirmation bookings from the driver's perspective.
 */
class DriverViewModel(
    private val repository: ChargingRepository = DummyChargingRepository.instance
) : ViewModel() {

    private val _driverId = MutableStateFlow("driver_john")
    val driverId: StateFlow<String> = _driverId.asStateFlow()

    private val _selectedStation = MutableStateFlow<ChargingStation?>(null)
    val selectedStation: StateFlow<ChargingStation?> = _selectedStation.asStateFlow()

    // Get available stations
    val availableStations: StateFlow<List<ChargingStation>> = repository.stations
        .map { list -> list.filter { it.isAvailable } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Get selected station by id
     */
    fun getStationById(id: String): ChargingStation? {
        val station = repository.getStationById(id)
        _selectedStation.value = station
        return station
    }

    /**
     * Get selected station state flow
     */
    fun getSelectedStationFlow(): StateFlow<ChargingStation?> = selectedStation

    /**
     * Calculate charging amount
     */
    fun calculateChargingAmount(hours: Double, pricePerHour: Double): Double {
        return hours * pricePerHour
    }

    /**
     * Alias for Calculate Charging Amount
     */
    fun calculateAmount(hours: Double, pricePerHour: Double): Double {
        return calculateChargingAmount(hours, pricePerHour)
    }

    /**
     * Create booking
     */
    fun createBooking(stationId: String, driverId: String, hours: Double, price: Double): ChargingBooking {
        return repository.createChargingBooking(
            driverId = driverId,
            stationId = stationId,
            selectedHours = hours,
            pricePerHour = price
        )
    }
}
