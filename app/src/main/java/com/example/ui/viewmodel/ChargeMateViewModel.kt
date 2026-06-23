package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.chargemate.*
import com.example.data.repository.ChargingRepository
import com.example.data.repository.DummyChargingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

enum class ChargeMateRole {
    UNDECIDED, DRIVER, HOST
}

class ChargeMateViewModel(
    val repository: ChargingRepository = DummyChargingRepository.instance
) : ViewModel() {

    // UI state flows
    private val _currentRole = MutableStateFlow(ChargeMateRole.UNDECIDED)
    val currentRole: StateFlow<ChargeMateRole> = _currentRole.asStateFlow()

    private val _selectedStation = MutableStateFlow<ChargingStation?>(null)
    val selectedStation: StateFlow<ChargingStation?> = _selectedStation.asStateFlow()

    private val _selectedHours = MutableStateFlow(1.0)
    val selectedHours: StateFlow<Double> = _selectedHours.asStateFlow()

    private val _activeBooking = MutableStateFlow<ChargingBooking?>(null)
    val activeBooking: StateFlow<ChargingBooking?> = _activeBooking.asStateFlow()

    // Host specifics — starts empty for server auth only
    private val _hostId = MutableStateFlow("")
    val hostId: StateFlow<String> = _hostId.asStateFlow()

    // Driver specifics — starts empty for server auth only
    private val _driverId = MutableStateFlow("")
    val driverId: StateFlow<String> = _driverId.asStateFlow()

    // Authenticated user state
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    fun loginWithServer(email: String, password: String, role: ChargeMateRole, onResult: (Boolean) -> Unit) {
        if (email.isBlank() || password.length < 4) {
            _authError.value = "Please enter a valid email and minimum 4-digit password."
            onResult(false)
            return
        }
        
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            delay(1200) // Simulated network server authentication delay
            
            val normalizedEmail = email.trim().lowercase()
            val shortName = normalizedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            val userId = if (role == ChargeMateRole.DRIVER) "driver_${normalizedEmail.substringBefore("@")}" else "host_${normalizedEmail.substringBefore("@")}"
            
            val user = User(
                id = userId,
                name = shortName,
                email = email
            )
            
            _currentUser.value = user
            _currentRole.value = role
            
            if (role == ChargeMateRole.DRIVER) {
                _driverId.value = userId
            } else {
                _hostId.value = userId
            }
            
            // Seed server data dynamically upon authorized login success
            repository.seedServerData()
            
            _isAuthenticating.value = false
            onResult(true)
        }
    }

    fun logout() {
        _currentUser.value = null
        _currentRole.value = ChargeMateRole.UNDECIDED
        _hostId.value = ""
        _driverId.value = ""
        _selectedStation.value = null
        _activeBooking.value = null
        
        // Wipe all cached/seed items to enforce server auth partition only
        repository.clearAllData()
    }

    // Station list live observation from repository
    val stations: StateFlow<List<ChargingStation>> = repository.stations
    val bookings: StateFlow<List<ChargingBooking>> = repository.bookings

    fun selectRole(role: ChargeMateRole) {
        _currentRole.value = role
    }

    fun selectStation(stationId: String) {
        _selectedStation.value = repository.getStationById(stationId)
    }

    fun selectHours(hours: Double) {
        _selectedHours.value = hours
    }

    fun createBooking(stationId: String, driverId: String, hours: Double, price: Double): ChargingBooking {
        val booking = repository.createChargingBooking(
            driverId = driverId,
            stationId = stationId,
            selectedHours = hours,
            pricePerHour = price
        )
        _activeBooking.value = booking
        return booking
    }

    fun addStation(name: String, address: String, pricePerHour: Double) {
        repository.registerNewChargingStation(
            hostId = _hostId.value,
            stationName = name,
            address = address,
            pricePerHour = pricePerHour,
            isAvailable = true
        )
    }

    fun updatePricePerHour(stationId: String, newPrice: Double) {
        repository.updatePricePerHour(stationId, newPrice)
        // Refresh detail screen if same station is selected
        if (_selectedStation.value?.id == stationId) {
            _selectedStation.value = repository.getStationById(stationId)
        }
    }

    fun approveBooking(bookingId: String) {
        repository.updateBookingStatus(bookingId, "APPROVED")
    }

    fun rejectBooking(bookingId: String) {
        repository.updateBookingStatus(bookingId, "CANCELLED")
    }

    fun completeBooking(bookingId: String) {
        repository.updateBookingStatus(bookingId, "COMPLETED")
    }
}
