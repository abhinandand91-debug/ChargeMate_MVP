package com.example.ui.screens.chargemate

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton

import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.model.chargemate.ChargingStation
import com.example.ui.viewmodel.ChargeMateViewModel

enum class DriverTab(val title: String, val icon: ImageVector) {
    Map("Map", Icons.Default.LocationOn),
    Scan("Scan", Icons.Default.QrCodeScanner),
    Sessions("Sessions", Icons.Default.Bolt),
    Wallet("Wallet", Icons.Default.AccountBalanceWallet),
    Profile("Profile", Icons.Default.Person)
}

@Composable
fun DriverDashboardScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToScanner: () -> Unit,
    onNavigateToStationDetails: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToMyVehicles: () -> Unit,
    onNavigateToChargingHistory: () -> Unit,
    onLogout: () -> Unit
) {
    var currentTab by remember { mutableStateOf(DriverTab.Map) }
    var showProfilesManagerGlobal by remember { mutableStateOf(false) }
    
    if (showProfilesManagerGlobal) {
        EVProfilesManagerDialog(
            viewModel = viewModel,
            onDismiss = { showProfilesManagerGlobal = false }
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = Color.White
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val currentUser by viewModel.currentUser.collectAsState()
                    val driverWalletBalance by viewModel.driverWalletBalance.collectAsState()
                    // Drawer Header
                    Column(modifier = Modifier.padding(24.dp).padding(top = 24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(56.dp).background(Color(0xFF0F2650), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val initial = currentUser?.name?.firstOrNull()?.uppercase() ?: "U"
                                Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            val dispName = currentUser?.name ?: "User"
                            Text(dispName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(String.format("₹ %.2f", driverWalletBalance ?: 0.0), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        Text("Current Balance", style = MaterialTheme.typography.labelMedium, color = Color.Black)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Drawer Items
                    val items = listOf(
                        "Favorites" to Icons.Default.FavoriteBorder,
                        "My Vehicles" to Icons.Default.DirectionsCar,
                        "Charging History" to Icons.Default.History,
                        "Support" to Icons.Default.ChatBubbleOutline,
                        "Call Us" to Icons.Default.Phone
                    )
                    
                    items.forEach { (title, icon) ->
                        NavigationDrawerItem(
                            icon = { Icon(icon, contentDescription = null, tint = Color.White) },
                            label = { Text(title, color = Color.White) },
                            selected = false,
                            onClick = { 
                                coroutineScope.launch { drawerState.close() } 
                                when (title) {
                                    "Favorites" -> onNavigateToFavorites()
                                    "My Vehicles" -> onNavigateToMyVehicles()
                                    "Charging History" -> onNavigateToChargingHistory()
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).height(48.dp),
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color(0xFF1955A5))
                        )
                    }
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    com.example.ui.components.PlugsPointLogo(modifier = Modifier.padding(bottom = 24.dp).height(120.dp))
                }
            }
        }
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    DriverTab.values().forEach { tab ->
                        NavigationBarItem(
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(tab.title, fontWeight = FontWeight.Medium, fontSize = 10.sp) },
                            selected = currentTab == tab,
                            onClick = {
                                if (tab == DriverTab.Scan) {
                                    onNavigateToScanner()
                                } else {
                                    currentTab = tab
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1955A5),
                                selectedTextColor = Color(0xFF1955A5),
                                unselectedIconColor = Color(0xFF6C727F),
                                unselectedTextColor = Color(0xFF6C727F),
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize().background(Color.White)) {
                when (currentTab) {
                    DriverTab.Map -> DriverMapListTab(
                        viewModel, 
                        onNavigateToStationDetails,
                        onNavigateToScanner,
                        onOpenDrawer = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                    DriverTab.Sessions -> DriverActiveSessionsTab(viewModel)
                    DriverTab.Wallet -> DriverWalletTab(viewModel)
                    DriverTab.Profile -> DriverProfileTab(viewModel, onLogout, onManageVehicles = { showProfilesManagerGlobal = true }, onNavigateToFavorites = onNavigateToFavorites, onNavigateToWallet = { currentTab = DriverTab.Wallet })
                    else -> {}
                }
            }
        }
    }
}


@Composable
fun DriverMapListTab(
    viewModel: ChargeMateViewModel,
    onNavigateToStationDetails: (String) -> Unit,
    onNavigateToScanner: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    
    var isMapView by remember { mutableStateOf(true) }
    var expandedStationId by remember { mutableStateOf<String?>(null) }
    var mapInitialStationId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    
    val showOnlyCompatible by viewModel.showOnlyCompatible.collectAsState()
    val carryingOwnCharger by viewModel.carryingOwnCharger.collectAsState()
    val selectedEvProfile by viewModel.selectedEvProfile.collectAsState()
    val evProfiles by viewModel.evProfiles.collectAsState()
    var showFilterDialog by remember { mutableStateOf(false) }
    var showProfilesManager by remember { mutableStateOf(false) }

    
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val stationIntents by viewModel.stationIntents.collectAsState()
    val context = LocalContext.current
    val currentDriverId by viewModel.driverId.collectAsState()
    
    val filteredStations = remember(stations, showOnlyCompatible, selectedEvProfile, carryingOwnCharger, searchQuery) {
        val currentProfile = selectedEvProfile
        val compat = if (showOnlyCompatible && currentProfile != null) {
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
        
        if (searchQuery.isNotBlank()) {
            compat.filter {
                it.stationName.contains(searchQuery, ignoreCase = true) || 
                it.address.contains(searchQuery, ignoreCase = true)
            }
        } else {
            compat
        }
    }
    

    Box(modifier = Modifier.fillMaxSize()) {
        // CONTENT
        if (isMapView) {
            // Placeholder for the Map - ideally we use GoogleMap here.
            // Since StationMapScreen has a ton of specific things, we can just call it 
            // and pass down an empty 'onBack' and let it overlay. 
            // But let's build a simpler map if possible, or use the existing StationMapScreen.
            StationMapScreen(
                viewModel = viewModel,
                onSelectStation = onNavigateToStationDetails,
                onBack = {},
                onNavigateToScanner = onNavigateToScanner,
                onNavigateToList = null,
                initialSelectedStationId = mapInitialStationId
            )
        } else {
            // LIST VIEW
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 220.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(filteredStations) { station ->
                    val isExpanded = expandedStationId == station.id
                    val occupiedBooking = bookings.find { b ->
                        b.stationId == station.id && b.bookingStatus == "ACTIVE"
                    }
                    val intentsForThisStation = stationIntents[station.id] ?: emptySet()
                    
                    StationListCard(
                        station = station, 
                        isExpanded = isExpanded,
                        onToggleExpand = { expandedStationId = if (isExpanded) null else station.id },
                        isAvailable = occupiedBooking == null,
                        intentCount = intentsForThisStation.size,
                        hasMyIntent = intentsForThisStation.contains(currentDriverId),
                        onToggleIntent = { viewModel.toggleIntent(station.id) },
                        onNavigate = { 
                            val uri = android.net.Uri.parse("google.navigation:q=${station.latitude},${station.longitude}")
                            val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                            mapIntent.setPackage("com.google.android.apps.maps")
                            if (mapIntent.resolveActivity(context.packageManager) != null) {
                                context.startActivity(mapIntent)
                            } else {
                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${station.latitude},${station.longitude}")))
                            }
                        },
                        intentsForThisStation = intentsForThisStation,
                        currentDriverId = currentDriverId
                    )
                }
            }
        }
        
        // TOP OVERLAY (Search & Toggles)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isMapView) Color.Transparent else Color.White)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .statusBarsPadding()
        ) {
            // Search Bar
            Card(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.Black)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.Black, fontSize = 16.sp),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search EV Chargers nearby...",
                                    color = Color.Gray,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    )
                    
                    androidx.compose.material3.IconButton(onClick = { showFilterDialog = true }) {
                        Icon(Icons.Default.FilterAlt, contentDescription = "Filter", tint = Color.Black)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Toggle
            Row(
                modifier = Modifier
                    .background(Color(0xFFF2F4F7), RoundedCornerShape(8.dp))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            if (isMapView) Color.White else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { isMapView = true }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Map View", color = if (isMapView) Color(0xFF1955A5) else Color.Gray, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .background(
                            if (!isMapView) Color.White else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { isMapView = false }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("List View", color = if (!isMapView) Color(0xFF1955A5) else Color.Gray, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    
    if (showFilterDialog) {
        androidx.compose.material3.AlertDialog(
            containerColor = Color.White,
            titleContentColor = Color(0xFF0F2650),
            textContentColor = Color(0xFF0F2650),
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Stations", fontWeight = FontWeight.Bold) },
            text = {
                EVFilterControlPanel(
                    showOnlyCompatible = showOnlyCompatible,
                    carryingOwnCharger = carryingOwnCharger,
                    selectedProfile = selectedEvProfile,
                    profiles = evProfiles,
                    onToggleCompatible = { viewModel.setShowOnlyCompatible(it) },
                    onToggleCarryingOwnCharger = { viewModel.setCarryingOwnCharger(it) },
                    onSelectProfile = { viewModel.selectEvProfile(it) },
                    onManageProfiles = { 
                        showFilterDialog = false
                        showProfilesManager = true 
                    }
                )
            },
            confirmButton = {
                Button(onClick = { showFilterDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1955A5), contentColor = Color.White)) {
                    Text("Done")
                }
            }
        )
    }
    
    if (showProfilesManager) {
        EVProfilesManagerDialog(
            viewModel = viewModel,
            onDismiss = { showProfilesManager = false }
        )
    }
}

@Composable
fun StationListCard(
    station: ChargingStation,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isAvailable: Boolean,
    intentCount: Int,
    hasMyIntent: Boolean,
    onToggleIntent: () -> Unit,
    onNavigate: () -> Unit,
    intentsForThisStation: Set<String>,
    currentDriverId: String
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() }.testTag("station_card_${station.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                             else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.5.dp,
            if (isExpanded) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Charger Photo Thumbnail
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isAvailable) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (!station.imageUrl.isNullOrEmpty()) {
                        coil.compose.AsyncImage(
                            model = station.imageUrl,
                            contentDescription = "Station Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "EV Station Icon",
                            tint = if (isAvailable) MaterialTheme.colorScheme.primary else Color(0xFF6C727F),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.stationName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Type",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${station.chargerType} • ${station.powerKw} kW",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Badges
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Price Badge
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "₹${String.format("%.2f", station.pricePerKwh)}/kWh",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Availability Badge
                        Surface(
                            color = if (isAvailable) Color(0xFFD1FAE5) else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (isAvailable) Color(0xFF065F46) else MaterialTheme.colorScheme.onErrorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = if (isAvailable) Color(0xFF10B981) else Color(0xFFEF4444),
                                            shape = CircleShape
                                        )
                                )
                                Text(
                                    text = if (isAvailable) "Available" else "Occupied",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Expanded Area
            androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (intentCount == 1) "1 driver intends to charge" else "$intentCount drivers intend to charge",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onToggleIntent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasMyIntent) MaterialTheme.colorScheme.secondaryContainer 
                                                 else MaterialTheme.colorScheme.primary,
                                contentColor = if (hasMyIntent) MaterialTheme.colorScheme.onSecondaryContainer 
                                               else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            val btnIcon = if (hasMyIntent) Icons.Default.CheckCircle else Icons.Default.Bolt
                            val btnText = if (hasMyIntent) "Intent Shown ($intentCount)" else "Show Intent ($intentCount)"
                            Icon(btnIcon, contentDescription = btnText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(btnText, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        Button(
                            onClick = onNavigate,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = "Navigate", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Navigate", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (intentsForThisStation.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)),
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
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                tint = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isMe) "Driver: $driver (You)" else "Driver: $driver",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isMe) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (isMe) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriverProfileTab(viewModel: ChargeMateViewModel, onLogout: () -> Unit, onManageVehicles: () -> Unit, onNavigateToFavorites: () -> Unit, onNavigateToWallet: () -> Unit) {
    val context = LocalContext.current


    var showAboutUs by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showRefund by remember { mutableStateOf(false) }
    var showCancellation by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPersonalDetails by remember { mutableStateOf(false) }
    
    val currentUser by viewModel.currentUser.collectAsState()

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = Color.White,
            title = { Text("Charging History", fontWeight = FontWeight.Bold) },
            text = { Text("Your charging history will appear here.") },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Close") } }
        )
    }


    
    if (showAboutUs) {
        AlertDialog(onDismissRequest = { showAboutUs = false }, containerColor = Color.White, title = { Text("About Us", fontWeight = FontWeight.Bold) }, text = { Text("ChargeMate is your reliable companion for EV charging. We connect EV owners with a vast network of charging stations.") }, confirmButton = { TextButton(onClick = { showAboutUs = false }) { Text("Close") } })
    }
    if (showPrivacy) {
        AlertDialog(onDismissRequest = { showPrivacy = false }, containerColor = Color.White, title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) }, text = { Text("We value your privacy. Your data is encrypted and never shared without your explicit consent.") }, confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("Close") } })
    }
    if (showTerms) {
        AlertDialog(onDismissRequest = { showTerms = false }, containerColor = Color.White, title = { Text("Terms of Use", fontWeight = FontWeight.Bold) }, text = { Text("By using ChargeMate, you agree to our terms of service, promoting safe and responsible charging.") }, confirmButton = { TextButton(onClick = { showTerms = false }) { Text("Close") } })
    }
    if (showRefund) {
        AlertDialog(onDismissRequest = { showRefund = false }, containerColor = Color.White, title = { Text("Refund Policy", fontWeight = FontWeight.Bold) }, text = { Text("Refunds for failed charging sessions are processed automatically within 24-48 hours.") }, confirmButton = { TextButton(onClick = { showRefund = false }) { Text("Close") } })
    }
    if (showCancellation) {
        AlertDialog(onDismissRequest = { showCancellation = false }, containerColor = Color.White, title = { Text("Cancellation Policy", fontWeight = FontWeight.Bold) }, text = { Text("You can cancel a booked session up to 15 minutes before the scheduled time without any penalty.") }, confirmButton = { TextButton(onClick = { showCancellation = false }) { Text("Close") } })
    }

    Column(

        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .background(Color.White)
    ) {
        Text(
            text = "Profile",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F2650),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 16.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Account",
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F2650),
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        ProfileCard(
            items = listOf(
                ProfileItem("Personal Details", Icons.Default.PersonOutline, action = { showPersonalDetails = true })
            )
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Activity",
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F2650),
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        ProfileCard(
            items = listOf(
                ProfileItem("My Charging History", Icons.Default.History, action = { showHistory = true }),
                ProfileItem("Wallet", Icons.Default.AccountBalanceWallet, action = { onNavigateToWallet() }),
                ProfileItem("Favorites", Icons.Default.FavoriteBorder, action = { onNavigateToFavorites() }),
                ProfileItem("My Vehicles", Icons.Default.DirectionsCar, action = { onManageVehicles() }),
                ProfileItem("About Us", Icons.Default.Info, action = { showAboutUs = true }),
                ProfileItem("Privacy Policy", Icons.Default.Security, action = { showPrivacy = true }),
                ProfileItem("Terms of use", Icons.Default.Description, action = { showTerms = true }),
                ProfileItem("Refund Policy", Icons.Default.Receipt, action = { showRefund = true }),
                ProfileItem("Cancellation Policy", Icons.Default.Cancel, action = { showCancellation = true })
            )
        )

        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Actions",
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F2650),
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        ProfileCard(
            items = listOf(
                ProfileItem("Delete Account", Icons.Default.DeleteOutline, Color.Red, action = { android.widget.Toast.makeText(context, "Delete Account clicked", android.widget.Toast.LENGTH_SHORT).show() }),
                ProfileItem("Log Out", Icons.AutoMirrored.Filled.Logout, Color(0xFF0F2650), action = { showLogoutDialog = true })
            )
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "App Version: v2.8.0",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(24.dp))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    if (showPersonalDetails) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPersonalDetails = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Personal Details",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F2650)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                var name by remember { mutableStateOf(currentUser?.name ?: "") }
                var email by remember { mutableStateOf(currentUser?.email ?: "") }
                var code by remember { mutableStateOf("+91") }
                var phone by remember { mutableStateOf("9158028269") }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF001F4E),
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color(0xFF001F4E)
                    ),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF001F4E),
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color(0xFF001F4E)
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Code") },
                        modifier = Modifier.weight(0.3f),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = Color(0xFF001F4E)
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone No.") },
                        modifier = Modifier.weight(0.7f),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = Color(0xFF001F4E)
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Add Tax Details (Dashed Border)
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .drawBehind {
                            drawRoundRect(
                                color = Color(0xFF1955A5),
                                style = stroke,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
                            )
                        }
                        .clickable { /* Action for tax details */ },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF1955A5))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Tax Details", color = Color(0xFF1955A5), fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = { showPersonalDetails = false },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = Color(0xFF64748B))
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showPersonalDetails = false
                            // Save action here
                            viewModel.updateCurrentUser(name, email)
                            android.widget.Toast.makeText(context, "Details Saved", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1955A5))
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out of your account?") },
            containerColor = Color.White,
            confirmButton = {
                TextButton(onClick = { 
                    showLogoutDialog = false
                    onLogout() 
                }) {
                    Text("Yes", fontWeight = FontWeight.Bold, color = Color(0xFF1955A5))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("No", fontWeight = FontWeight.Bold, color = Color(0xFF1955A5))
                }
            }
        )
    }
}

