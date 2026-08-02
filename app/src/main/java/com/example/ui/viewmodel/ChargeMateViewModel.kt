package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.content.SharedPreferences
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
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import android.os.Build

enum class ChargeMateRole {
    UNDECIDED, DRIVER, HOST
}

class ChargeMateViewModel(application: Application) : AndroidViewModel(application) {

    private val walletPrefs: android.content.SharedPreferences = application.getSharedPreferences("chargemate_wallet", android.content.Context.MODE_PRIVATE)

    private val _walletBalance = kotlinx.coroutines.flow.MutableStateFlow(walletPrefs.getFloat("balance", 0f))
    val walletBalance: kotlinx.coroutines.flow.StateFlow<Float> = _walletBalance.asStateFlow()

    private val _walletTransactions = kotlinx.coroutines.flow.MutableStateFlow<List<String>>(
        walletPrefs.getStringSet("transactions", emptySet())?.toList() ?: emptyList()
    )
    val walletTransactions: kotlinx.coroutines.flow.StateFlow<List<String>> = _walletTransactions.asStateFlow()

    fun addMoneyToWallet(amount: Float) {
        val newBalance = _walletBalance.value + amount
        _walletBalance.value = newBalance
        walletPrefs.edit().putFloat("balance", newBalance).apply()

        val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
        val date = sdf.format(java.util.Date())
        val tx = "Added ₹$amount on $date"
        
        val newTxs = _walletTransactions.value.toMutableList()
        newTxs.add(0, tx)
        _walletTransactions.value = newTxs
        walletPrefs.edit().putStringSet("transactions", newTxs.toSet()).apply()
    }



    private val sharedPrefs: SharedPreferences = application.getSharedPreferences("chargemate_favorites", Context.MODE_PRIVATE)

    private val _favoriteStationIds = MutableStateFlow<Set<String>>(sharedPrefs.getStringSet("favorites", emptySet()) ?: emptySet())
    val favoriteStationIds: StateFlow<Set<String>> = _favoriteStationIds.asStateFlow()

    fun toggleFavorite(stationId: String) {
        val current = _favoriteStationIds.value.toMutableSet()
        if (current.contains(stationId)) {
            current.remove(stationId)
        } else {
            current.add(stationId)
        }
        _favoriteStationIds.value = current
        sharedPrefs.edit().putStringSet("favorites", current).apply()
    }

    private val _rankedStations = MutableStateFlow<List<ChargingStation>>(emptyList())
    val rankedStations: StateFlow<List<ChargingStation>> = _rankedStations.asStateFlow()

    fun fetchRankedStations(lat: Double, lng: Double, radius: Double? = null) {
        viewModelScope.launch {
            val ranked = activeRepository.getNearbyChargers(lat, lng, radius)
                _rankedStations.value = ranked
        }
    }

    // Toggle for server-connected live testing mode vs offline local mock mode
    private val _useLiveServer = MutableStateFlow(true)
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
    private val _activeRepository = MutableStateFlow<ChargingRepository>(DummyChargingRepository.instance)

    val activeRepository: ChargingRepository
        get() = _activeRepository.value

    // Backward compatibility alias for existing UI screens
    val repository: ChargingRepository
        get() = _activeRepository.value

    // UI state flows
    private val _currentRole = MutableStateFlow(ChargeMateRole.UNDECIDED)
    val currentRole: StateFlow<ChargeMateRole> = _currentRole.asStateFlow()

    private val _selectedStation = MutableStateFlow<ChargingStation?>(null)
    val selectedStation: StateFlow<ChargingStation?> = _selectedStation.asStateFlow()

    private val _selectedKwh = MutableStateFlow(15.0)
    val selectedKwh: StateFlow<Double> = _selectedKwh.asStateFlow()

    private val _activeBooking = MutableStateFlow<ChargingBooking?>(null)
    val activeBooking: StateFlow<ChargingBooking?> = _activeBooking.asStateFlow()

