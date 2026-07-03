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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.example.data.model.chargemate.EVModel
import com.example.data.model.chargemate.EVProfile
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
    onBack: () -> Unit,
    onNavigateToScanner: (() -> Unit)? = null,
    onNavigateToList: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val showOnlyCompatible by viewModel.showOnlyCompatible.collectAsState()
    val carryingOwnCharger by viewModel.carryingOwnCharger.collectAsState()
    val selectedEvProfile by viewModel.selectedEvProfile.collectAsState()
    val evProfiles by viewModel.evProfiles.collectAsState()
    var showProfilesManager by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadEVData()
    }

    val filteredStations = remember(stations, showOnlyCompatible, selectedEvProfile, carryingOwnCharger) {
        if (showOnlyCompatible && selectedEvProfile != null) {
            stations.filter { station ->
                val stationConnector = station.chargerType.replace(" ", "").lowercase()
                val connectorMatches = selectedEvProfile!!.connectors.any { 
                    it.replace(" ", "").lowercase() == stationConnector 
                }
                
                val isSocketType = stationConnector.contains("walloutlet") || stationConnector.contains("type2") || stationConnector.contains("socket") || stationConnector.contains("universal")
                val canUseByoc = carryingOwnCharger && isSocketType

                if (!connectorMatches && !canUseByoc) return@filter false

                val isDC = station.chargerType.contains("CCS", ignoreCase = true) || station.chargerType.contains("DC", ignoreCase = true)
                val maxPower = if (!isDC) selectedEvProfile!!.maxACPowerKw else selectedEvProfile!!.maxDCPowerKw
                
                if (canUseByoc && !connectorMatches) {
                    true
                } else {
                    station.powerKw <= maxPower
                }
            }
        } else {
            stations
        }
    }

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
            filteredStations.forEach { station ->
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

        // Overlay: Top controls grouped in a column
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            // Overlay: Header with back button and quick actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                Surface(
                    tonalElevation = 4.dp,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onNavigateToScanner != null) {
                    IconButton(
                        onClick = onNavigateToScanner,
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f), RoundedCornerShape(12.dp))
                            .testTag("map_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan QR",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (onNavigateToList != null) {
                    IconButton(
                        onClick = onNavigateToList,
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f), RoundedCornerShape(12.dp))
                            .testTag("map_list_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatListBulleted,
                            contentDescription = "View List",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // EV Filter Control Panel
            EVFilterControlPanel(
                showOnlyCompatible = showOnlyCompatible,
                carryingOwnCharger = carryingOwnCharger,
                selectedProfile = selectedEvProfile,
                profiles = evProfiles,
                onToggleCompatible = { viewModel.setShowOnlyCompatible(it) },
                onToggleCarryingOwnCharger = { viewModel.setCarryingOwnCharger(it) },
                onSelectProfile = { viewModel.selectEvProfile(it) },
                onManageProfiles = { showProfilesManager = true }
            )
        }

        if (showProfilesManager) {
            EVProfilesManagerDialog(
                viewModel = viewModel,
                onDismiss = { showProfilesManager = false }
            )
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
                        items(filteredStations) { station ->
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
                                        Spacer(modifier = Modifier.height(4.dp))
                                        StationCompatibilityBadge(
                                            station = station,
                                            selectedProfile = selectedEvProfile,
                                            carryingOwnCharger = carryingOwnCharger
                                        )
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

                            // EV Compatibility Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ElectricCar,
                                        contentDescription = "EV Profile Compatibility",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "EV COMPATIBILITY",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (selectedEvProfile != null) {
                                                "${selectedEvProfile!!.brand} ${selectedEvProfile!!.model}"
                                            } else {
                                                "No EV Profile Selected"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                
                                StationCompatibilityBadge(
                                    station = station,
                                    selectedProfile = selectedEvProfile,
                                    carryingOwnCharger = carryingOwnCharger
                                )
                            }

                            // Steps/Workflow Guidance Box to match physical charger booking model
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "How to Start Charging",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Navigation,
                                            contentDescription = "Step 1",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "1. Navigate to the station using GPS",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = "Step 2",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "2. Arrive and scan printed QR code to unlock connector",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Interactive Bring Your Own Cable (BYOC) Smart Prompt Card
                            val stationConnector = station.chargerType.replace(" ", "").lowercase()
                            val connectorMatches = selectedEvProfile?.connectors?.any { 
                                it.replace(" ", "").lowercase() == stationConnector 
                            } ?: false
                            val isSocketType = stationConnector.contains("walloutlet") || stationConnector.contains("type2") || stationConnector.contains("socket") || stationConnector.contains("universal")
                            
                            if (isSocketType && !connectorMatches) {
                                if (!carryingOwnCharger) {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Info,
                                                    contentDescription = "BYOC Info",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = "Carrying own charging cable/adapter?",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "This station is socket-only. If you have your own portable charger/cable with you, you can charge here safely.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = { viewModel.setCarryingOwnCharger(true) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.align(Alignment.End)
                                            ) {
                                                Text("Yes, enable BYOC mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                } else {
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "BYOC Active",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "BYOC Compatibility Active",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                                Text(
                                                    text = "You declared you're carrying your own cable. Securely couple your cable to this socket once unlocked.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.setCarryingOwnCharger(false) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Disable BYOC",
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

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

                                // Interactive Scan QR button (driver has to scan physically to unlock charger)
                                Button(
                                    onClick = { onNavigateToScanner?.invoke() },
                                    enabled = isAvailable,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(50.dp)
                                        .testTag("sheet_scan_qr_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                    )
                                ) {
                                    val btnIcon = if (isAvailable) Icons.Default.QrCodeScanner else Icons.Default.Lock
                                    val btnText = if (isAvailable) "Scan QR to Unlock" else "Station Occupied"
                                    Icon(
                                        imageVector = btnIcon, 
                                        contentDescription = btnText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(btnText, fontWeight = FontWeight.Bold)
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

enum class CompatibilityResult {
    NoProfile, Compatible, CompatibleBYOC, IncompatibleConnector, PowerExceeded
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EVFilterControlPanel(
    showOnlyCompatible: Boolean,
    carryingOwnCharger: Boolean,
    selectedProfile: EVProfile?,
    profiles: List<EVProfile>,
    onToggleCompatible: (Boolean) -> Unit,
    onToggleCarryingOwnCharger: (Boolean) -> Unit,
    onSelectProfile: (EVProfile?) -> Unit,
    onManageProfiles: () -> Unit
) {
    var dropdownExpanded by remember { mutableStateOf(false) }

    Surface(
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // EV Profile Selector with Dropdown
                Box {
                    InputChip(
                        selected = selectedProfile != null,
                        onClick = { dropdownExpanded = true },
                        label = {
                            Text(
                                text = if (selectedProfile != null) {
                                    "${selectedProfile.brand} ${selectedProfile.model}"
                                } else {
                                    "No EV Selected"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select EV Profile"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = "EV Car",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("map_ev_profile_chip")
                    )

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        if (profiles.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No EV profiles saved") },
                                onClick = {
                                    dropdownExpanded = false
                                    onManageProfiles()
                                }
                            )
                        } else {
                            profiles.forEach { profile ->
                                DropdownMenuItem(
                                    text = { Text("${profile.brand} ${profile.model} (${profile.variant})") },
                                    onClick = {
                                        onSelectProfile(profile)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                        Divider()
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Manage",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Manage EV Profiles")
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onManageProfiles()
                            },
                            modifier = Modifier.testTag("map_manage_ev_dropdown_item")
                        )
                    }
                }

                // Show Only Compatible Switch Chip
                FilterChip(
                    selected = showOnlyCompatible,
                    onClick = { onToggleCompatible(!showOnlyCompatible) },
                    label = {
                        Text(
                            text = "Show Compatible Only",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = if (showOnlyCompatible) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("map_compatibility_toggle_chip")
                )
            }

            if (selectedProfile != null) {
                Divider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Power,
                            contentDescription = "Own Charger Option",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Carrying own portable charger/cable",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Allows charging at Wall Outlets & Type 2 sockets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = carryingOwnCharger,
                        onCheckedChange = onToggleCarryingOwnCharger,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("map_carrying_own_charger_switch")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EVProfilesManagerDialog(
    viewModel: ChargeMateViewModel,
    onDismiss: () -> Unit
) {
    val profiles by viewModel.evProfiles.collectAsState()
    val models by viewModel.evModels.collectAsState()
    val selectedProfile by viewModel.selectedEvProfile.collectAsState()

    var isAddingNew by remember { mutableStateOf(false) }
    var selectedModelToQuickAdd by remember { mutableStateOf<EVModel?>(null) }

    // Custom Form States
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var variant by remember { mutableStateOf("") }
    var maxACPowerKw by remember { mutableStateOf("7.2") }
    var maxDCPowerKw by remember { mutableStateOf("50.0") }
    var selectedConnectors by remember { mutableStateOf(setOf("Type2", "CCS2")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isAddingNew) "Add EV Profile" else "My EV Profiles",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!isAddingNew) {
                    // List existing profiles
                    if (profiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No EV Profiles saved.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Add your EV to filter compatible chargers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    } else {
                        profiles.forEach { profile ->
                            val isSelected = selectedProfile?.id == profile.id
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectEvProfile(profile) }
                                    .testTag("ev_profile_card_${profile.id}"),
                                border = if (isSelected) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${profile.brand} ${profile.model}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Variant: ${profile.variant}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Connectors: ${profile.connectors.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Max AC: ${profile.maxACPowerKw} kW | Max DC: ${profile.maxDCPowerKw} kW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected Active Profile",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteEVProfile(profile.id) { }
                                            },
                                            modifier = Modifier.testTag("delete_ev_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Profile",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Form to Add New Profile
                    Text(
                        text = "Quick Add from Popular EV Models:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    // Horizontal Scroll of seed models
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(models) { seed ->
                            val isChosen = selectedModelToQuickAdd?.id == seed.id
                            FilterChip(
                                selected = isChosen,
                                onClick = {
                                    selectedModelToQuickAdd = seed
                                    brand = seed.brand
                                    model = seed.model
                                    variant = seed.variant
                                    maxACPowerKw = seed.maxACPowerKw.toString()
                                    maxDCPowerKw = seed.maxDCPowerKw.toString()
                                    selectedConnectors = seed.connectors.toSet()
                                },
                                label = { Text("${seed.brand} ${seed.model}") }
                            )
                        }
                    }
                    
                    Divider(modifier = Modifier.padding(vertical = 4.dp))
                    
                    // Custom specification fields
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand (e.g., Tata)") },
                        modifier = Modifier.fillMaxWidth().testTag("ev_form_brand"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model (e.g., Nexon EV)") },
                        modifier = Modifier.fillMaxWidth().testTag("ev_form_model"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = variant,
                        onValueChange = { variant = it },
                        label = { Text("Variant (e.g., Max / LR)") },
                        modifier = Modifier.fillMaxWidth().testTag("ev_form_variant"),
                        singleLine = true
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = maxACPowerKw,
                            onValueChange = { maxACPowerKw = it },
                            label = { Text("Max AC (kW)") },
                            modifier = Modifier.weight(1f).testTag("ev_form_max_ac"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = maxDCPowerKw,
                            onValueChange = { maxDCPowerKw = it },
                            label = { Text("Max DC (kW)") },
                            modifier = Modifier.weight(1f).testTag("ev_form_max_dc"),
                            singleLine = true
                        )
                    }
                    
                    Text(
                        text = "Supported Connectors:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Type2", "CCS2", "Type1", "CHAdeMO").forEach { conn ->
                            val isSupported = selectedConnectors.contains(conn)
                            FilterChip(
                                selected = isSupported,
                                onClick = {
                                    selectedConnectors = if (isSupported) {
                                        selectedConnectors - conn
                                    } else {
                                        selectedConnectors + conn
                                    }
                                },
                                label = { Text(conn) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isAddingNew) {
                Button(
                    onClick = {
                        isAddingNew = true
                        brand = ""
                        model = ""
                        variant = ""
                        maxACPowerKw = "7.2"
                        maxDCPowerKw = "50.0"
                        selectedConnectors = setOf("Type2", "CCS2")
                        selectedModelToQuickAdd = null
                    },
                    modifier = Modifier.testTag("dialog_add_new_ev_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add EV")
                }
            } else {
                Button(
                    onClick = {
                        if (brand.isNotBlank() && model.isNotBlank()) {
                            viewModel.saveEVProfile(
                                brand = brand.trim(),
                                model = model.trim(),
                                variant = variant.trim(),
                                connectors = selectedConnectors.toList(),
                                maxAC = maxACPowerKw.toDoubleOrNull() ?: 7.2,
                                maxDC = maxDCPowerKw.toDoubleOrNull() ?: 50.0
                            ) { success ->
                                if (success) {
                                    isAddingNew = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("dialog_save_ev_button")
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            if (!isAddingNew) {
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog_close_button")) {
                    Text("Close")
                }
            } else {
                TextButton(onClick = { isAddingNew = false }) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun StationCompatibilityBadge(
    station: ChargingStation,
    selectedProfile: EVProfile?,
    carryingOwnCharger: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (selectedProfile == null) {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "No EV Selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        return
    }

    val result = remember(station, selectedProfile, carryingOwnCharger) {
        val stationConnector = station.chargerType.replace(" ", "").lowercase()
        val connectorMatches = selectedProfile.connectors.any { 
            it.replace(" ", "").lowercase() == stationConnector 
        }
        
        val isSocketType = stationConnector.contains("walloutlet") || stationConnector.contains("type2") || stationConnector.contains("socket") || stationConnector.contains("universal")
        val canUseByoc = carryingOwnCharger && isSocketType
 
        if (!connectorMatches && !canUseByoc) {
            CompatibilityResult.IncompatibleConnector
        } else {
            val isDC = station.chargerType.contains("CCS", ignoreCase = true) || station.chargerType.contains("DC", ignoreCase = true)
            val maxPower = if (!isDC) selectedProfile.maxACPowerKw else selectedProfile.maxDCPowerKw
            
            if (canUseByoc && !connectorMatches) {
                CompatibilityResult.CompatibleBYOC
            } else if (station.powerKw > maxPower) {
                CompatibilityResult.PowerExceeded
            } else {
                CompatibilityResult.Compatible
            }
        }
    }

    val (bg, fg, label, icon) = when (result) {
        CompatibilityResult.Compatible -> Quadruple(
            successContainerColors(),
            successContentColors(),
            "Compatible with your EV",
            Icons.Default.CheckCircle
        )
        CompatibilityResult.CompatibleBYOC -> Quadruple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            "Compatible (Own Charger/Cable)",
            Icons.Default.Power
        )
        CompatibilityResult.IncompatibleConnector -> Quadruple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
            MaterialTheme.colorScheme.onErrorContainer,
            "Incompatible (Connector)",
            Icons.Default.Error
        )
        CompatibilityResult.PowerExceeded -> Quadruple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
            MaterialTheme.colorScheme.onErrorContainer,
            "Incompatible (Power Limit)",
            Icons.Default.Warning
        )
        else -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Incompatible",
            Icons.Default.Error
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Simple Quadruple helper data container
private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
