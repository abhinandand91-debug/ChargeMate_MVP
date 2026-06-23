package com.example.ui.screens.host

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MainViewModel

@Composable
fun HostAddStationScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSubmitSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var pricePerKwh by remember { mutableStateOf("0.35") }
    var maxPowerKw by remember { mutableStateOf("11.0") }
    var connectorType by remember { mutableStateOf("NACS") }
    var description by remember { mutableStateOf("") }
    var isResidential by remember { mutableStateOf(true) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
    ) {
        // App header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("add_station_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "List My EV Charger",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Charger Spot Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Charger Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Spot Name (e.g. Sunnyvale Green Driveway Charge)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_name_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Charger Address
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Street Address") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_address_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Type segmented toggle
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Spot Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Residential
                    Button(
                        onClick = { isResidential = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isResidential) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            contentColor = if (isResidential) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Driveway / Home", fontWeight = FontWeight.Bold)
                    }

                    // Commercial
                    Button(
                        onClick = { isResidential = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isResidential) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            contentColor = if (!isResidential) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Commercial Hub", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Specs Row (Price and Output in Parallel columns)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Price OutlinedTextField
                OutlinedTextField(
                    value = pricePerKwh,
                    onValueChange = { pricePerKwh = it },
                    label = { Text("Price ($/kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("station_price_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Power OutlinedTextField
                OutlinedTextField(
                    value = maxPowerKw,
                    onValueChange = { maxPowerKw = it },
                    label = { Text("Max Output (kW)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("station_power_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            // Plug Selector drop list / simple buttons representing connectors
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Connector Typology",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("NACS", "CCS2", "Type 2").forEach { plug ->
                        val isSelected = connectorType == plug
                        val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        val tc = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        val borderMod = if (isSelected) Modifier.background(bg, RoundedCornerShape(10.dp)) else Modifier

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .background(bg, RoundedCornerShape(10.dp))
                                .testTag("plug_option_$plug")
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { connectorType = plug },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = plug, fontWeight = FontWeight.Bold, color = tc, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Description OutlinedTextField
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description & Instructions (Wi-Fi, parking rules)") },
                placeholder = { Text("Provide entry instructions, whether shadows / seats are open to drivers, Wi-Fi keys, etc.") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("station_desc_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Main Submit Button
            Button(
                onClick = {
                    if (name.isNotBlank() && address.isNotBlank()) {
                        viewModel.registerNewChargingStation(
                            name = name,
                            address = address,
                            powerKw = maxPowerKw.toDoubleOrNull() ?: 11.0,
                            priceKwh = pricePerKwh.toDoubleOrNull() ?: 0.35,
                            connector = connectorType,
                            details = if (description.isBlank()) "Standard listing spot with reliable EV charging connectivity." else description
                        )
                        onSubmitSuccess()
                    }
                },
                enabled = name.isNotBlank() && address.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_station_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Upload Spot")
                    Text(
                        text = "Publish Charger Listing",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
