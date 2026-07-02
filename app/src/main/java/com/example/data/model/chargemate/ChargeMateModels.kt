package com.example.data.model.chargemate

import com.squareup.moshi.JsonClass

/**
 * User data model for the ChargeMate EV charging MVP application.
 */
data class User(
    val id: String,
    val name: String,
    val email: String,
    val phone: String = ""
)

/**
 * Host data model representing the charger provider.
 */
data class Host(
    val id: String,
    val name: String,
    val rating: Double = 4.8,
    val contactNo: String = ""
)

/**
 * Driver data model representing the EV vehicle driver/user.
 */
data class Driver(
    val id: String,
    val name: String,
    val vehiclePlate: String = "",
    val walletBalance: Double = 50.00
)

/**
 * ChargingStation data model representing an EV charging location.
 */
data class ChargingStation(
    val id: String,
    val hostId: String,
    val stationName: String,
    val address: String,
    val pricePerHour: Double,
    val isAvailable: Boolean = true,
    val chargerType: String = "Type 2",
    val powerKw: Double = 11.0,
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val imageUrl: String? = null
)

/**
 * ChargingBooking data model representing a scheduler request/reservation.
 */
data class ChargingBooking(
    val id: String,
    val driverId: String,
    val stationId: String,
    val selectedHours: Double,
    val pricePerHour: Double,
    val totalAmount: Double = selectedHours * pricePerHour,
    val bookingStatus: String = "PENDING", // Can be: PENDING, APPROVED, COMPLETED, CANCELLED
    val createdAt: String? = null
)

/**
 * EV Model specifications seeded from backend or JSON.
 */
@JsonClass(generateAdapter = true)
data class EVModel(
    val id: String,
    val brand: String,
    val model: String,
    val variant: String,
    val connectors: List<String>,
    val maxACPowerKw: Double,
    val maxDCPowerKw: Double
)

/**
 * Driver's custom EV Profile containing specifications.
 */
@JsonClass(generateAdapter = true)
data class EVProfile(
    val id: String,
    val userId: String,
    val brand: String,
    val model: String,
    val variant: String,
    val connectors: List<String>,
    val maxACPowerKw: Double,
    val maxDCPowerKw: Double
)
