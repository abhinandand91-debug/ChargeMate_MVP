package com.example.data.ocpp

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Simulates integration with an OCPP 2.0.1 compliant Central System (CSMS).
 * In a real-world scenario, the mobile app sends REST/GraphQL commands to the backend,
 * which then communicates with the Charging Station via WebSockets using OCPP 2.0.1.
 */
class Ocpp201Manager {
    
    private val _connectionStatus = MutableStateFlow(OcppConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<OcppConnectionStatus> = _connectionStatus.asStateFlow()

    private val _lastOcppMessage = MutableStateFlow<String?>(null)
    val lastOcppMessage: StateFlow<String?> = _lastOcppMessage.asStateFlow()

    suspend fun connectToCsms() {
        _connectionStatus.value = OcppConnectionStatus.CONNECTING
        delay(1000)
        _connectionStatus.value = OcppConnectionStatus.CONNECTED
        _lastOcppMessage.value = "BootNotification: Accepted"
    }

    suspend fun disconnect() {
        _connectionStatus.value = OcppConnectionStatus.DISCONNECTED
        _lastOcppMessage.value = "Disconnected from CSMS"
    }

    suspend fun requestStartTransaction(stationId: String, idToken: String): OcppResponse {
        _lastOcppMessage.value = "Sending RequestStartTransaction for $stationId..."
        delay(1500) // Simulate network delay
        val transactionId = UUID.randomUUID().toString()
        _lastOcppMessage.value = "TransactionStarted: $transactionId"
        return OcppResponse.Success(transactionId = transactionId)
    }

    suspend fun requestStopTransaction(transactionId: String): OcppResponse {
        _lastOcppMessage.value = "Sending RequestStopTransaction for $transactionId..."
        delay(1500)
        _lastOcppMessage.value = "TransactionStopped: $transactionId"
        return OcppResponse.Success()
    }

    suspend fun unlockConnector(stationId: String, connectorId: Int): OcppResponse {
        _lastOcppMessage.value = "Sending UnlockConnector for connector $connectorId..."
        delay(1000)
        _lastOcppMessage.value = "UnlockConnector: Unlocked"
        return OcppResponse.Success()
    }

    suspend fun setChargingProfile(stationId: String, maxPowerKw: Double): OcppResponse {
        _lastOcppMessage.value = "Sending SetChargingProfile (Smart Charging: ${maxPowerKw}kW)..."
        delay(1200)
        _lastOcppMessage.value = "SetChargingProfile: Accepted"
        return OcppResponse.Success()
    }
}

enum class OcppConnectionStatus {
    DISCONNECTED, CONNECTING, CONNECTED
}

sealed class OcppResponse {
    data class Success(val transactionId: String? = null) : OcppResponse()
    data class Error(val reason: String) : OcppResponse()
}
