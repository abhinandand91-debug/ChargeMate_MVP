@Composable
fun HostHomeScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToAddStation: () -> Unit,
    onNavigateToStationList: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()

    val myStations = remember(stations) {
        stations.filter { 
            it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") 
        }
    }
    
    val myBookings = remember(bookings, myStations) {
        val myStationIds = myStations.map { it.id }.toSet()
        bookings.filter { it.stationId in myStationIds }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F2650))
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Host Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Manage your stations & earnings",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    
                    androidx.compose.material3.IconButton(
                        onClick = onBackToRoleSelection,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("host_logout_button")
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        color = Color(0xFF0F2650),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
            ) {
                // Background curve for top section
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (-60).dp)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Stats Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Stations", color = Color(0xFF6C727F), style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${myStations.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                        }
                        
                        Box(modifier = Modifier.width(1.dp).height(50.dp).background(Color(0xFFE2E8F0)))
                        
                        val totalEarnings = myBookings.filter { it.bookingStatus == "COMPLETED" }.sumOf { it.totalAmount }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Earnings", color = Color(0xFF6C727F), style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${getCurrencySymbol()}${String.format("%.2f", totalEarnings)}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                    }
                }

                // Quick Actions
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650), modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f).clickable { onNavigateToAddStation() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(48.dp).background(Color(0xFFE0E7FF), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.AddLocation, contentDescription = null, tint = Color(0xFF4338CA))
                            }
                            Text("Add Station", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f).clickable { onNavigateToStationList() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(48.dp).background(Color(0xFFDCFCE7), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.EvStation, contentDescription = null, tint = Color(0xFF15803D))
                            }
                            Text("My Stations", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                        }
                    }
                }

                // Recent Bookings
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Driver Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                }
                
                if (myBookings.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.EventNote, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                            Text("No recent activity.", color = Color.Gray, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    myBookings.reversed().take(5).forEach { req ->
                        val stat = myStations.find { it.id == req.stationId }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp).background(Color(0xFFF1F5F9), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.ElectricCar, contentDescription = null, tint = Color(0xFF64748B))
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stat?.stationName ?: "Unknown Station", fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                    Text(req.bookingStatus, style = MaterialTheme.typography.bodySmall, color = if (req.bookingStatus == "COMPLETED") Color(0xFF10B981) else Color(0xFFF59E0B), fontWeight = FontWeight.SemiBold)
                                }
                                Text("${getCurrencySymbol()}${String.format("%.2f", req.totalAmount)}", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                            }
                        }
                    }
                }
            }
        }
    }
}
