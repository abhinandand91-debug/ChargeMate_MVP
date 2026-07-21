package com.example.ui.screens.chargemate

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.navigation.NavController
import com.example.util.LocationProvider
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LocationPickerScreen(
    navController: NavController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isGmsAvailable = remember(context) {
        try {
            val availability = com.google.android.gms.common.GoogleApiAvailability.getInstance()
            val resultCode = availability.isGooglePlayServicesAvailable(context)
            resultCode == com.google.android.gms.common.ConnectionResult.SUCCESS
        } catch (e: Throwable) {
            false
        }
    }

    // Check if initial coordinates are passed
    val initialLat = navController.currentBackStackEntry?.savedStateHandle?.get<Double>("initial_latitude")
    val initialLng = navController.currentBackStackEntry?.savedStateHandle?.get<Double>("initial_longitude")

    // Default Indian center if no coordinates passed
    val defaultLocation = if (initialLat != null && initialLng != null) {
        LatLng(initialLat, initialLng)
    } else {
        LatLng(18.5204, 73.8567)
    }
    var markerLocation by remember { mutableStateOf(defaultLocation) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 14f)
    }

    // Permission State
    val locationPermissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    val isLocationGranted = remember(locationPermissionState.permissions) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    // Request permissions once on entry if not already granted and no coordinates passed
    LaunchedEffect(Unit) {
        if (initialLat == null || initialLng == null) {
            if (!isLocationGranted) {
                kotlinx.coroutines.delay(500)
                locationPermissionState.launchMultiplePermissionRequest()
            }
        }
    }

    // Move marker to current location on launch if permission is granted and no initial coordinates are passed
    LaunchedEffect(isLocationGranted) {
        if (initialLat == null || initialLng == null) {
            if (isLocationGranted) {
                try {
                    val loc = LocationProvider.getCurrentLocation(context)
                    if (loc != null) {
                        val currentLatLng = LatLng(loc.latitude, loc.longitude)
                        markerLocation = currentLatLng
                        if (isGmsAvailable) {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f)
                            )
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("LocationPickerScreen", "Failed to retrieve location on launch", e)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("location_picker_screen")
    ) {
        if (isGmsAvailable) {
            // Google Map Composable
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = false,
                    mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, com.example.R.raw.map_style)
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false, // We'll build our custom high-fidelity button
                    zoomControlsEnabled = false
                ),
                onMapClick = { clickedLatLng ->
                    markerLocation = clickedLatLng
                }
            ) {
                Marker(
                    state = com.google.maps.android.compose.MarkerState(position = markerLocation),
                    title = "Charger Location",
                    snippet = "This is where your charger will be shown to drivers",
                    draggable = true
                )
            }
        } else {
            // Render interactive Location Picker mock canvas
            MockLocationPickerCanvas(
                modifier = Modifier.fillMaxSize(),
                markerLocation = markerLocation,
                onMarkerLocationChanged = { markerLocation = it }
            )
        }

        // Overlay: Instruction top banner & Back button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                        .testTag("picker_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    tonalElevation = 4.dp,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PinDrop,
                            contentDescription = "Picker",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Set Charger Location",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Instructions banner
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tap anywhere on the map to drop your charger pin exactly, or use your current GPS location.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Overlay: Floating Action Buttons and Confirmation Card at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Floating GPS button
            SmallFloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        if (isLocationGranted) {
                            try {
                                val loc = LocationProvider.getCurrentLocation(context)
                                if (loc != null) {
                                    val currentLatLng = LatLng(loc.latitude, loc.longitude)
                                    markerLocation = currentLatLng
                                    if (isGmsAvailable) {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(currentLatLng, 16f)
                                        )
                                    }
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("LocationPickerScreen", "Failed to retrieve location from GPS button", e)
                            }
                        } else {
                            locationPermissionState.launchMultiplePermissionRequest()
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("picker_gps_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Use My Current Location"
                )
            }

            // Confirmation details card
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PinDrop,
                                contentDescription = "Coordinates",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Column {
                            Text(
                                text = "Selected Location Coordinates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Lat: %.5f, Lng: %.5f".format(markerLocation.latitude, markerLocation.longitude),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val savedStateHandle = navController.previousBackStackEntry?.savedStateHandle
                            savedStateHandle?.set("selected_latitude", markerLocation.latitude)
                            savedStateHandle?.set("selected_longitude", markerLocation.longitude)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("picker_confirm_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(
                            text = "Confirm This Location",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MockLocationPickerCanvas(
    modifier: Modifier = Modifier,
    markerLocation: LatLng,
    onMarkerLocationChanged: (LatLng) -> Unit
) {
    var zoomLevel by remember { mutableStateOf(1.2f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    val centerLat = 18.5204
    val centerLng = 73.8567

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFF0F1115))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    zoomLevel = (zoomLevel * zoom).coerceIn(0.6f, 2.5f)
                    offsetX += pan.x
                    offsetY += pan.y
                }
            }
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val centerX = width / 2f
        val centerY = height / 2f

        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSpacing = 60f * zoomLevel
            val startX = offsetX % gridSpacing
            val startY = offsetY % gridSpacing

            var x = startX
            while (x < size.width) {
                drawLine(
                    color = Color(0xFF1E222A).copy(alpha = 0.6f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += gridSpacing
            }
            var y = startY
            while (y < size.height) {
                drawLine(
                    color = Color(0xFF1E222A).copy(alpha = 0.6f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += gridSpacing
            }

            drawCircle(
                color = Color(0xFF2196F3).copy(alpha = 0.04f),
                center = Offset(centerX + offsetX, centerY + offsetY),
                radius = 400f * zoomLevel,
                style = Stroke(width = 2f)
            )
        }

        val scale = 14000f * zoomLevel

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val tapX = offset.x
                        val tapY = offset.y

                        val clickedLng = centerLng + (tapX - centerX - offsetX) / scale
                        val clickedLat = centerLat - (tapY - centerY - offsetY) / scale
                        onMarkerLocationChanged(LatLng(clickedLat, clickedLng))
                    }
                }
        )

        val mX = centerX + (markerLocation.longitude - centerLng).toFloat() * scale + offsetX
        val mY = centerY - (markerLocation.latitude - centerLat).toFloat() * scale + offsetY

        Box(
            modifier = Modifier
                .offset(
                    x = (mX / LocalContext.current.resources.displayMetrics.density).dp - 24.dp,
                    y = (mY / LocalContext.current.resources.displayMetrics.density).dp - 44.dp
                )
                .size(48.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Icon(
                imageVector = Icons.Default.PinDrop,
                contentDescription = "Selected Pin Location",
                tint = Color(0xFFE91E63),
                modifier = Modifier.size(40.dp)
            )
        }

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 100.dp, start = 16.dp, end = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Safe Map Mode",
                    tint = Color(0xFF81D4FA),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Running in Safe Offline Location Picker",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
