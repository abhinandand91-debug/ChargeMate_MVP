package com.example.data.model.chargemate

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RazorpayOrderRequest(
    val amount: Double
)

@JsonClass(generateAdapter = true)
data class RazorpayOrderResponse(
    val orderId: String,
    val amount: Double,
    val currency: String,
    val keyId: String
)

@JsonClass(generateAdapter = true)
data class RazorpayVerifyRequest(
    val razorpay_order_id: String,
    val razorpay_payment_id: String,
    val razorpay_signature: String
)

@JsonClass(generateAdapter = true)
data class RazorpayVerifyResponse(
    val status: String? = null,
    val userId: String? = null,
    val walletBalance: Double? = null,
    val message: String? = null
)
