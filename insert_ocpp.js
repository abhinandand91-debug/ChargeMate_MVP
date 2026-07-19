const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'utf8');

if (!code.includes('import com.example.data.ocpp.OcppConnectionStatus')) {
    code = code.replace('import androidx.compose.ui.zIndex', 'import androidx.compose.ui.zIndex\nimport com.example.data.ocpp.OcppConnectionStatus');
}

// Inside StationPlugControlScreen:
let searchStr = `    val targetKwhLimit by viewModel.plugChargingTargetKwh.collectAsState()`;
let replacement = `    val targetKwhLimit by viewModel.plugChargingTargetKwh.collectAsState()
    val ocppStatus by viewModel.ocppManager.connectionStatus.collectAsState()
    val ocppLastMessage by viewModel.ocppManager.lastOcppMessage.collectAsState()`;
code = code.replace(searchStr, replacement);

// And we can render a diagnostic card right before the "Target Energy Limit" section.
let searchStr2 = `            // TARGET ENERGY SLIDER
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),`;
let replacement2 = `            // OCPP 2.0.1 DIAGNOSTICS CARD
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SettingsEthernet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "OCPP 2.0.1 Protocol",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (ocppStatus == OcppConnectionStatus.CONNECTED) Color(0xFF00C49F).copy(alpha = 0.2f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                    shape = CircleShape
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = ocppStatus.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ocppStatus == OcppConnectionStatus.CONNECTED) Color(0xFF00C49F) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "CSMS Message Trace:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ocppLastMessage ?: "Waiting for events...",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // TARGET ENERGY SLIDER
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),`;

code = code.replace(searchStr2, replacement2);

fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', code);
