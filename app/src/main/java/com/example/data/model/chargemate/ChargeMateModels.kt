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
 * MatchDetails model for smart ranking
 */
@JsonClass(generateAdapter = true)
data class MatchDetails(
    val distanceScore: Double,
    val ratingScore: Double,
    val priceScore: Double,
    val reliabilityScore: Double
)

data class PendingRevision(
    val id: String,
    val stationName: String? = null,
    val pricePerKwh: Double? = null,
    val submittedAt: String? = null
)

/**
 * ChargingStation data model representing an EV charging location.
 */
@JsonClass(generateAdapter = true)
data class ChargingStation(
    val id: String,
    val hostId: String,
    val stationName: String,
    val address: String,
    val pricePerKwh: Double,
    val isAvailable: Boolean = true,
    val chargerType: String = "Type 2",
    val powerKw: Double = 11.0,
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val imageUrl: String? = null,
    val description: String? = null,
    val photos: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val is24x7: Boolean = true,
    val openTime: String? = null,
    val closeTime: String? = null,
    val status: String = "PUBLISHED",
    val rejectionReason: String? = null,
    val pendingRevision: PendingRevision? = null,
    val distance: Double? = null,
    val matchScore: Double? = null,
    val matchDetails: MatchDetails? = null,
    val reasonBadge: String? = null,
    val predictedAvailability: String? = null
)

/**
 * ChargingBooking data model representing a scheduler request/reservation.
 */
data class ChargingBooking(
    val id: String,
    val driverId: String,
    val stationId: String,
    val selectedKwh: Double,
    val pricePerKwh: Double,
    val totalAmount: Double = selectedKwh * pricePerKwh,
    val bookingStatus: String = BookingStatus.ACTIVE.name, // Can be: ACTIVE, COMPLETED, CANCELLED
    val createdAt: String? = null
)

/**
 * Type-safe Enum for booking statuses to eliminate raw string errors.
 */
enum class BookingStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED;

    companion object {
        fun fromString(status: String): BookingStatus {
            return try {
                valueOf(status.uppercase())
            } catch (e: Exception) {
                CANCELLED
            }
        }
    }
}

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

@JsonClass(generateAdapter = true)
data class QueueRequest(
    val estimatedArrival: Long
)

@JsonClass(generateAdapter = true)
data class QueueResponse(
    val success: Boolean,
    val position: Int? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class QueueEntry(
    val driverId: String,
    val requestedAt: Long,
    val estimatedArrival: Long,
    val bumpCount: Int,
    val locked: Boolean
)