data class ProfileItem(
    val title: String, 
    val icon: ImageVector, 
    val color: Color = Color(0xFF1955A5),
    val action: (() -> Unit)? = null
)

@Composable
fun ProfileCard(items: List<ProfileItem>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        border = borderStroke()
    ) {
        Column {
            items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { item.action?.invoke() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.icon, contentDescription = null, tint = item.color)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = item.title, modifier = Modifier.weight(1f), color = Color(0xFF0F2650))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                }
                if (index < items.size - 1) {
                    HorizontalDivider(color = Color(0xFFF0F0F0), thickness = 1.dp, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

@Composable
fun borderStroke() = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE0E0E0))

@Composable
fun DriverWalletTab(viewModel: ChargeMateViewModel) {
    var amountText by remember { mutableStateOf("") }
    var showTransactions by remember { mutableStateOf(false) }
    
    val balance by viewModel.driverWalletBalance.collectAsState()
    val transactions by viewModel.walletTransactions.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
    ) {
        Text(
            text = "Wallet",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F2650),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 24.dp)
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F4F7)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Current Balance", color = Color(0xFF0F2650))
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF0F2650))
                    }
                    Text("₹ ${balance.toInt()}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = { showTransactions = false },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!showTransactions) Color(0xFFD6DFEB) else Color.Transparent, 
                    contentColor = if (!showTransactions) Color(0xFF0F2650) else Color.Gray
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Add Money", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(
                onClick = { showTransactions = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (showTransactions) Color(0xFFD6DFEB) else Color.Transparent, 
                    contentColor = if (showTransactions) Color(0xFF0F2650) else Color.Gray
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Transactions", fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        if (showTransactions) {
            if (transactions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No transactions yet.", color = Color.Gray)
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(transactions.size) { index ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Text(
                                text = transactions[index],
                                modifier = Modifier.padding(16.dp),
                                color = Color(0xFF0F2650)
                            )
                        }
                    }
                }
            }
        } else {
            androidx.compose.foundation.text.KeyboardOptions
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                placeholder = { Text("Enter Amount") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1955A5),
                    unfocusedTextColor = Color(0xFF1955A5)
                )
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(100, 200, 500, 1000).forEach { amt ->
                    OutlinedButton(
                        onClick = { 
                            val currentAmt = amountText.toIntOrNull() ?: 0
                            amountText = (currentAmt + amt).toString() 
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, Color(0xFF1955A5))
                    ) {
                        Text("+ ₹$amt", color = Color(0xFF1955A5), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Button(
                onClick = { 
                    val amt = amountText.toFloatOrNull()
                    if (amt != null && amt > 0) {
                        viewModel.topUpWallet(amt.toDouble())
                        amountText = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1955A5), contentColor = Color.White),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Deposit Money", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
@Composable
fun DriverActiveSessionsTab(viewModel: ChargeMateViewModel) {
    val intents by viewModel.stationIntents.collectAsState()
    val driverId by viewModel.driverId.collectAsState()
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    
    val myIntents = intents.filter { it.value.contains(driverId) }
    
    Column(modifier = Modifier.fillMaxSize().padding(16.dp).statusBarsPadding()) {
        Text("Active Sessions & Intents", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
        Spacer(modifier = Modifier.height(16.dp))
        
        if (myIntents.isEmpty() && bookings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No active sessions or queues.", color = Color.Gray)
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(myIntents.toList()) { (stationId, queue) ->
                    val station = stations.find { it.id == stationId }
                    if (station != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F4F7)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(station.stationName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0F2650))
                                Text("Queue Position: ${queue.indexOf(driverId) + 1} of ${queue.size}", color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}
