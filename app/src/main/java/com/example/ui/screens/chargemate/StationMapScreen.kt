package com.example.ui.screens.chargemate

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.zIndex
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import android.content.pm.PackageManager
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
    onNavigateToList: (() -> Unit)? = null,
    initialSelectedStationId: String? = null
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
    val rawStations by viewModel.stations.collectAsState()
    val rankedStations by viewModel.rankedStations.collectAsState()
    val stations = if (rankedStations.isNotEmpty()) rankedStations else rawStations
    val bookings by viewModel.bookings.collectAsState()
    val currentDriverId by viewModel.driverId.collectAsState()
    val showOnlyCompatible by viewModel.showOnlyCompatible.collectAsState()
    val carryingOwnCharger by viewModel.carryingOwnCharger.collectAsState()
    val selectedEvProfile by viewModel.selectedEvProfile.collectAsState()
    val evProfiles by viewModel.evProfiles.collectAsState()
    val stationIntents by viewModel.stationIntents.collectAsState()
    val activeTripStationId by viewModel.activeTripStationId.collectAsState()
    val tripDistanceLeftKm by viewModel.tripDistanceLeftKm.collectAsState()
    val hasArrivedAtStation by viewModel.hasArrivedAtStation.collectAsState()
    var showProfilesManager by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadEVData()
        viewModel.fetchRankedStations(18.5204, 73.8567, 50.0)
    }

    val filteredStations = remember(stations, showOnlyCompatible, selectedEvProfile, carryingOwnCharger) {
        val currentProfile = selectedEvProfile
        if (showOnlyCompatible && currentProfile != null) {
            stations.filter { station ->
                val stationConnector = station.chargerType.replace(" ", "").lowercase()
                val connectorMatches = currentProfile.connectors.any { 
                    it.replace(" ", "").lowercase() == stationConnector 
                }
                
                val isSocketType = stationConnector.contains("walloutlet") || stationConnector.contains("type2") || stationConnector.contains("socket") || stationConnector.contains("universal")
                val canUseByoc = carryingOwnCharger && isSocketType

                if (!connectorMatches && !canUseByoc) return@filter false

                val isDC = station.chargerType.contains("CCS", ignoreCase = true) || station.chargerType.contains("DC", ignoreCase = true)
                val maxPower = if (!isDC) currentProfile.maxACPowerKw else currentProfile.maxDCPowerKw
                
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

    val isLocationGranted = remember(locationPermissionState.permissions) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    // User/Driver Location
    var driverLocation by remember { mutableStateOf<LatLng?>(null) }
    
    // Default location (center of Pune, India)
    val defaultLocation = LatLng(18.5204, 73.8567)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 13f)
    }

    var isMapsInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(context) {
        if (isGmsAvailable) {
            try {
                com.google.android.gms.maps.MapsInitializer.initialize(context)
                isMapsInitialized = true
            } catch (e: Exception) {
                android.util.Log.e("StationMapScreen", "Failed to initialize Maps SDK", e)
            }
        }
    }

    // Request permissions once on entry if not already granted
    LaunchedEffect(Unit) {
        if (!isLocationGranted) {
            kotlinx.coroutines.delay(500)
            locationPermissionState.launchMultiplePermissionRequest()
        }
    }

    // Load driver's actual location if permissions granted
    LaunchedEffect(isLocationGranted) {
        if (isLocationGranted) {
            try {
                val loc = LocationProvider.getCurrentLocation(context)
                if (loc != null) {
                    val driverLatLng = LatLng(loc.latitude, loc.longitude)
                    driverLocation = driverLatLng
                }
            } catch (e: Exception) {
                android.util.Log.e("StationMapScreen", "Failed to retrieve current location at launch", e)
            }
        }
    }

    // Selected Station State
    var selectedStation by remember { mutableStateOf<ChargingStation?>(null) }
    
    LaunchedEffect(initialSelectedStationId, filteredStations) {
        if (initialSelectedStationId != null && selectedStation == null) {
            selectedStation = filteredStations.find { it.id == initialSelectedStationId }
        }
    }
    var routeDetails by remember { mutableStateOf<RouteDetails?>(null) }
    var isLoadingRoute by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val cardWidth = 280.dp
    val sidePadding = remember(screenWidth) {
        val remaining = screenWidth - cardWidth
        if (remaining > 0.dp) remaining / 2 else 16.dp
    }

    // Derived state to find which station is centered in the view port
    val centeredItem = remember(lazyListState) {
        derivedStateOf {
            val layoutInfo = lazyListState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) return@derivedStateOf null
            
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
            visibleItems.minByOrNull { item ->
                val itemCenter = item.offset + item.size / 2f
                kotlin.math.abs(itemCenter - viewportCenter)
            }
        }
    }

    val activeCenteredStation = remember(filteredStations) {
        derivedStateOf {
            val item = centeredItem.value
            if (item != null && item.index in filteredStations.indices) {
                filteredStations[item.index]
            } else {
                null
            }
        }
    }

    var lastCenteredStationId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lazyListState.isScrollInProgress, activeCenteredStation.value) {
        val station = activeCenteredStation.value
        if (station != null && !lazyListState.isScrollInProgress && station.id != lastCenteredStationId && selectedStation == null) {
            lastCenteredStationId = station.id
            if (isGmsAvailable) {
                coroutineScope.launch {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(station.latitude, station.longitude),
                            14f
                        )
                    )
                }
            }
        }
    }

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
        if (isGmsAvailable) {
            // Google Map composable
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = false,
                    mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, com.example.R.raw.map_style)
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false
                ),
                onMapClick = {
                    selectedStation = null
                }
            ) {
                // Driver/User actual vehicle location marker
                driverLocation?.let { dLoc ->
                    val carIcon = remember(isMapsInitialized) {
                        if (isMapsInitialized) {
                            try {
                                bitmapDescriptorFromVector(context, com.example.R.drawable.ic_car)
                                    ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                            } catch (e: Throwable) {
                                null
                            }
                        } else {
                            null
                        }
                    }
                    Marker(
                        state = MarkerState(position = dLoc),
                        title = "My Vehicle",
                        snippet = "Active EV Driver Location",
                        icon = carIcon
                    )
                }

                // Add markers for all stations
                filteredStations.forEach { station ->
                    val stationLatLng = LatLng(station.latitude, station.longitude)
                    val occupiedBooking = bookings.find { b ->
                        b.stationId == station.id && (
                            b.bookingStatus == "APPROVED" ||
                            b.bookingStatus == "PENDING"
                        )
                    }
                    val isAvailable = occupiedBooking == null
                    
                    val stationIcon = remember(isAvailable, isMapsInitialized) {
                        if (isMapsInitialized) {
                            try {
                                val resId = if (isAvailable) {
                                    com.example.R.drawable.ic_station_available
                                } else {
                                    com.example.R.drawable.ic_station_unavailable
                                }
                                bitmapDescriptorFromVector(context, resId)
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
                    )
                }

                // Draw driving route polyline if available
                routeDetails?.let { details ->
                    Polyline(
                        points = details.polylinePoints,
                        color = Color(0xFF0F2650),
                        width = 12f
                    )
                }
            }
        } else {
            // Render beautiful Interactive Mock Map Canvas Fallback (100% crash proof)
            MockInteractiveMapCanvas(
                modifier = Modifier.fillMaxSize(),
                stations = filteredStations,
                selectedStation = selectedStation,
                onSelectStation = { selectedStation = it },
                driverLocation = driverLocation,
                bookings = bookings,
                stationIntents = stationIntents,
                onMapClick = { selectedStation = null },
                focusedStation = activeCenteredStation.value
            )
        }

        // Overlay: Top controls grouped in a column
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            // Overlay: Header with back button and quick actions
            if (false) Row(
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
                            color = Color(0xFF0F2650),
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
                            tint = Color(0xFF1565C0)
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
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "View List",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

                        
        }

        if (showProfilesManager) {
            EVProfilesManagerDialog(
                viewModel = viewModel,
                onDismiss = { showProfilesManager = false }
            )
        }

        // Custom My Location / Center on Car FAB (High-Fidelity, fully responsive)
        val bottomFabPadding by animateDpAsState(
            targetValue = if (selectedStation != null) 360.dp else 240.dp,
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "my_location_fab_padding"
        )

        SmallFloatingActionButton(
            onClick = {
                coroutineScope.launch {
                    try {
                        val loc = if (isLocationGranted) {
                            LocationProvider.getCurrentLocation(context)
                        } else {
                            null
                        }
                        val targetLatLng = if (loc != null) {
                            LatLng(loc.latitude, loc.longitude).also { driverLocation = it }
                        } else {
                            driverLocation
                        }
                        if (targetLatLng != null) {
                            if (isGmsAvailable) {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(targetLatLng, 14f)
                                )
                            }
                        } else {
                            if (!isLocationGranted) {
                                locationPermissionState.launchMultiplePermissionRequest()
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("StationMapScreen", "Failed to retrieve location from FAB", e)
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = Color(0xFF1565C0),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = bottomFabPadding, end = 16.dp)
                .zIndex(1f)
                .testTag("map_my_location_fab")
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = "My Car Location",
                modifier = Modifier.size(20.dp)
            )
        }

        if (onNavigateToScanner != null) {
            FloatingActionButton(
                onClick = onNavigateToScanner,
                containerColor = Color(0xFF1955A5), // teal
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = bottomFabPadding + 56.dp, end = 16.dp)
                    .zIndex(1f)
                    .testTag("qr_scan_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Scan QR Code",
                    modifier = Modifier.size(28.dp)
                )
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
                        color = Color(0xFFF2F4F7).copy(alpha = 0.95f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Tap a marker or scroll stations below",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF6C727F),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    // Horizontal Station Scroller Chips
                    LazyRow(
                        state = lazyListState,
                        flingBehavior = rememberSnapFlingBehavior(lazyListState),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_horizontal_chips"),
                        contentPadding = PaddingValues(horizontal = sidePadding),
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

                            val occupiedBooking = bookings.find { b ->
                                b.stationId == station.id && (
                                    b.bookingStatus == "APPROVED" ||
                                    b.bookingStatus == "PENDING"
                                )
                            }
                            val isAvailable = occupiedBooking == null
                            val isCentered = activeCenteredStation.value?.id == station.id
                            val scaleAmount by animateFloatAsState(
                                targetValue = if (isCentered) 1.04f else 0.96f,
                                animationSpec = spring(stiffness = Spring.StiffnessLow),
                                label = "card_scale"
                            )

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCentered) {
                                        Color.White
                                    } else {
                                        Color(0xFFF9FBFB).copy(alpha = 0.95f)
                                    },
                                    contentColor = if (isCentered) {
                                        Color(0xFF0F2650)
                                    } else {
                                        Color(0xFF6C727F)
                                    }
                                ),
                                border = BorderStroke(
                                    width = if (isCentered) 2.5.dp else 1.dp,
                                    color = if (isCentered) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        if (isAvailable) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    }
                                ),
                                modifier = Modifier
                                    .width(280.dp)
                                    .graphicsLayer {
                                        scaleX = scaleAmount
                                        scaleY = scaleAmount
                                    }
                                    .clickable {
                                        selectedStation = station
                                        if (isGmsAvailable) {
                                            coroutineScope.launch {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(
                                                        LatLng(station.latitude, station.longitude),
                                                        14f
                                                    )
                                                )
                                            }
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
                                                else Color(0xFF6C727F)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = station.stationName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F2650),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!station.reasonBadge.isNullOrEmpty()) {
                                                    Surface(
                                                        color = Color(0xFFF2F4F7),
                                                        contentColor = Color(0xFF6C727F),
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = station.reasonBadge ?: "",
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                if (station.predictedAvailability != null) {
                                                    val (textStr, colorScheme) = when (station.predictedAvailability) {
                                                        "likely_free" -> Pair("Likely free", Color(0xFFE3F2FD))
                                                        "usually_busy" -> Pair("Usually occupied at this time", Color(0xFFFFEBEE))
                                                        else -> Pair("Might be busy", Color(0xFFF2F4F7))
                                                    }
                                                    val onColor = when (station.predictedAvailability) {
                                                        "likely_free" -> Color(0xFF1565C0)
                                                        "usually_busy" -> Color(0xFFC62828)
                                                        else -> Color(0xFF6C727F)
                                                    }
                                                    Surface(
                                                        color = colorScheme,
                                                        contentColor = onColor,
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = androidx.compose.material.icons.Icons.Default.Schedule,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(12.dp).padding(end = 4.dp)
                                                            )
                                                            Text(
                                                                text = textStr,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            val favorites by viewModel.favoriteStationIds.collectAsState()
                                            IconButton(
                                                onClick = { viewModel.toggleFavorite(station.id) },
                                                modifier = Modifier.size(24.dp).testTag("favorite_button_${station.id}")
                                            ) {
                                                val isFavorite = favorites.contains(station.id)
                                                Icon(
                                                    imageVector = if (isFavorite) androidx.compose.material.icons.Icons.Default.Favorite else androidx.compose.material.icons.Icons.Default.FavoriteBorder,
                                                    contentDescription = "Favorite",
                                                    tint = if (isFavorite) androidx.compose.ui.graphics.Color.Red else Color(0xFF6C727F)
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (isAvailable) "Available" 
                                                       else "Occupied",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isAvailable) successContentColors() 
                                                        else MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                text = "•",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF6C727F)
                                            )
                                            Text(
                                                text = "₹${station.pricePerKwh}/kWh",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF6C727F),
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
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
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

                    val occupiedBooking = bookings.find { b ->
                        b.stationId == station.id && (
                            b.bookingStatus == "APPROVED" ||
                            b.bookingStatus == "PENDING"
                        )
                    }
                    val isAvailable = occupiedBooking == null

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(500.dp)
                            .padding(horizontal = 16.dp)
                            .testTag("selected_station_map_sheet"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        var showThumbsUp by remember { mutableStateOf(false) }
                        val intentsForThisStation = stationIntents[station.id] ?: emptySet()
                        val hasMyIntent = intentsForThisStation.contains(currentDriverId)
                        val intentCount = intentsForThisStation.size

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 1. Scrollable Info Area
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                                text = if (isAvailable) "Available" 
                                                       else "Occupied",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAvailable) successContentColors()
                                                       else Color(0xFFC62828)
                                            )
                                        }
                                        Text(
                                            text = "₹${station.pricePerKwh}/kWh",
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
                                    
                                    val isSocketType = station.chargerType.lowercase().contains("wall") || station.chargerType.lowercase().contains("socket") || station.chargerType.lowercase().contains("outlet") || station.chargerType.lowercase().contains("universal")
                                    if (isSocketType) {
                                        Box(
                                            modifier = Modifier
                                                .padding(vertical = 4.dp)
                                                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Power,
                                                    contentDescription = "Socket Badge",
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Standard Socket (BYOC - Carry Own Cable/Adapter)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = station.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF6C727F),
                                        maxLines = 2,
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
                                        tint = Color(0xFF6C727F),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF2F4F7))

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
                                            color = Color(0xFF6C727F)
                                        )
                                        val currentProf = selectedEvProfile
                                        Text(
                                            text = if (currentProf != null) {
                                                "${currentProf.brand} ${currentProf.model}"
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
                                        color = Color(0xFF1565C0)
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
                                            color = Color(0xFF6C727F)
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
                                            color = Color(0xFF6C727F)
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
                                                    color = Color(0xFF6C727F)
                                                )
                                            }
                                            Text(
                                                text = "This station is socket-only. If you have your own portable charger/cable with you, you can charge here safely.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF6C727F)
                                            )
                                            Button(
                                                onClick = { viewModel.setCarryingOwnCharger(true) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = Color(0xFF1565C0)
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
                                        Text("POWER", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text("${station.powerKw} kW", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("TYPE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text(station.chargerType, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Google Directions Info or Fallback
                                Column(horizontalAlignment = Alignment.End) {
                                    if (isLoadingRoute) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else if (routeDetails != null) {
                                        Text("DRIVING TIME", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0F2650), fontWeight = FontWeight.Bold)
                                        Text(routeDetails!!.durationText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        Text(routeDetails!!.distanceText, style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                    } else if (distanceKm != null) {
                                        Text("EST. DISTANCE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text("%.1f km".format(distanceKm), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                        Text("Straight Line", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F).copy(alpha = 0.5f))
                                    }
                                }
                            }


                             Spacer(modifier = Modifier.height(8.dp))

                             // Active Intent Queue Card displaying drivers in queue
                             Card(
                                 modifier = Modifier.fillMaxWidth(),
                                 colors = CardDefaults.cardColors(
                                     containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                 ),
                                 shape = RoundedCornerShape(12.dp),
                                 border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                             ) {
                                 Column(
                                     modifier = Modifier.padding(12.dp),
                                     verticalArrangement = Arrangement.spacedBy(8.dp)
                                 ) {
                                     Text(
                                         text = "Active Intent Queue (${intentsForThisStation.size})",
                                         style = MaterialTheme.typography.titleSmall,
                                         fontWeight = FontWeight.Bold,
                                         color = MaterialTheme.colorScheme.primary
                                     )
                                     if (intentsForThisStation.isEmpty()) {
                                         Text(
                                             text = "No drivers have expressed intent yet. Be the first!",
                                             style = MaterialTheme.typography.bodySmall,
                                             color = Color(0xFF6C727F)
                                         )
                                     } else {
                                         Column(
                                             verticalArrangement = Arrangement.spacedBy(6.dp)
                                         ) {
                                             intentsForThisStation.forEachIndexed { index, driver ->
                                                 val isMe = driver == currentDriverId
                                                 Row(
                                                     verticalAlignment = Alignment.CenterVertically,
                                                     horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                     modifier = Modifier.fillMaxWidth()
                                                 ) {
                                                     Icon(
                                                         imageVector = if (isMe) Icons.Default.Person else Icons.Default.AccountCircle,
                                                         contentDescription = null,
                                                         tint = if (isMe) MaterialTheme.colorScheme.primary else Color(0xFF6C727F),
                                                         modifier = Modifier.size(16.dp)
                                                     )
                                                     Text(
                                                         text = if (isMe) "Driver: $driver (You)" else "Driver: $driver",
                                                         style = MaterialTheme.typography.bodySmall,
                                                         fontWeight = if (isMe) FontWeight.Bold else FontWeight.Normal,
                                                         color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                     )
                                                     Spacer(modifier = Modifier.weight(1f))
                                                     androidx.compose.material3.Badge(
                                                         containerColor = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                                     ) {
                                                         Text(
                                                             text = "#${index + 1}",
                                                             color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                             modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                             style = MaterialTheme.typography.labelSmall
                                                         )
                                                     }
                                                 }
                                             }
                                         }
                                     }
                                 }
                             }
                            } // Close Scrollable Info Area

                            
                            androidx.compose.runtime.LaunchedEffect(station.id) {
                                while (true) {
                                    viewModel.refreshQueueState(station.id)
                                    kotlinx.coroutines.delay(5000)
                                }
                            }
                            val queueState by viewModel.activeQueueState.collectAsState()
                            val myQueueEntry = queueState.find { it.driverId == currentDriverId }
                            val myQueuePosition = if (myQueueEntry != null) queueState.indexOf(myQueueEntry) + 1 else 0
                            
                            // 2. Fixed Bottom Actions Area

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                // Queue Position Indicator
                                if (myQueuePosition > 0) {
                                    Surface(
                                        color = Color(0xFFF2F4F7),
                                        contentColor = Color(0xFF6C727F),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Queue, contentDescription = "Queue")
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text("You're #${myQueuePosition} in the queue", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                Text("Estimated arrival locked in", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f))
                                            }
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            viewModel.joinQueue(station.id, System.currentTimeMillis() + 15 * 60000) // 15 min mock ETA
                                        },
                                        modifier = Modifier.fillMaxWidth().height(40.dp).padding(bottom = 4.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                                    ) {
                                        Icon(imageVector = Icons.Default.Queue, contentDescription = "Queue", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Join Smart Queue")
                                    }
                                }

                                // Primary "Show Intent" CTA button

                                Button(
                                    onClick = {
                                        val intentsBefore = stationIntents[station.id] ?: emptySet()
                                        val alreadyHas = intentsBefore.contains(currentDriverId)
                                        viewModel.toggleIntent(station.id)
                                        if (!alreadyHas) {
                                            showThumbsUp = true
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("sheet_express_intent_full_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasMyIntent) MaterialTheme.colorScheme.secondaryContainer 
                                                         else MaterialTheme.colorScheme.primary,
                                        contentColor = if (hasMyIntent) MaterialTheme.colorScheme.onSecondaryContainer 
                                                       else MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    val btnIcon = if (hasMyIntent) Icons.Default.CheckCircle else Icons.Default.Bolt
                                    val btnText = if (hasMyIntent) "Intent Shown ($intentCount)" else "Show Intent to Charge ($intentCount)"
                                    Icon(imageVector = btnIcon, contentDescription = btnText, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(btnText, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                                }

                                // Secondary Navigation Button (Triggers immersive in-app guidance simulator)
                                OutlinedButton(
                                    onClick = {
                                        val uri = android.net.Uri.parse("google.navigation:q=${station.latitude},${station.longitude}")
                                        val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                        mapIntent.setPackage("com.google.android.apps.maps")
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        } else {
                                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${station.latitude},${station.longitude}")))
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sheet_navigate_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(imageVector = Icons.Default.Navigation, contentDescription = "Navigate", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Navigate", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // IN-APP GPS ACTIVE NAVIGATION / TRIP SIMULATOR OVERLAY
        // -------------------------------------------------------------
        activeTripStationId?.let { tripStationId ->
            val tripStation = stations.find { it.id == tripStationId }
            if (tripStation != null) {
                // Auto Driving Simulation logic
                var isAutoDriving by remember { mutableStateOf(false) }
                LaunchedEffect(isAutoDriving, tripDistanceLeftKm) {
                    if (isAutoDriving && tripDistanceLeftKm > 0.0) {
                        kotlinx.coroutines.delay(1000)
                        val nextDist = (tripDistanceLeftKm - 0.5).coerceAtLeast(0.0)
                        viewModel.setTripDistanceLeft(nextDist)
                        if (nextDist <= 0.0) {
                            isAutoDriving = false
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .clickable(enabled = false) {}, // intercept clicks
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // GPS Active Navigation Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Navigation,
                                contentDescription = "Navigation icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "GPS ACTIVE GUIDANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Navigating to ${tripStation.stationName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Direction Indicator HUD
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasArrivedAtStation) Icons.Default.CheckCircle 
                                                  else if (tripDistanceLeftKm > 1.5) Icons.AutoMirrored.Filled.ArrowForward
                                                  else Icons.Default.Navigation,
                                    contentDescription = "HUD icon",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Column {
                                    Text(
                                        text = if (hasArrivedAtStation) "You have arrived at your destination!"
                                               else if (tripDistanceLeftKm > 1.5) "In 400m, turn right onto Ganeshkhind Road"
                                               else "Continue straight for 1km toward ${tripStation.stationName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (hasArrivedAtStation) "Directly next to physical charger QR code"
                                               else "Estimated remaining time: ${(tripDistanceLeftKm * 2).toInt()} mins",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF6C727F)
                                    )
                                }
                            }
                        }

                        // Progress Indicator / Distance left
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Remaining Distance:", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = String.format("%.1f km", tripDistanceLeftKm),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = if (hasArrivedAtStation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ((2.5 - tripDistanceLeftKm) / 2.5).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = Color(0xFF0F2650),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        // Simulation Control Buttons
                        if (!hasArrivedAtStation) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { isAutoDriving = !isAutoDriving },
                                    modifier = Modifier.weight(1f).testTag("nav_auto_drive_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAutoDriving) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = if (isAutoDriving) Color(0xFFC62828) else Color(0xFF1565C0)
                                    )
                                ) {
                                    Icon(imageVector = if (isAutoDriving) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isAutoDriving) "Pause Drive" else "Auto Drive")
                                }

                                Button(
                                    onClick = { 
                                        isAutoDriving = false
                                        viewModel.setTripDistanceLeft(0.0) 
                                    },
                                    modifier = Modifier.weight(1f).testTag("nav_arrive_instantly_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Arrive Now")
                                }
                            }
                        } else {
                            // Arrived! Action triggers
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "ARRIVED AT PHYSICAL STATION",
                                        fontWeight = FontWeight.Black,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "You are now standing directly next to the smart plug charging station. Scan the printed physical QR code to immediately configure energy supply.",
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Massive SCAN QR CTA Button
                            Button(
                                onClick = {
                                    viewModel.endTrip()
                                    onNavigateToScanner?.invoke()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("nav_scan_qr_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Scan Station QR Code", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        // Cancel guidance button
                        OutlinedButton(
                            onClick = { viewModel.endTrip() },
                            modifier = Modifier.fillMaxWidth().testTag("nav_cancel_guidance_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel Guidance", fontWeight = FontWeight.Bold)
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
    val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 48
    val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 48
    drawable.setBounds(0, 0, width, height)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.draw(canvas)
    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

private fun isBookingHoldActive(booking: ChargingBooking): Boolean {
    if (booking.bookingStatus == "APPROVED") return true
    if (booking.bookingStatus == "HOLD" || booking.bookingStatus == "PENDING") {
        val createdAtStr = booking.createdAt ?: return false
        return try {
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val createdDate = format.parse(createdAtStr) ?: return false
            val holdDuration = 10 * 60 * 1000L // 10 minutes
            val elapsed = System.currentTimeMillis() - createdDate.time
            elapsed < holdDuration
        } catch (e: Exception) {
            false
        }
    }
    return false
}

private fun getRemainingOccupiedTimeText(booking: ChargingBooking?): String {
    if (booking == null) return "Occupied"
    val createdAtStr = booking.createdAt ?: return "Occupied"
    
    if (booking.bookingStatus == "HOLD" || booking.bookingStatus == "PENDING") {
        return try {
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val createdDate = format.parse(createdAtStr) ?: return "Blocked"
            val holdDuration = 10 * 60 * 1000L
            val elapsed = System.currentTimeMillis() - createdDate.time
            val remainingMillis = holdDuration - elapsed
            if (remainingMillis <= 0) {
                "Hold Expired"
            } else {
                val remainingMinutes = remainingMillis / (60 * 1000)
                "Blocked ($remainingMinutes m left)"
            }
        } catch (e: Exception) {
            "Blocked"
        }
    }
    
    return try {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val createdDate = format.parse(createdAtStr) ?: return "Occupied (${booking.selectedKwh} kWh)"
        val estimatedHours = booking.selectedKwh / 11.0 // Estimate duration based on standard 11kW speed
        val totalMillis = (estimatedHours * 60 * 60 * 1000).toLong()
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
        "Occupied (${booking.selectedKwh} kWh)"
    }
}

enum class CompatibilityResult {
    NoProfile, Compatible, CompatibleBYOC, IncompatibleConnector, PowerExceeded
}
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Vehicle Selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Vehicle Profile", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
            Box {
                OutlinedButton(
                    onClick = { dropdownExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F2650))
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedProfile != null) "${selectedProfile.brand} ${selectedProfile.model}" else "No EV Selected",
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }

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
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Settings, contentDescription = "Manage", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Manage EV Profiles")
                            }
                        },
                        onClick = {
                            dropdownExpanded = false
                            onManageProfiles()
                        }
                    )
                }
            }
        }

        // Filters
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Station Requirements", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
            
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().clickable { onToggleCompatible(!showOnlyCompatible) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(40.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.EvStation, contentDescription = null, tint = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Show Compatible Only", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                            Text("Matches your EV's plug type", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = showOnlyCompatible,
                        onCheckedChange = onToggleCompatible,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1955A5), checkedTrackColor = Color(0xFF1955A5).copy(alpha = 0.5f))
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().clickable { onToggleCarryingOwnCharger(!carryingOwnCharger) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.size(40.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Power, contentDescription = null, tint = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Carrying portable charger", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                            Text("Includes wall sockets (BYOC)", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = carryingOwnCharger,
                        onCheckedChange = onToggleCarryingOwnCharger,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1955A5), checkedTrackColor = Color(0xFF1955A5).copy(alpha = 0.5f))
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
        containerColor = Color.White,
        titleContentColor = Color(0xFF0F2650),
        textContentColor = Color(0xFF0F2650),
        modifier = Modifier.fillMaxWidth(0.95f),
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
                                    tint = Color(0xFF6C727F).copy(alpha = 0.4f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No EV Profiles saved.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF6C727F)
                                )
                                Text(
                                    text = "Add your EV to filter compatible chargers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF6C727F).copy(alpha = 0.7f)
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
                                            color = Color(0xFF6C727F)
                                        )
                                        Text(
                                            text = "Connectors: ${profile.connectors.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF0F2650),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Max AC: ${profile.maxACPowerKw} kW | Max DC: ${profile.maxDCPowerKw} kW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF6C727F)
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
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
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
            color = Color(0xFFF2F4F7),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFE0E0E0))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF6C727F),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "No EV Selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6C727F),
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
            Color(0xFFC62828),
            "Incompatible (Connector)",
            Icons.Default.Error
        )
        CompatibilityResult.PowerExceeded -> Quadruple(
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
            Color(0xFFC62828),
            "Incompatible (Power Limit)",
            Icons.Default.Warning
        )
        else -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant,
            Color(0xFF6C727F),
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

@Composable
fun MockInteractiveMapCanvas(
    modifier: Modifier = Modifier,
    stations: List<ChargingStation>,
    selectedStation: ChargingStation?,
    onSelectStation: (ChargingStation) -> Unit,
    driverLocation: LatLng?,
    bookings: List<ChargingBooking>,
    stationIntents: Map<String, Set<String>>,
    onMapClick: () -> Unit,
    focusedStation: ChargingStation? = null
) {
    var zoomLevel by remember { mutableStateOf(1.0f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    val centerLat = 18.5204
    val centerLng = 73.8567

    // Auto-center on the focused/centered station or selected station if it changes
    LaunchedEffect(focusedStation, zoomLevel) {
        val targetStation = focusedStation ?: selectedStation
        if (targetStation != null) {
            val scale = 14000f * zoomLevel
            offsetX = -(targetStation.longitude - centerLng).toFloat() * scale
            offsetY = (targetStation.latitude - centerLat).toFloat() * scale
        }
    }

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
                color = Color(0xFF1955A5).copy(alpha = 0.05f),
                center = Offset(centerX + offsetX, centerY + offsetY),
                radius = 300f * zoomLevel,
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = Color(0xFF1955A5).copy(alpha = 0.02f),
                center = Offset(centerX + offsetX, centerY + offsetY),
                radius = 600f * zoomLevel,
                style = Stroke(width = 2f)
            )

            if (selectedStation != null && driverLocation != null) {
                val scale = 14000f * zoomLevel
                val sX = centerX + (selectedStation.longitude - centerLng).toFloat() * scale + offsetX
                val sY = centerY - (selectedStation.latitude - centerLat).toFloat() * scale + offsetY
                val dX = centerX + (driverLocation.longitude - centerLng).toFloat() * scale + offsetX
                val dY = centerY - (driverLocation.latitude - centerLat).toFloat() * scale + offsetY

                val pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                drawLine(
                    color = Color(0xFF1955A5),
                    start = Offset(dX, dY),
                    end = Offset(sX, sY),
                    strokeWidth = 6f,
                    pathEffect = pathEffect
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { onMapClick() }
        )

        val scale = 14000f * zoomLevel

        driverLocation?.let { loc ->
            val vX = centerX + (loc.longitude - centerLng).toFloat() * scale + offsetX
            val vY = centerY - (loc.latitude - centerLat).toFloat() * scale + offsetY

            Box(
                modifier = Modifier
                    .offset(
                        x = (vX / LocalContext.current.resources.displayMetrics.density).dp - 24.dp,
                        y = (vY / LocalContext.current.resources.displayMetrics.density).dp - 24.dp
                    )
                    .size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFF2196F3).copy(alpha = 0.2f), CircleShape)
                )
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "My Vehicle",
                    tint = Color(0xFF2196F3),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        stations.forEach { station ->
            val sX = centerX + (station.longitude - centerLng).toFloat() * scale + offsetX
            val sY = centerY - (station.latitude - centerLat).toFloat() * scale + offsetY

            val occupiedBooking = bookings.find { b ->
                b.stationId == station.id && (
                    b.bookingStatus == "APPROVED" ||
                    b.bookingStatus == "PENDING"
                )
            }
            val isAvailable = occupiedBooking == null
            val isSelected = selectedStation?.id == station.id

            Box(
                modifier = Modifier
                    .offset(
                        x = (sX / LocalContext.current.resources.displayMetrics.density).dp - 20.dp,
                        y = (sY / LocalContext.current.resources.displayMetrics.density).dp - 20.dp
                    )
                    .size(40.dp)
                    .clickable { onSelectStation(station) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 36.dp else 24.dp)
                        .background(
                            color = if (isAvailable) Color(0xFF1955A5).copy(alpha = 0.25f) else Color(0xFFFF5252).copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                )
                
                Surface(
                    shape = CircleShape,
                    color = if (isAvailable) Color(0xFF1955A5) else Color(0xFFFF5252),
                    modifier = Modifier.size(16.dp),
                    border = BorderStroke(2.dp, Color.White)
                ) {}
            }
        }

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp, start = 16.dp, end = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
            ),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Safe Map Mode",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Running in Safe Offline Map Mode",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
