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

    private val _bookingError = MutableStateFlow<String?>(null)
    val bookingError: StateFlow<String?> = _bookingError.asStateFlow()

    fun clearBookingError() {
        _bookingError.value = null
    }

    // EV Compatibility States
    private val _evModels = MutableStateFlow<List<EVModel>>(emptyList())
    val evModels: StateFlow<List<EVModel>> = _evModels.asStateFlow()

    private val _evProfiles = MutableStateFlow<List<EVProfile>>(emptyList())
    val evProfiles: StateFlow<List<EVProfile>> = _evProfiles.asStateFlow()

    private val _selectedEvProfile = MutableStateFlow<EVProfile?>(null)
    val selectedEvProfile: StateFlow<EVProfile?> = _selectedEvProfile.asStateFlow()

    private val _showOnlyCompatible = MutableStateFlow(false)
    val showOnlyCompatible: StateFlow<Boolean> = _showOnlyCompatible.asStateFlow()

    private val _carryingOwnCharger = MutableStateFlow(false)
    val carryingOwnCharger: StateFlow<Boolean> = _carryingOwnCharger.asStateFlow()

    // Expose stations and bookings dynamically
    private val _stations = MutableStateFlow<List<ChargingStation>>(emptyList())
    val stations: StateFlow<List<ChargingStation>> = _stations.asStateFlow()

    private val _bookings = MutableStateFlow<List<ChargingBooking>>(emptyList())
    val bookings: StateFlow<List<ChargingBooking>> = _bookings.asStateFlow()

    private var stationsJob: kotlinx.coroutines.Job? = null
    private var bookingsJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            _useLiveServer.collect { isLive ->
                android.util.Log.d("ChargeMateViewModel", "Repository switched! Live server mode: $isLive")
                val repo = if (isLive) ApiChargingRepository.instance else DummyChargingRepository.instance
                
                // Clear state when switching modes
                _stations.value = emptyList()
                _bookings.value = emptyList()
                
                stationsJob?.cancel()
                bookingsJob?.cancel()
                
                stationsJob = launch {
                    repo.stations.collect {
                        _stations.value = it
                    }
                }
                bookingsJob = launch {
                    repo.bookings.collect {
                        _bookings.value = it
                    }
                }
                if (isLive && _currentUser.value != null) {
                    launch {
                        try {
                            repo.seedServerData(isHost = (_currentRole.value == ChargeMateRole.HOST))
                        } catch (e: Exception) {
                            android.util.Log.e("ChargeMateViewModel", "Error seeding server data upon switch", e)
                        }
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
                            activeRepository.seedServerData(isHost = (role == ChargeMateRole.HOST))
                            
                            if (role == ChargeMateRole.DRIVER) {
                                loadEVData()
                            }
                            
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
                activeRepository.seedServerData(isHost = (role == ChargeMateRole.HOST))
                
                if (role == ChargeMateRole.DRIVER) {
                    loadEVData()
                }
                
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
        
        // Reset driver EV-profile-related states
        _carryingOwnCharger.value = false
        _showOnlyCompatible.value = false
        _selectedEvProfile.value = null
        _evProfiles.value = emptyList()
        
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

    fun createHoldBooking(stationId: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val success = activeRepository.createHoldBooking(stationId)
                onResult?.invoke(success)
            } catch (e: Exception) {
                android.util.Log.e("ChargeMateViewModel", "HOLD booking creation failed", e)
                onResult?.invoke(false)
            }
        }
    }

    fun createBooking(stationId: String, driverId: String, hours: Double, price: Double, onResult: (ChargingBooking) -> Unit) {
        _bookingError.value = null
        viewModelScope.launch {
            try {
                val booking = activeRepository.createChargingBooking(
                    driverId = driverId,
                    stationId = stationId,
                    selectedHours = hours,
                    pricePerHour = price
                )
                _activeBooking.value = booking
                _driverWalletBalance.value = (_driverWalletBalance.value - (hours * price)).coerceAtLeast(0.0)
                onResult(booking)
            } catch (e: Exception) {
                _bookingError.value = e.message ?: "This charging station has already been booked by another driver!"
                android.util.Log.e("ChargeMateViewModel", "Booking creation failed", e)
            }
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

    fun deleteStation(stationId: String, onResult: (() -> Unit)? = null) {
        viewModelScope.launch {
            val success = activeRepository.deleteStation(stationId)
            if (success) {
                if (_selectedStation.value?.id == stationId) {
                    _selectedStation.value = null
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

    fun loadEVData() {
        viewModelScope.launch {
            try {
                // Load EV Models
                val models = activeRepository.getEVModels()
                _evModels.value = models
                android.util.Log.d("ChargeMateViewModel", "Loaded ${models.size} EV models")

                // Load Driver's EV Profiles if logged in
                val dId = _driverId.value
                if (dId.isNotEmpty()) {
                    val profiles = activeRepository.getEVProfiles(dId)
                    _evProfiles.value = profiles
                    android.util.Log.d("ChargeMateViewModel", "Loaded ${profiles.size} EV profiles for driver $dId")
                    
                    // Automatically select first profile if none selected
                    if (_selectedEvProfile.value == null && profiles.isNotEmpty()) {
                        _selectedEvProfile.value = profiles.first()
                    } else if (profiles.isEmpty()) {
                        _selectedEvProfile.value = null
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChargeMateViewModel", "Error loading EV data", e)
            }
        }
    }

    fun selectEvProfile(profile: EVProfile?) {
        _selectedEvProfile.value = profile
        android.util.Log.d("ChargeMateViewModel", "Selected EV profile: ${profile?.brand} ${profile?.model}")
    }

    fun setShowOnlyCompatible(enabled: Boolean) {
        _showOnlyCompatible.value = enabled
        android.util.Log.d("ChargeMateViewModel", "Show only compatible Chargers: $enabled")
    }

    fun setCarryingOwnCharger(enabled: Boolean) {
        _carryingOwnCharger.value = enabled
        android.util.Log.d("ChargeMateViewModel", "Driver carrying own charger: $enabled")
    }

    fun saveEVProfile(brand: String, model: String, variant: String, connectors: List<String>, maxAC: Double, maxDC: Double, onResult: (Boolean) -> Unit) {
        val dId = _driverId.value
        if (dId.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val newProfile = EVProfile(
                id = "", // set by repo
                userId = dId,
                brand = brand,
                model = model,
                variant = variant,
                connectors = connectors,
                maxACPowerKw = maxAC,
                maxDCPowerKw = maxDC
            )
            val result = activeRepository.createEVProfile(newProfile)
            if (result != null) {
                loadEVData()
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun updateEVProfile(profileId: String, brand: String, model: String, variant: String, connectors: List<String>, maxAC: Double, maxDC: Double, onResult: (Boolean) -> Unit) {
        val dId = _driverId.value
        if (dId.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val updatedProfile = EVProfile(
                id = profileId,
                userId = dId,
                brand = brand,
                model = model,
                variant = variant,
                connectors = connectors,
                maxACPowerKw = maxAC,
                maxDCPowerKw = maxDC
            )
            val result = activeRepository.updateEVProfile(updatedProfile)
            if (result != null) {
                loadEVData()
                // Update selected profile if it was the one modified
                if (_selectedEvProfile.value?.id == profileId) {
                    _selectedEvProfile.value = result
                }
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun deleteEVProfile(profileId: String, onResult: (Boolean) -> Unit) {
        val dId = _driverId.value
        if (dId.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val success = activeRepository.deleteEVProfile(profileId, dId)
            if (success) {
                loadEVData()
                if (_selectedEvProfile.value?.id == profileId) {
                    _selectedEvProfile.value = null
                }
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }
}
