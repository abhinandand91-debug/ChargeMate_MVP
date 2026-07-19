package com.example.ui.screens.chargemate

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostLiveSessionScreen(
    onNavigateBack: () -> Unit
) {
    var isSessionActive by remember { mutableStateOf(true) }
    var showStopDialog by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }

    // Mock Live Data
    var elapsedSeconds by remember { mutableIntStateOf(3452) } // 57m 32s
    var kwhDrawn by remember { mutableFloatStateOf(14.2f) }
    val costPerKwh = 18.5f
    
    LaunchedEffect(isSessionActive) {
        while (isSessionActive) {
            delay(1000)
            elapsedSeconds++
            kwhDrawn += 0.005f
        }
    }

    val elapsedMinutes = elapsedSeconds / 60
    val elapsedRemainderSeconds = elapsedSeconds % 60
    val timeString = String.format("%02d:%02d", elapsedMinutes, elapsedRemainderSeconds)
    val totalCost = kwhDrawn * costPerKwh

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Session", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAFC),
                    titleContentColor = Color(0xFF0F2650),
                    navigationIconContentColor = Color(0xFF0F2650)
                )
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (isSessionActive) {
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
                        // Header: Driver Info & Status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE2E8F0)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF64748B))
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Rahul S.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                                        Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                                    }
                                    Text("Tata Nexon EV", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                                }
                            }
                            
                            // Pulsing Charging Status
                            val infiniteTransition = rememberInfiniteTransition()
                            val alpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                )
                            )
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFD1FAE5))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981).copy(alpha = alpha))
                                )
                                Text("Charging", style = MaterialTheme.typography.labelMedium, color = Color(0xFF065F46), fontWeight = FontWeight.Bold)
                            }
                        }

                        Divider(color = Color(0xFFF1F5F9))

                        // Big Numbers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LiveMetric(label = "Energy Drawn", value = String.format("%.2f", kwhDrawn), unit = "kWh")
                            LiveMetric(label = "Elapsed", value = timeString, unit = "")
                            LiveMetric(label = "Est. Earnings", value = String.format("₹%.0f", totalCost), unit = "")
                        }
                        
                        Divider(color = Color(0xFFF1F5F9))

                        // Secondary Row: Location
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Charger", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.EvStation, contentDescription = null, tint = Color(0xFF0F2650), modifier = Modifier.size(14.dp))
                                    Text("Home AC 7kW", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color(0xFF0F2650))
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Started", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("11:23 AM", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color(0xFF0F2650))
                            }
                        }
                    }
                }
                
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

            Spacer(modifier = Modifier.height(8.dp))
            
            // Today's Sessions List
            Text("Today's Sessions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
            
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SessionHistoryRow(name = "Amit P.", duration = "1h 15m", kwh = "8.4 kWh", amount = "₹155")
                    Divider(color = Color(0xFFF1F5F9))
                    SessionHistoryRow(name = "Priya D.", duration = "45m", kwh = "5.1 kWh", amount = "₹94")
                    Divider(color = Color(0xFFF1F5F9))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("View all history", style = MaterialTheme.typography.labelLarge, color = Color(0xFF1955A5), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("Stop charging session?") },
            text = { Text("This will immediately terminate the session and finalize the bill. Do you want to proceed?") },
            confirmButton = {
                Button(
                    onClick = {
                        showStopDialog = false
                        isSessionActive = false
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
