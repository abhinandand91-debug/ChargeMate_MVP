const fs = require('fs');

let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

// The original file from line 150 to the end of the function (before @Composable StationListCard)
let originalPart = `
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
                onNavigateToScanner = null,
                onNavigateToList = null,
                initialSelectedStationId = mapInitialStationId
            )
        } else {
            // LIST VIEW
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 175.dp, start = 16.dp, end = 16.dp), // offset for top bar
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(filteredStations) { station ->
                    val isExpanded = expandedStationId == station.id
                    val occupiedBooking = bookings.find { b ->
                        b.stationId == station.id && (b.bookingStatus == "APPROVED" || b.bookingStatus == "PENDING")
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
                        onNavigate = { viewModel.startTrip(station.id); mapInitialStationId = station.id; isMapView = true },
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
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.Black)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Search EV Chargers nearby...",
                        color = Color.Gray,
                        modifier = Modifier.weight(1f)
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
`;

// Replace from `Box(modifier = Modifier.fillMaxSize()) {` to the `}` before `@Composable\nfun StationListCard`
let start = code.indexOf('    Box(modifier = Modifier.fillMaxSize()) {');
let end = code.indexOf('@Composable\nfun StationListCard');
if (start !== -1 && end !== -1) {
    code = code.substring(0, start) + originalPart + '\n' + code.substring(end);
    fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', code);
    console.log("Restored successfully");
} else {
    console.log("Could not find start or end bounds.");
}

