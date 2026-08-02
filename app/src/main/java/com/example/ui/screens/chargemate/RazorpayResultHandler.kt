package com.example.ui.screens.chargemate

import com.razorpay.PaymentData
import kotlinx.coroutines.flow.MutableSharedFlow

sealed class RazorpayResult {
    data class Success(val paymentData: PaymentData) : RazorpayResult()
    data class Error(val code: Int, val response: String?, val paymentData: PaymentData?) : RazorpayResult()
}

object RazorpayResultHandler {
    val resultFlow = MutableSharedFlow<RazorpayResult>(extraBufferCapacity = 1)
}