    // Host specifics — starts empty for server auth only
    private val _hostId = MutableStateFlow("")
    val hostId: StateFlow<String> = _hostId.asStateFlow()

    // Driver specifics — starts empty for server auth only
    private val _driverId = MutableStateFlow("")
    val driverId: StateFlow<String> = _driverId.asStateFlow()

    private val _driverWalletBalance = MutableStateFlow(0.00)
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

    private val _networkError = MutableStateFlow<String?>(null)
    val networkError: StateFlow<String?> = _networkError.asStateFlow()

    fun clearBookingError() {
        _bookingError.value = null
    }

    fun clearNetworkError() {
        _networkError.value = null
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

    private val _stationIntents = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val stationIntents: StateFlow<Map<String, Set<String>>> = _stationIntents.asStateFlow()

    private var stationsJob: kotlinx.coroutines.Job? = null
    private var bookingsJob: kotlinx.coroutines.Job? = null
    private var intentsJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            _useLiveServer.collect { isLive ->
                android.util.Log.d("ChargeMateViewModel", "Repository switched! Live server mode: $isLive")
                _networkError.value = null
                val repo = if (isLive) ApiChargingRepository.instance else DummyChargingRepository.instance
                _activeRepository.value = repo
                
                // Clear state when switching modes
                _stations.value = emptyList()
                _bookings.value = emptyList()
                _stationIntents.value = emptyMap()
                
                stationsJob?.cancel()
                bookingsJob?.cancel()
                intentsJob?.cancel()
                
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
                intentsJob = launch {
                    repo.stationIntents.collect {
                        _stationIntents.value = it
                    }
                }
                if (isLive && _currentUser.value != null) {
                    launch {
                        try {
                            repo.seedServerData(isHost = (_currentRole.value == ChargeMateRole.HOST), hostId = if (_currentRole.value == ChargeMateRole.HOST) _hostId.value else null)
                        } catch (e: Exception) {
                            android.util.Log.e("ChargeMateViewModel", "Error seeding server data upon switch", e)
                            _networkError.value = "Failed to synchronize with server. Using cached data."
                        }
                    }
                }
            }
        }
    }

    private fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.PRODUCT.indexOf("sdk_google") != -1
                || Build.PRODUCT.indexOf("google_sdk") != -1
                || Build.PRODUCT.indexOf("sdk") != -1
                || Build.PRODUCT.indexOf("sdk_x86") != -1
                || Build.PRODUCT.indexOf("vbox86p") != -1
                || Build.PRODUCT.indexOf("emulator") != -1
                || Build.PRODUCT.indexOf("simulator") != -1
    }

    
    private val _razorpayOrder = kotlinx.coroutines.flow.MutableStateFlow<com.example.data.model.chargemate.RazorpayOrderResponse?>(null)
    val razorpayOrder: kotlinx.coroutines.flow.StateFlow<com.example.data.model.chargemate.RazorpayOrderResponse?> = _razorpayOrder.asStateFlow()

    fun createRazorpayOrder(amount: Double) {
        if (activeRepository !is com.example.data.repository.ApiChargingRepository) return
        val authToken = (activeRepository as com.example.data.repository.ApiChargingRepository).authToken
        viewModelScope.launch {
            try {
                val response = com.example.data.network.NetworkClient.apiService.createRazorpayOrder("Bearer $authToken", com.example.data.model.chargemate.RazorpayOrderRequest(amount))
                if (response.isSuccessful) {
                    _razorpayOrder.value = response.body()
                } else {
                    android.util.Log.e("Razorpay", "Failed to create order: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("Razorpay", "Exception creating order", e)
            }
        }
    }

    fun clearRazorpayOrder() {
        _razorpayOrder.value = null
    }

    fun verifyRazorpayPayment(orderId: String, paymentId: String, signature: String) {
        if (activeRepository !is com.example.data.repository.ApiChargingRepository) return
        val authToken = (activeRepository as com.example.data.repository.ApiChargingRepository).authToken
        viewModelScope.launch {
            try {
                val response = com.example.data.network.NetworkClient.apiService.verifyRazorpayPayment("Bearer $authToken", com.example.data.model.chargemate.RazorpayVerifyRequest(orderId, paymentId, signature))
                if (response.isSuccessful) {
                    response.body()?.walletBalance?.let { balance ->
                        _driverWalletBalance.value = balance
                    }
                    android.util.Log.d("Razorpay", "Payment verified successfully")
                } else {
                    android.util.Log.e("Razorpay", "Failed to verify payment: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("Razorpay", "Exception verifying payment", e)
            }
        }
    }

    fun registerWithServer(name: String, email: String, password: String, role: ChargeMateRole, phone: String? = null, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            try {
                val request = com.example.data.network.RegisterRequest(
                    name = name,
                    email = email,
                    password = password,
                    role = role.name,
                    phone = phone
                )
                val response = com.example.data.network.NetworkClient.apiService.register(request)
                if (response.isSuccessful) {
                    // Success! Now log in
                    loginWithServer(email, password, role, onResult)
                } else {
                    if (response.code() == 409) {
                        _authError.value = "Email is already registered"
                    } else if (response.code() == 400) {
                        _authError.value = "Missing fields"
                    } else {
                        _authError.value = "Registration error: ${response.code()}"
                    }
                    onResult(false)
                    _isAuthenticating.value = false
                }
            } catch (e: Exception) {
                _authError.value = "Network error"
                onResult(false)
                _isAuthenticating.value = false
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
                val activeUrl = NetworkClient.getActiveBaseUrl()
                android.util.Log.d("ChargeMateViewModel", "Attempting real backend authentication for $email as $roleStr to $activeUrl")
                try {
                    val response = NetworkClient.apiService.login(LoginRequest(email.trim(), password, roleStr))
                    val body = response.body()
                    if (response.isSuccessful && body != null) {
                        if (body.status == "success") {
                            val apiUser = body.user
                            if (apiUser != null) {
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
                                activeRepository.seedServerData(isHost = (role == ChargeMateRole.HOST), hostId = if (role == ChargeMateRole.HOST) _hostId.value else null)
                                
                                if (role == ChargeMateRole.DRIVER) {
                                    loadEVData()
                                }

                                registerPushToken()
                                if (role == ChargeMateRole.DRIVER) { loadWalletTransactions() }
                                
                                android.util.Log.d("ChargeMateViewModel", "Real backend login successful! User: ${user.name}")
                                _isAuthenticating.value = false
                                onResult(true)
                            } else {
                                _authError.value = "User profile was missing in login response."
                                _isAuthenticating.value = false
                                onResult(false)
                            }
                        } else {
                            _authError.value = body.message ?: "Authentication failed."
                            _isAuthenticating.value = false
                            onResult(false)
                        }
                    } else {
                        val errorBodyString = response.errorBody()?.string()
                        val errorMessage = try {
                            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                            val adapter = moshi.adapter(LoginResponse::class.java)
                            val errorResponse = errorBodyString?.let { adapter.fromJson(it) }
                            errorResponse?.message
                        } catch (e: Exception) {
                            null
                        } ?: "Authentication refused by server (error code: ${response.code()})"
                        
                        android.util.Log.e("ChargeMateViewModel", "Backend server returned error: ${response.code()} - $errorBodyString")
                        _authError.value = errorMessage
                        _isAuthenticating.value = false
                        onResult(false)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ChargeMateViewModel", "Network exception during login", e)
                    val isLocalLoopback = activeUrl.contains("10.0.2.2") || activeUrl.contains("localhost") || activeUrl.contains("127.0.0.1")
                    
                    val resolvedErrorMsg = when {
                        !isEmulator() && isLocalLoopback -> {
                            "You are running on a physical device, but your backend server URL is set to '10.0.2.2' (or localhost). Physical devices cannot connect to loopback interfaces. Please turn on 'Live Backend Mode' and configure your machine's Wi-Fi IP address (e.g., http://192.168.X.X:3000), or use local offline mock mode."
                        }
                        e is java.net.ConnectException -> {
                            "Connection refused to $activeUrl. Please check if your backend mock-server is running on port 3000."
                        }
                        e is java.net.SocketTimeoutException -> {
                            "Connection timed out. Please check if your computer's firewall is blocking port 3000, or if your device and PC are on different Wi-Fi networks."
                        }
                        e is javax.net.ssl.SSLHandshakeException || e is java.security.cert.CertificateException -> {
                            "SSL Handshake failed when trying to securely connect to $activeUrl. Please make sure your server's certificate is valid."
                        }
                        else -> {
                            "Network Error: ${e.localizedMessage ?: "Unknown network exception"}. Please verify that 'node mock-server.js' is running and reachable at $activeUrl."
                        }
                    }
                    _authError.value = resolvedErrorMsg
                    _isAuthenticating.value = false
                    onResult(false)
                }
            } else {
                // OFFLINE LOCAL MOCK LOGIN FLOW
                android.util.Log.d("ChargeMateViewModel", "Using offline mock login for $email")
                try {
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
                        _driverWalletBalance.value = 0.00
                    } else {
                        _hostId.value = userId
                    }
                    
                    // Seed server data dynamically upon authorized login success
                    activeRepository.seedServerData(isHost = (role == ChargeMateRole.HOST), hostId = if (role == ChargeMateRole.HOST) _hostId.value else null)
                    
                    if (role == ChargeMateRole.DRIVER) {
                        loadEVData()
                    }
                    
                    _isAuthenticating.value = false
                    onResult(true)
                } catch (e: Exception) {
                    android.util.Log.e("ChargeMateViewModel", "Exception during offline mock login", e)
                    _authError.value = "An unexpected error occurred during local offline login: ${e.localizedMessage}"
                    _isAuthenticating.value = false
                    onResult(false)
                }
            }
        }
    }

    fun updateCurrentUser(name: String, email: String) {
        val current = _currentUser.value ?: return
        _currentUser.value = current.copy(name = name, email = email)
    }

    
    private fun registerPushToken() {
        if (activeRepository !is com.example.data.repository.ApiChargingRepository) return
        val authToken = (activeRepository as com.example.data.repository.ApiChargingRepository).authToken
        if (authToken.isEmpty()) return

        com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                viewModelScope.launch {
                    try {
                        com.example.data.network.NetworkClient.apiService.registerDeviceToken("Bearer $authToken", com.example.data.model.chargemate.DeviceTokenRequest(token))
                        android.util.Log.d("FCM", "Push token registered after login")
                    } catch (e: Exception) {
                        android.util.Log.e("ChargeMateViewModel", "Failed to register push token", e)
                    }
                }
            }
        }
    }

    private fun unregisterPushToken() {
        if (activeRepository !is com.example.data.repository.ApiChargingRepository) return
        val authToken = (activeRepository as com.example.data.repository.ApiChargingRepository).authToken
        if (authToken.isEmpty()) return

        com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                viewModelScope.launch {
                    try {
                        com.example.data.network.NetworkClient.apiService.unregisterDeviceToken("Bearer $authToken", com.example.data.model.chargemate.DeviceTokenRequest(token))
                        android.util.Log.d("FCM", "Push token unregistered on logout")
                    } catch (e: Exception) {
                        android.util.Log.e("ChargeMateViewModel", "Failed to unregister push token", e)
                    }
                }
            }
        }
    }

    fun logout() {
        unregisterPushToken()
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

    fun selectKwh(kwh: Double) {
        _selectedKwh.value = kwh
    }



    fun createBooking(
        stationId: String,
        driverId: String,
        kwh: Double,
        price: Double,
        chargingMode: String? = null,
        targetMinutes: Int? = null,
        targetAmount: Double? = null,
        onResult: (ChargingBooking) -> Unit
    ) {
        _bookingError.value = null
        viewModelScope.launch {
            try {
                val booking = activeRepository.createChargingBooking(
                    driverId = driverId,
                    stationId = stationId,
                    selectedKwh = kwh,
                    pricePerKwh = price,
                    chargingMode = chargingMode,
                    targetMinutes = targetMinutes,
                    targetAmount = targetAmount
                )
                _activeBooking.value = booking
                _driverWalletBalance.value = (_driverWalletBalance.value - (kwh * price)).coerceAtLeast(0.0)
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
        pricePerKwh: Double,
        chargerType: String = "Type 2",
        powerKw: Double = 11.0,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        imageUrl: String? = null,
        description: String? = null,
        photos: List<String> = emptyList(),
        amenities: List<String> = emptyList(),
        is24x7: Boolean = true,
        openTime: String? = null,
        closeTime: String? = null,
        status: String = "PUBLISHED",
        onResult: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val station = activeRepository.registerNewChargingStation(
                hostId = _hostId.value,
                stationName = name,
                address = address,
                pricePerKwh = pricePerKwh,
                isAvailable = true,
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
            onResult?.invoke(station.id)
        }
    }

    fun updatePricePerKwh(stationId: String, newPrice: Double) {
        viewModelScope.launch {
            activeRepository.updatePricePerKwh(stationId, newPrice)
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
        pricePerKwh: Double,
        chargerType: String,
        powerKw: Double,
        imageUrl: String?,
        latitude: Double,
        longitude: Double,
        description: String? = null,
        photos: List<String>? = null,
        amenities: List<String>? = null,
        is24x7: Boolean? = null,
        openTime: String? = null,
        closeTime: String? = null,
        status: String? = null,
        onResult: ((com.example.data.repository.UpdateStationResult) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = activeRepository.updateStationDetails(
                stationId = stationId,
                name = name,
                address = address,
                pricePerKwh = pricePerKwh,
                chargerType = chargerType,
                powerKw = powerKw,
                imageUrl = imageUrl,
                latitude = latitude,
                longitude = longitude,
                description = description,
                photos = photos,
                amenities = amenities,
                is24x7 = is24x7,
                openTime = openTime,
                closeTime = closeTime,
                status = status
            )
            if (result.success && _selectedStation.value?.id == stationId) {
                // Refresh detail screen if same station is selected. Note: use the
                // host-stations list refresh (seedServerData/getHostStations), not
                // getStationById -- the generic GET /stations/{id} endpoint only
                // returns PUBLISHED stations and does not include pendingRevision.
                _selectedStation.value = activeRepository.stations.value.find { it.id == stationId }
            }
            onResult?.invoke(result)
        }
    }

    fun publishStation(stationId: String, onResult: (Result<ChargingStation>) -> Unit) {
        viewModelScope.launch {
            val result = activeRepository.publishStation(stationId)
            onResult(result)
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
            _networkError.value = null
            
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
            val date = sdf.format(java.util.Date())
            val tx = "Added ₹$amount on $date"
            val newTxs = _walletTransactions.value.toMutableList()
            newTxs.add(0, tx)
            _walletTransactions.value = newTxs
            walletPrefs.edit().putStringSet("transactions", newTxs.toSet()).apply()
            
            if (_useLiveServer.value) {
                try {
                    val newBalance = activeRepository.topUpWallet(_driverId.value, amount)
                    if (newBalance != null) {
                        _driverWalletBalance.value = newBalance
                        loadWalletTransactions()
                        android.util.Log.d("ChargeMateViewModel", "Live Wallet top-up successful: new balance = $newBalance")
                    } else {
                        android.util.Log.e("ChargeMateViewModel", "Live Wallet top-up failed or offline")
                        _networkError.value = "Wallet top-up failed. Using local balance fallback."
                        _driverWalletBalance.value += amount
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ChargeMateViewModel", "Live Wallet top-up network exception", e)
                    _networkError.value = "Wallet top-up network issue. Balance updated locally."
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

    fun toggleIntent(stationId: String) {
        val dId = _driverId.value
        if (dId.isEmpty()) return
        viewModelScope.launch {
            activeRepository.toggleIntent(stationId, dId)
        }
    }

    // Active Trip / Navigation state for the driver
    private val _activeTripStationId = MutableStateFlow<String?>(null)
    val activeTripStationId: StateFlow<String?> = _activeTripStationId.asStateFlow()

    private val _tripDistanceLeftKm = MutableStateFlow(2.5)
    val tripDistanceLeftKm: StateFlow<Double> = _tripDistanceLeftKm.asStateFlow()

    private val _hasArrivedAtStation = MutableStateFlow(false)
    val hasArrivedAtStation: StateFlow<Boolean> = _hasArrivedAtStation.asStateFlow()

    fun startTrip(stationId: String) {
        _activeTripStationId.value = stationId
        _tripDistanceLeftKm.value = 2.5
        _hasArrivedAtStation.value = false
    }

    fun endTrip() {
        _activeTripStationId.value = null
        _tripDistanceLeftKm.value = 2.5
        _hasArrivedAtStation.value = false
    }

    fun setTripDistanceLeft(distance: Double) {
        _tripDistanceLeftKm.value = distance
        if (distance <= 0.0) {
            _hasArrivedAtStation.value = true
        }
    }


    private val _activeQueueState = MutableStateFlow<List<com.example.data.model.chargemate.QueueEntry>>(emptyList())
    val activeQueueState: StateFlow<List<com.example.data.model.chargemate.QueueEntry>> = _activeQueueState.asStateFlow()

    fun joinQueue(stationId: String, estimatedArrival: Long) {
        viewModelScope.launch {
            activeRepository.joinQueue(stationId, _driverId.value, estimatedArrival)
            refreshQueueState(stationId)
        }
    }

    fun leaveQueue(stationId: String) {
        viewModelScope.launch {
            activeRepository.leaveQueue(stationId, _driverId.value)
            refreshQueueState(stationId)
        }
    }

    fun updateQueueEta(stationId: String, estimatedArrival: Long) {
        viewModelScope.launch {
            activeRepository.updateQueueEta(stationId, _driverId.value, estimatedArrival)
            refreshQueueState(stationId)
        }
    }

    fun refreshQueueState(stationId: String) {
        viewModelScope.launch {
            val q = activeRepository.getQueueState(stationId)
            
            // Check for position change "push notification" logic
            val oldPos = _activeQueueState.value.indexOfFirst { it.driverId == _driverId.value }
            val newPos = q.indexOfFirst { it.driverId == _driverId.value }
            
            if (oldPos != -1 && newPos != -1 && oldPos != newPos) {
                // Simulate push notification by logging (in a real app this would trigger FCM/Local Notification)
                android.util.Log.d("ChargeMateViewModel", "QUEUE POSITION CHANGED! You are now #${newPos + 1}")
            }
            
            _activeQueueState.value = q
        }
    }


    fun loadWalletTransactions() {
        if (!_useLiveServer.value) return
        val authToken = (activeRepository as? com.example.data.repository.ApiChargingRepository)?.authToken ?: return
        if (authToken.isEmpty()) return

        viewModelScope.launch {
            try {
                val response = com.example.data.network.NetworkClient.apiService.getWalletTransactions("Bearer $authToken")
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
                    val formatted = body.map { tx ->
                        val parsedDate = try {
                            java.time.OffsetDateTime.parse(tx.createdAt)
                        } catch (e: Exception) {
                            null
                        }
                        val dateStr = parsedDate?.let { sdf.format(java.util.Date.from(it.toInstant())) } ?: tx.createdAt
                        val verb = when (tx.type) {
                            "TOPUP" -> "Added"
                            "BOOKING_CHARGE" -> "Charged"
                            "REFUND" -> "Refunded"
                            else -> tx.type
                        }
                        "$verb ₹${String.format("%.2f", kotlin.math.abs(tx.amount))} on $dateStr"
                    }
                    _walletTransactions.value = formatted
                } else {
                    android.util.Log.e("ChargeMateViewModel", "Failed to load wallet transactions: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("ChargeMateViewModel", "Network exception loading wallet transactions", e)
            }
        }
    }
}