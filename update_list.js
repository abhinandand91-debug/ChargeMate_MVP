const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

// Add expandedStationId state
code = code.replace(/    var isMapView by remember \{ mutableStateOf\(true\) \}/, '    var isMapView by remember { mutableStateOf(true) }\n    var expandedStationId by remember { mutableStateOf<String?>(null) }');

// Update list rendering
code = code.replace(/                items\(filteredStations\) \{ station ->[\s\S]*?\}\n                \}/, `                items(filteredStations) { station ->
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
                }`);

fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', code);
