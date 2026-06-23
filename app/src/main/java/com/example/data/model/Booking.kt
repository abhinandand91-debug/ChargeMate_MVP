package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val stationId: Int,
    val stationName: String,
    val stationAddress: String,
    val startTimeEpochMillis: Long,
    val durationMinutes: Int,
    val powerKw: Double,
    val energyKwh: Double,
    val pricePerKwh: Double,
    val totalCost: Double,
    val status: String, // PENDING, ACTIVE, COMPLETED, CANCELLED
    val carPlate: String = "EV-999-GREEN",
    val driverNotes: String = ""
)
