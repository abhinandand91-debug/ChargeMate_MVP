package com.example.data.model.chargemate

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WsMeterUpdate(
    val bookingId: String,
    val bookingStatus: String,
    val kwhDelivered: Double,
    val runningCost: Double? = null,
    val finalAmount: Double? = null
)
