package com.example.data.model.chargemate

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DeviceTokenRequest(
    val token: String,
    val platform: String = "ANDROID"
)
