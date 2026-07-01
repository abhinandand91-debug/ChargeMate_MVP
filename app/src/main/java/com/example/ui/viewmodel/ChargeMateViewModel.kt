package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.chargemate.*
import com.example.data.repository.ChargingRepository
import com.example.data.repository.DummyChargingRepository
import com.example.data.repository.ApiChargingRepository
import com.example.data.network.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

enum class ChargeMateRole {
    UNDECIDED, DRIVER, HOST
}

class ChargeMateViewModel : ViewModel() {

    // Toggle for server-connected live testing mode vs offline local mock mode
    private val _useLiveServer = MutableStateFlow(false)
    val useLiveServer: StateFlow<Boolean> = _useLiveServer.asStateFlow()

    fun setUseLiveServer(enabled: Boolean) {
        _useLiveServer.value = enabled
        android.util.Log.d("ChargeMateViewModel", "Live server mode toggled: $enabled")
    }

    private val _liveServerUrl = MutableStateFlow(NetworkClient.getActiveBaseUrl())
    val liveServerUrl: StateFlow<String> = _liveServerUrl.asStateFlow()

    fun setLiveServerUrl(url: String) {
        _liveServerUrl.value = url
        NetworkClient.updateBaseUrl(url)
    }

    // Active repository based on selected mode
    val activeRepository: ChargingRepository
        get() = if (_useLiveServer.value) ApiChargingRepository.instance else DummyChargingRepository.instance

    // Backward compatibility alias for existing UI screens
    val repository: ChargingRepository
        get() = activeRepository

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

    private val _driverWalletBalance = MutableStateFlow(85.50)
    val driverWalletBalance: StateFlow<Double> = _driverWalletBalance.asStateFlow()

    // Authenticated user state
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // Expose stations and bookings dynamically
    private val _stations = MutableStateFlow<List<ChargingStation>>(emptyList())
    val stations: StateFlow<List<ChargingStation>> = _stations.asStateFlow()

    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    init {
        viewModelScope.launch {
            _useLiveServer.collect { isLive ->
                android.util.Log.d("ChargeMateViewModel", "Repository switched! Live server mode: $isLive")
                val repo = if (isLive) ApiChargingRepository.instance else DummyChargingRepository.instance
                
                // Clear state when switching modes
                _stations.value = emptyList()
                _bookings.value = emptyList()
                
                launch {
                    repo.stations.collect {
                        _stations.value = it
                    }
                }
                launch {
                    repo.bookings.collect {
                        _bookings.value = it
                    }
                }
            }
        }
    }

