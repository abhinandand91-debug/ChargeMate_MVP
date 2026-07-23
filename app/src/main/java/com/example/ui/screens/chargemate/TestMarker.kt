package com.example.ui.screens.chargemate
import androidx.compose.runtime.Composable
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier

@Composable
fun TestM() {
    MarkerComposable(
        keys = arrayOf<Any>(),
        state = MarkerState(),
        title = "Title",
        snippet = "Snippet",
        content = { Box(modifier = Modifier) }
    )
}
