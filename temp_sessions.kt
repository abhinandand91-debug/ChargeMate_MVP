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
