package com.example.ui.screens.chargemate

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.chargemate.ChargingStation
import com.example.data.network.MapsApiKeyProvider
import com.example.data.repository.DirectionsRepository
import com.example.data.repository.RouteDetails
import com.example.ui.viewmodel.ChargeMateViewModel
import com.example.util.LocationProvider
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import com.example.data.model.chargemate.ChargingBooking

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun StationMapScreen(
    viewModel: ChargeMateViewModel,
    onSelectStation: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()

    // Location Permission state
    val locationPermissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    // User/Driver Location
    var driverLocation by remember { mutableStateOf<LatLng?>(null) }
    
    // Default location (center of Pune, India)
    val defaultLocation = LatLng(18.5204, 73.8567)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 13f)
    }

    // Load driver's actual location if permissions granted
    LaunchedEffect(locationPermissionState.allPermissionsGranted) {
        if (locationPermissionState.allPermissionsGranted) {
            val loc = LocationProvider.getCurrentLocation(context)
            if (loc != null) {
                val driverLatLng = LatLng(loc.latitude, loc.longitude)
                driverLocation = driverLatLng
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(driverLatLng, 13f)
                )
            }
        } else {
            // Request permissions on entry
            locationPermissionState.launchMultiplePermissionRequest()
        }
    }

    // Selected Station State
    var selectedStation by remember { mutableStateOf<ChargingStation?>(null) }
    var routeDetails by remember { mutableStateOf<RouteDetails?>(null) }
    var isLoadingRoute by remember { mutableStateOf(false) }

    val mapsApiKey = remember { MapsApiKeyProvider.getApiKey(context) }

    // Re-fetch directions when selected station or driver location changes
    LaunchedEffect(selectedStation, driverLocation) {
        val station = selectedStation
        val driver = driverLocation
        if (station != null && driver != null && mapsApiKey.isNotEmpty()) {
            isLoadingRoute = true
            val stationLatLng = LatLng(station.latitude, station.longitude)
            val details = DirectionsRepository.getRouteDetails(
                origin = driver,
                destination = stationLatLng,
                apiKey = mapsApiKey
            )
            routeDetails = details
            isLoadingRoute = false
        } else {
            routeDetails = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("station_map_screen")
    ) {
        // Google Map composable
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = locationPermissionState.allPermissionsGranted
            ),
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = locationPermissionState.allPermissionsGranted,
                zoomControlsEnabled = false
            ),
            onMapClick = {
                selectedStation = null
            }
        ) {
            // Driver/User actual vehicle location marker
            driverLocation?.let { dLoc ->
                val carIcon = remember {
                    try {
                        bitmapDescriptorFromVector(context, com.example.R.drawable.ic_car)
                    } catch (e: Exception) {
                        null
                    }
                }
                Marker(
                    state = MarkerState(position = dLoc),
                    title = "My Vehicle",
                    snippet = "Active EV Driver Location",
                    icon = carIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )
            }

            // Add markers for all stations
            stations.forEach { station ->
                val stationLatLng = LatLng(station.latitude, station.longitude)
                val occupiedBooking = bookings.find { it.stationId == station.id && it.bookingStatus == "APPROVED" }
                val isAvailable = occupiedBooking == null
                
                val stationIcon = remember(isAvailable) {
                    try {
                        val resId = if (isAvailable) {
                            com.example.R.drawable.ic_station_available
                        } else {
                            com.example.R.drawable.ic_station_unavailable
                        }
                        bitmapDescriptorFromVector(context, resId)
                    } catch (e: Exception) {
                        null
                    }
                }

                Marker(
                    state = MarkerState(position = stationLatLng),
                    title = station.stationName,
                    snippet = if (isAvailable) {
                        "Available - ₹${station.pricePerHour}/hr"
                    } else {
                        getRemainingOccupiedTimeText(occupiedBooking)
                    },
                    icon = stationIcon ?: BitmapDescriptorFactory.defaultMarker(
                        if (isAvailable) BitmapDescriptorFactory.HUE_GREEN else BitmapDescriptorFactory.HUE_RED
                    ),
                    onClick = {
                        selectedStation = station
                        coroutineScope.launch {
                            cameraPositionState.animate(CameraUpdateFactory.newLatLng(stationLatLng))
                        }
                        true
                    }
                )
            }

            // Draw driving route polyline if available
            routeDetails?.let { details ->
                Polyline(
                    points = details.polylinePoints,
                    color = MaterialTheme.colorScheme.primary,
                    width = 12f
                )
            }
        }

        // Overlay: Header with back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                    .testTag("map_back_button")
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
                        imageVector = Icons.Default.Map,
                        contentDescription = "Map view",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Peer Charger Map",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Overlay: Bottom Slider Sheet for Selected Station OR horizontal list of stations
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            AnimatedVisibility(
                visible = selectedStation == null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Straight line distance preview helper text
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Tap a marker or scroll stations below",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    // Horizontal Station Scroller Chips
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_horizontal_chips"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(stations) { station ->
                            val distanceKm = if (driverLocation != null) {
                                calculateDistance(
                                    driverLocation!!.latitude, driverLocation!!.longitude,
                                    station.latitude, station.longitude
                                )
                            } else {
                                null
                            }

                            val occupiedBooking = bookings.find { it.stationId == station.id && it.bookingStatus == "APPROVED" }
                            val isAvailable = occupiedBooking == null

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isAvailable) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .width(280.dp)
                                    .clickable {
                                        selectedStation = station
                                        coroutineScope.launch {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(
                                                    LatLng(station.latitude, station.longitude),
                                                    14f
                                                )
                                            )
                                        }
                                    }
                                    .testTag("map_chip_${station.id}"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isAvailable) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!station.imageUrl.isNullOrEmpty()) {
                                            coil.compose.AsyncImage(
                                                model = station.imageUrl,
                                                contentDescription = "Station Image",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Bolt,
                                                contentDescription = "Bolt",
                                                tint = if (isAvailable) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = station.stationName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (isAvailable) "Available" else "Occupied",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isAvailable) successContentColors() else MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = "•",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "₹${station.pricePerHour}/hr",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (!isAvailable && occupiedBooking != null) {
                                            Text(
                                                text = getRemainingOccupiedTimeText(occupiedBooking),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (distanceKm != null) {
                                            Text(
                                                text = "Distance: %.1f km".format(distanceKm),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedStation != null,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                selectedStation?.let { station ->
                    val distanceKm = if (driverLocation != null) {
                        calculateDistance(
                            driverLocation!!.latitude, driverLocation!!.longitude,
                            station.latitude, station.longitude
                        )
                    } else {
                        null
                    }

                    val occupiedBooking = bookings.find { it.stationId == station.id && it.bookingStatus == "APPROVED" }
                    val isAvailable = occupiedBooking == null

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("selected_station_map_sheet"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (!station.imageUrl.isNullOrEmpty()) {
                                coil.compose.AsyncImage(
                                    model = station.imageUrl,
                                    contentDescription = "Station Photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }

                            // Header row with status, name, close button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    if (isAvailable) successContainerColors()
                                                    else MaterialTheme.colorScheme.errorContainer,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isAvailable) "Available" else "Occupied",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAvailable) successContentColors()
                                                else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        Text(
                                            text = "₹${station.pricePerHour}/hr",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (!isAvailable && occupiedBooking != null) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "(${getRemainingOccupiedTimeText(occupiedBooking)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = station.stationName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = station.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { selectedStation = null },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close details",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Divider(color = MaterialTheme.colorScheme.surfaceVariant)

                            // Specs & route details
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Specs
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Column {
                                        Text("POWER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${station.powerKw} kW", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("TYPE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(station.chargerType, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Google Directions Info or Fallback
                                Column(horizontalAlignment = Alignment.End) {
                                    if (isLoadingRoute) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else if (routeDetails != null) {
                                        Text("DRIVING TIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Text(routeDetails!!.durationText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        Text(routeDetails!!.distanceText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else if (distanceKm != null) {
                                        Text("EST. DISTANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("%.1f km".format(distanceKm), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                        Text("Straight Line", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }

                            // Action buttons row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Navigate external fallback button
                                OutlinedButton(
                                    onClick = {
                                        val gmmIntentUri = Uri.parse("google.navigation:q=${station.latitude},${station.longitude}")
                                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                                            setPackage("com.google.android.apps.maps")
                                        }
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        } else {
                                            val fallbackUri = Uri.parse("geo:${station.latitude},${station.longitude}?q=${Uri.encode(station.stationName)}")
                                            val fallbackIntent = Intent(Intent.ACTION_VIEW, fallbackUri)
                                            context.startActivity(fallbackIntent)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("sheet_navigate_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(imageVector = Icons.Default.Navigation, contentDescription = "Navigate")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Navigate", fontWeight = FontWeight.Bold)
                                }

                                // View station booking button
                                Button(
                                    onClick = { onSelectStation(station.id) },
                                    enabled = isAvailable,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(50.dp)
                                        .testTag("sheet_view_station_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Text("View Station", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Haversine distance calculator for straight line estimates
private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0 // Earth radius in kilometers
    val latDistance = Math.toRadians(lat2 - lat1)
    val lonDistance = Math.toRadians(lon2 - lon1)
    val a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return r * c
}

private fun bitmapDescriptorFromVector(context: Context, vectorResId: Int): com.google.android.gms.maps.model.BitmapDescriptor? {
    val drawable = ContextCompat.getDrawable(context, vectorResId) ?: return null
    drawable.setBounds(0, 0, drawable.intrinsicWidth, drawable.intrinsicHeight)
    val bitmap = Bitmap.createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.draw(canvas)
    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

private fun getRemainingOccupiedTimeText(booking: ChargingBooking?): String {
    if (booking == null) return "Occupied"
    val createdAtStr = booking.createdAt ?: return "Occupied (${booking.selectedHours} hrs)"
    return try {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val createdDate = format.parse(createdAtStr) ?: return "Occupied (${booking.selectedHours} hrs)"
        val totalMillis = (booking.selectedHours * 60 * 60 * 1000).toLong()
        val endDateMillis = createdDate.time + totalMillis
        val remainingMillis = endDateMillis - System.currentTimeMillis()
        
        if (remainingMillis <= 0) {
            "Ending shortly"
        } else {
            val remainingMinutes = remainingMillis / (60 * 1000)
            if (remainingMinutes < 60) {
                "$remainingMinutes m left"
            } else {
                val hours = remainingMinutes / 60
                val mins = remainingMinutes % 60
                "${hours}h ${mins}m left"
            }
        }
    } catch (e: Exception) {
        "Occupied (${booking.selectedHours} hrs)"
    }
}
