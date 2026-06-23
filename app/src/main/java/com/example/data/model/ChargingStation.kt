package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "charging_stations")
data class ChargingStation(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val address: String,
    val pricePerKwh: Double,
    val maxPowerKw: Double,
    val connectorType: String, // CCS2, CHAdeMO, NACS, Type 2, etc.
    val description: String,
    val hostName: String,
    val hostContact: String,
    val latitude: Double,
    val longitude: Double,
    val isAvailable: Boolean = true,
    val averageRating: Float = 4.5f,
    val isResidential: Boolean = true
)
