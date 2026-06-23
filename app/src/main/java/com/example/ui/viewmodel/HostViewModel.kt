package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
 * HostViewModel manages charging station configurations, registration of new stations,
 * and price adjustment configurations from the host's perspective.
 */
class HostViewModel(
    private val repository: ChargingRepository = DummyChargingRepository.instance
) : ViewModel() {

    private val _hostId = MutableStateFlow("host_alice")
    val hostId: StateFlow<String> = _hostId.asStateFlow()

    // Get host stations (StateFlow mapping to host ID)
    val hostStations: StateFlow<List<ChargingStation>> = repository.stations
        .map { list -> list.filter { it.hostId == _hostId.value } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Add charging station
     */
    fun addChargingStation(name: String, address: String, pricePerHour: Double) {
        repository.registerNewChargingStation(
            hostId = _hostId.value,
            stationName = name,
            address = address,
            pricePerHour = pricePerHour,
            isAvailable = true
        )
    }

    /**
     * Alias for Add Charging Station
     */
    fun addStation(name: String, address: String, pricePerHour: Double) {
        addChargingStation(name, address, pricePerHour)
    }

    /**
     * Update station price per hour
     */
    fun updatePricePerHour(stationId: String, newPrice: Double) {
        repository.updatePricePerHour(stationId, newPrice)
    }

    /**
     * Alias for Update Station Price
     */
    fun updateStationPrice(stationId: String, newPrice: Double) {
        updatePricePerHour(stationId, newPrice)
    }
}