    fun loginWithServer(email: String, password: String, role: ChargeMateRole, onResult: (Boolean) -> Unit) {
        if (email.isBlank() || password.length < 4) {
            _authError.value = "Please enter a valid email and minimum 4-digit password."
            onResult(false)
            return
        }
        
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            
            val roleStr = if (role == ChargeMateRole.DRIVER) "DRIVER" else "HOST"
            
            if (_useLiveServer.value) {
                // REAL LIVE SERVER LOGIN FLOW
                android.util.Log.d("ChargeMateViewModel", "Attempting real backend authentication for $email as $roleStr")
                try {
                    val response = NetworkClient.apiService.login(LoginRequest(email.trim(), password, roleStr))
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        if (body.status == "success") {
                            val apiUser = body.user!!
                            val user = User(
                                id = apiUser.id,
                                name = apiUser.name,
                                email = apiUser.email
                            )
                            _currentUser.value = user
                            _currentRole.value = role
                            
                            val savedUserId = apiUser.id
                            if (role == ChargeMateRole.DRIVER) {
                                _driverId.value = savedUserId
                                _driverWalletBalance.value = body.driverProfile?.walletBalance ?: 85.50
                            } else {
                                _hostId.value = savedUserId
                            }
                            
                            // Save JWT token to ApiChargingRepository
                            ApiChargingRepository.instance.authToken = body.token ?: ""
                            
                            // Seed/load live server data
                            activeRepository.seedServerData()
                            
                            android.util.Log.d("ChargeMateViewModel", "Real backend login successful! User: ${user.name}")
                            _isAuthenticating.value = false
                            onResult(true)
                        } else {
                            _authError.value = body.message ?: "Authentication failed."
                            _isAuthenticating.value = false
                            onResult(false)
                        }
                    } else {
                        val errorMsg = "Backend server returned error: ${response.code()}"
                        android.util.Log.e("ChargeMateViewModel", errorMsg)
                        _authError.value = "Unable to connect to mock-server. Is it running on your PC? (error code: ${response.code()})"
                        _isAuthenticating.value = false
                        onResult(false)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ChargeMateViewModel", "Network exception during login", e)
                    _authError.value = "Backend server offline. Please make sure to run: node mock-server.js on your computer."
                    _isAuthenticating.value = false
                    onResult(false)
                }
            } else {
                // OFFLINE LOCAL MOCK LOGIN FLOW
                android.util.Log.d("ChargeMateViewModel", "Using offline mock login for $email")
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
                    _driverWalletBalance.value = 85.50
                } else {
                    _hostId.value = userId
                }
                
                // Seed server data dynamically upon authorized login success
                activeRepository.seedServerData()
                
                _isAuthenticating.value = false
                onResult(true)
            }
        }
    }

    fun logout() {
        android.util.Log.d("ChargeMateViewModel", "Logging out user: ${_currentUser.value?.name}")
        _currentUser.value = null
        _currentRole.value = ChargeMateRole.UNDECIDED
        _hostId.value = ""
        _driverId.value = ""
        _selectedStation.value = null
        _activeBooking.value = null
        
        // Wipe all cached/seed items to enforce clean state
        DummyChargingRepository.instance.clearAllData()
        ApiChargingRepository.instance.clearAllData()
    }

    fun selectRole(role: ChargeMateRole) {
        _currentRole.value = role
    }

    fun selectStation(stationId: String) {
        _selectedStation.value = activeRepository.getStationById(stationId)
    }

    fun selectHours(hours: Double) {
        _selectedHours.value = hours
    }

    fun createBooking(stationId: String, driverId: String, hours: Double, price: Double, onResult: (ChargingBooking) -> Unit) {
        viewModelScope.launch {
            val booking = activeRepository.createChargingBooking(
                driverId = driverId,
                stationId = stationId,
                selectedHours = hours,
                pricePerHour = price
            )
            _activeBooking.value = booking
            _driverWalletBalance.value = (_driverWalletBalance.value - (hours * price)).coerceAtLeast(0.0)
            onResult(booking)
        }
    }

    fun addStation(
        name: String,
        address: String,
        pricePerHour: Double,
        chargerType: String = "Type 2",
        powerKw: Double = 11.0,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        imageUrl: String? = null,
        onResult: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            activeRepository.registerNewChargingStation(
                hostId = _hostId.value,
                stationName = name,
                address = address,
                pricePerHour = pricePerHour,
                isAvailable = true,
                chargerType = chargerType,
                powerKw = powerKw,
                latitude = latitude,
                longitude = longitude,
                imageUrl = imageUrl
            )
            onResult?.invoke()
        }
    }

    fun updatePricePerHour(stationId: String, newPrice: Double) {
        viewModelScope.launch {
            activeRepository.updatePricePerHour(stationId, newPrice)
            // Refresh detail screen if same station is selected
            if (_selectedStation.value?.id == stationId) {
                _selectedStation.value = activeRepository.getStationById(stationId)
            }
        }
    }

    fun updateStationDetails(
        stationId: String,
        name: String,
        address: String,
        pricePerHour: Double,
        chargerType: String,
        powerKw: Double,
        imageUrl: String?,
        latitude: Double,
        longitude: Double,
        onResult: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val success = activeRepository.updateStationDetails(
                stationId = stationId,
                name = name,
                address = address,
                pricePerHour = pricePerHour,
                chargerType = chargerType,
                powerKw = powerKw,
                imageUrl = imageUrl,
                latitude = latitude,
                longitude = longitude
            )
            if (success) {
                // Refresh detail screen if same station is selected
                if (_selectedStation.value?.id == stationId) {
                    _selectedStation.value = activeRepository.getStationById(stationId)
                }
                onResult?.invoke()
            }
        }
    }

    fun approveBooking(bookingId: String) {
        viewModelScope.launch {
            activeRepository.updateBookingStatus(bookingId, "APPROVED")
        }
    }

    fun rejectBooking(bookingId: String) {
        viewModelScope.launch {
            activeRepository.updateBookingStatus(bookingId, "CANCELLED")
        }
    }

    fun completeBooking(bookingId: String) {
        viewModelScope.launch {
            activeRepository.updateBookingStatus(bookingId, "COMPLETED")
        }
    }

    fun topUpWallet(amount: Double) {
        viewModelScope.launch {
            if (_useLiveServer.value) {
                try {
                    val response = NetworkClient.apiService.topUpWallet(
                        token = "Bearer ${ApiChargingRepository.instance.authToken}",
                        request = TopUpRequest(userId = _driverId.value, amount = amount)
                    )
                    if (response.isSuccessful && response.body() != null) {
                        _driverWalletBalance.value = response.body()!!.walletBalance
                        android.util.Log.d("ChargeMateViewModel", "Live Wallet top-up successful: new balance = ${response.body()!!.walletBalance}")
                    } else {
                        android.util.Log.e("ChargeMateViewModel", "Live Wallet top-up failed on server: ${response.code()}")
                        _driverWalletBalance.value += amount
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ChargeMateViewModel", "Live Wallet top-up network exception", e)
                    _driverWalletBalance.value += amount
                }
            } else {
                _driverWalletBalance.value += amount
                android.util.Log.d("ChargeMateViewModel", "Offline Wallet top-up successful: new balance = ${_driverWalletBalance.value}")
            }
        }
    }
}
