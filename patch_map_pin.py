import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # The block for station map pins
    target_block = """                    val stationIcon = remember(isAvailable, isMapsInitialized) {
                        if (isMapsInitialized) {
                            try {
                                val resId = com.example.R.drawable.map_pin
                                bitmapDescriptorFromImage(context, resId, 48, 48)
                                    ?: BitmapDescriptorFactory.defaultMarker(
                                        if (isAvailable) BitmapDescriptorFactory.HUE_AZURE 
                                        else BitmapDescriptorFactory.HUE_RED
                                    )
                            } catch (e: Throwable) {
                                null
                            }
                        } else {
                            null
                        }
                    }

                    Marker(
                        state = MarkerState(position = stationLatLng),
                        title = station.stationName,
                        snippet = if (isAvailable) {
                            "Available - ₹${station.pricePerKwh}/kWh"
                        } else {
                            getRemainingOccupiedTimeText(occupiedBooking)
                        },
                        icon = stationIcon,
                        onClick = {
                            selectedStation = station
                            coroutineScope.launch {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLng(stationLatLng))
                            }
                            true
                        }
                    )"""

    replacement_block = """                    com.google.maps.android.compose.MarkerComposable(
                        keys = arrayOf(station.id, isAvailable),
                        state = MarkerState(position = stationLatLng),
                        title = station.stationName,
                        snippet = if (isAvailable) {
                            "Available - ₹${station.pricePerKwh}/kWh"
                        } else {
                            getRemainingOccupiedTimeText(occupiedBooking)
                        },
                        onClick = {
                            selectedStation = station
                            coroutineScope.launch {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLng(stationLatLng))
                            }
                            true
                        }
                    ) {
                        val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition()
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.9f,
                            targetValue = 1.15f,
                            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                animation = androidx.compose.animation.core.tween(
                                    durationMillis = 1000, 
                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                ),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                            )
                        )
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.map_pin),
                                contentDescription = "Station Pin",
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            )
                        }
                    }"""

    if target_block in content:
        content = content.replace(target_block, replacement_block)
        with open(filename, 'w') as f:
            f.write(content)
        print("Patched map pin animation")
    else:
        print("Could not find target block")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
