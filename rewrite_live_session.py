with open('app/src/main/java/com/example/ui/screens/chargemate/HostLiveSessionScreen.kt', 'r') as f:
    pass

new_content = """package com.example.ui.screens.chargemate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.ChargeMateViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostLiveSessionScreen(
    viewModel: ChargeMateViewModel,
    onBack: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    val bookings by viewModel.bookings.collectAsState()
    val stations by viewModel.stations.collectAsState()
    
    val myStations = stations.filter { it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") }
    val myStationIds = myStations.map { it.id }.toSet()

    // Find if there's any active booking (APPROVED status means charging is active)
    val activeBooking = bookings.find { myStationIds.contains(it.stationId) && it.bookingStatus == "APPROVED" }
    
    // Find today's completed sessions
    val todaysSessions = bookings.filter { myStationIds.contains(it.stationId) && it.bookingStatus == "COMPLETED" }

    var showStopDialog by rememberSaveable { mutableStateOf(false) }
    var showReportSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Session", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F2650))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8FAFC))
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                if (activeBooking != null) {
                    // Active Session Card
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFE0F2FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.EvStation, contentDescription = null, tint = Color(0xFF0284C7))
                                    }
                                    Column {
                                        Text("Charging in progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                                        Text("Driver: ${activeBooking.driverId.take(8)}...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF64748B))
                                    }
                                }
                                // Pulsing dot indicator
                                Surface(
                                    color = Color(0xFF10B981).copy(alpha = 0.1f),
                                    contentColor = Color(0xFF10B981),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(8.dp).background(Color(0xFF10B981), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("LIVE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Metrics
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                LiveMetric(label = "Energy Delivered", value = String.format("%.1f", activeBooking.selectedKwh * 0.4), unit = "kWh")
                                LiveMetric(label = "Current Power", value = "7.2", unit = "kW")
                                LiveMetric(label = "Cost accrued", value = "₹${String.format("%.0f", activeBooking.totalAmount * 0.4)}", unit = "")
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))
                            
                            // Actions
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showStopDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.5f))
                                ) {
                                    Text("Stop Session", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                
                                Text(
                                    "Report an Issue",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.clickable { showReportSheet = true }.padding(8.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Empty State
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .background(Color.White, RoundedCornerShape(20.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(48.dp))
                            Text("No active session", style = MaterialTheme.typography.titleMedium, color = Color(0xFF0F2650), fontWeight = FontWeight.Bold)
                            Text("Your charger is available and ready.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF64748B))
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Today's Sessions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
            }
            
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (todaysSessions.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No completed sessions today", color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            todaysSessions.forEachIndexed { index, session ->
                                SessionHistoryRow(
                                    name = "Driver: ${session.driverId.take(5)}", 
                                    duration = "Completed", 
                                    kwh = "${String.format("%.1f", session.selectedKwh)} kWh", 
                                    amount = "₹${String.format("%.0f", session.totalAmount)}"
                                )
                                if (index < todaysSessions.size - 1) {
                                    HorizontalDivider(color = Color(0xFFF1F5F9))
                                }
                            }
                        }
                        
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToHistory() }
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("View all history", style = MaterialTheme.typography.labelLarge, color = Color(0xFF1955A5), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showStopDialog) {
        val activeB = activeBooking
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("Stop charging session?") },
            text = { Text("This will immediately terminate the session and finalize the bill. Do you want to proceed?") },
            confirmButton = {
                Button(
                    onClick = {
                        showStopDialog = false
                        if (activeB != null) {
                            viewModel.completeBooking(activeB.id)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Stop Session")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text("Cancel", color = Color(0xFF0F2650))
                }
            }
        )
    }

    if (showReportSheet) {
        ModalBottomSheet(onDismissRequest = { showReportSheet = false }) {
            Column(modifier = Modifier.padding(24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Report an Issue", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                Text("What problem are you experiencing?", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF64748B))
                Spacer(modifier = Modifier.height(8.dp))
                
                val issues = listOf("Driver No-Show", "Hardware Fault", "Payment Issue", "Other")
                issues.forEach { issue ->
                    OutlinedButton(
                        onClick = { showReportSheet = false },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(issue, color = Color(0xFF0F2650))
                    }
                }
            }
        }
    }
}

@Composable
fun LiveMetric(label: String, value: String, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF0F2650)
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
fun SessionHistoryRow(name: String, duration: String, kwh: String, amount: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
            ) {
                Text(name.take(1), style = MaterialTheme.typography.titleSmall, color = Color(0xFF64748B))
            }
            Column {
                Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F2650))
                Text(duration, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(amount, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
            Text(kwh, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
        }
    }
}
"""
with open('app/src/main/java/com/example/ui/screens/chargemate/HostLiveSessionScreen.kt', 'w') as f:
    f.write(new_content)
