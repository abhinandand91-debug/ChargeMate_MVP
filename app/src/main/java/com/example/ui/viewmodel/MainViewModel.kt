package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.Booking
import com.example.data.model.ChargingStation
import com.example.data.repository.ChargerRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppMode {
    DRIVER, HOST
}

class MainViewModel(
    application: Application,
    private val repository: ChargerRepository
) : AndroidViewModel(application) {

    // Persistent State Flows
    private val _appMode = MutableStateFlow(AppMode.DRIVER)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedConnectorFilter = MutableStateFlow("ALL")
    val selectedConnectorFilter: StateFlow<String> = _selectedConnectorFilter.asStateFlow()

    private val _onlyFastCharger = MutableStateFlow(false)
    val onlyFastCharger: StateFlow<Boolean> = _onlyFastCharger.asStateFlow()

    private val _selectedStation = MutableStateFlow<ChargingStation?>(null)
    val selectedStation: StateFlow<ChargingStation?> = _selectedStation.asStateFlow()

    // Simulated local wallet balances
    private val _driverWalletBalance = MutableStateFlow(125.50)
    val driverWalletBalance: StateFlow<Double> = _driverWalletBalance.asStateFlow()

    private val _hostEarnings = MutableStateFlow(42.80)
    val hostEarnings: StateFlow<Double> = _hostEarnings.asStateFlow()

    // Host user name for demo
    val hostUserName = "Abhinandan (Host)"

    init {
        viewModelScope.launch {
            // Ensure DB has preset chargers
            repository.seedInitialDataIfEmpty()
        }
    }

    // Dynamic Station Flow: Combines DB observations with live filter criteria
    val filteredStations: StateFlow<List<ChargingStation>> = combine(
        repository.allStations,
        _searchQuery,
        _selectedConnectorFilter,
        _onlyFastCharger
    ) { stations, query, connector, fastOnly ->
        stations.filter { station ->
            val matchesQuery = station.name.contains(query, ignoreCase = true) ||
                    station.address.contains(query, ignoreCase = true) ||
                    station.connectorType.contains(query, ignoreCase = true)
            
            val matchesConnector = connector == "ALL" || station.connectorType.contains(connector, ignoreCase = true)
            val matchesFast = !fastOnly || station.maxPowerKw >= 22.0

            matchesQuery && matchesConnector && matchesFast
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Host's specific registered stations
    val hostStations: StateFlow<List<ChargingStation>> = repository.getStationsByHost(hostUserName)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // User bookings
    val allBookings: StateFlow<List<Booking>> = repository.allBookings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Actions
    fun setAppMode(mode: AppMode) {
        _appMode.value = mode
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedConnector(connector: String) {
        _selectedConnectorFilter.value = connector
    }

    fun setOnlyFastCharger(enabled: Boolean) {
        _onlyFastCharger.value = enabled
    }

    fun selectStation(station: ChargingStation?) {
        _selectedStation.value = station
    }

    // Book a charger
    fun createBooking(
        station: ChargingStation,
        dateTimeEpoch: Long,
        durationMinutes: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val powerMultiplier = if (station.maxPowerKw > 22) (station.maxPowerKw / 100.0) else 0.1
            val estimatedKwh = (station.maxPowerKw * (durationMinutes / 60.0)).coerceAtMost(80.0)
            val cost = estimatedKwh * station.pricePerKwh

            // Debit simulated wallet
            _driverWalletBalance.value = (_driverWalletBalance.value - cost).coerceAtLeast(0.0)

            val newBooking = Booking(
                stationId = station.id,
                stationName = station.name,
                stationAddress = station.address,
                startTimeEpochMillis = dateTimeEpoch,
                durationMinutes = durationMinutes,
                powerKw = station.maxPowerKw,
                energyKwh = estimatedKwh,
                pricePerKwh = station.pricePerKwh,
                totalCost = cost,
                status = "PENDING",
                driverNotes = notes
            )
            repository.insertBooking(newBooking)
        }
    }

    // Cancel dynamic booking
    fun cancelBooking(booking: Booking) {
        viewModelScope.launch {
            val updated = booking.copy(status = "CANCELLED")
            repository.updateBooking(updated)
            // Refund wallet
            _driverWalletBalance.value += booking.totalCost
        }
    }

    // Host actions: Approve a booking & receive simulated rewards!
    fun approveBooking(booking: Booking) {
        viewModelScope.launch {
            val updated = booking.copy(status = "COMPLETED")
            repository.updateBooking(updated)
            // Credit Host earnings
            _hostEarnings.value += booking.totalCost
        }
    }

    // Host actions: Register an EV spot
    fun registerNewChargingStation(
        name: String,
        address: String,
        powerKw: Double,
        priceKwh: Double,
        connector: String,
        details: String
    ) {
        viewModelScope.launch {
            val newStation = ChargingStation(
                name = name,
                address = address,
                pricePerKwh = priceKwh,
                maxPowerKw = powerKw,
                connectorType = connector,
                description = details,
                hostName = hostUserName,
                hostContact = "+1 (555) HOST-MATE",
                latitude = 37.7749 + (Math.random() - 0.5) * 0.1, // Near seed location
                longitude = -122.4194 + (Math.random() - 0.5) * 0.1,
                isAvailable = true,
                averageRating = 5.0f,
                isResidential = true
            )
            repository.insertStation(newStation)
        }
    }

    fun deleteStation(station: ChargingStation) {
        viewModelScope.launch {
            repository.deleteStation(station)
        }
    }

    // Factory Class pattern
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                val database = AppDatabase.getDatabase(application)
                val repository = ChargerRepository(database.chargerDao(), database.bookingDao())
                return MainViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
