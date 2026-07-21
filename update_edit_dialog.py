import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_dialog = """    // Dialog for Edit
    selectedStationForEdit?.let { station ->
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        var editedPrice by remember { mutableStateOf(station.pricePerKwh.toString()) }
        var editedName by remember { mutableStateOf(station.stationName) }
        var isEditing by remember { mutableStateOf(false) }
        
        AlertDialog(
            onDismissRequest = { selectedStationForEdit = null },
            title = { Text("Edit Station Details", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Station Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = editedPrice,
                        onValueChange = { editedPrice = it },
                        label = { Text("Price per kWh (${getCurrencySymbol()})") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newPrice = editedPrice.toDoubleOrNull() ?: station.pricePerKwh
                        isEditing = true
                        coroutineScope.launch {
                            viewModel.activeRepository.updatePricePerKwh(station.id, newPrice)
                            viewModel.activeRepository.updateStationDetails(
                                stationId = station.id,
                                name = editedName,
                                address = station.address,
                                pricePerKwh = newPrice,
                                chargerType = station.chargerType,
                                powerKw = station.powerKw,
                                imageUrl = station.imageUrl,
                                latitude = station.latitude,
                                longitude = station.longitude
                            )
                            selectedStationForEdit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedStationForEdit = null }) {
                    Text("Cancel")
                }
            }
        )
    }"""

new_dialog = """    // Dialog for Edit
    selectedStationForEdit?.let { station ->
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        var editedPrice by remember { mutableStateOf(station.pricePerKwh.toString()) }
        var editedName by remember { mutableStateOf(station.stationName) }
        var editedAddress by remember { mutableStateOf(station.address) }
        var editedLat by remember { mutableStateOf(station.latitude.toString()) }
        var editedLng by remember { mutableStateOf(station.longitude.toString()) }
        var editedChargerType by remember { mutableStateOf(station.chargerType) }
        var editedPowerKw by remember { mutableStateOf(station.powerKw.toString()) }
        var editedImageUrl by remember { mutableStateOf(station.imageUrl ?: "") }
        var isEditing by remember { mutableStateOf(false) }
        var showReview by remember { mutableStateOf(false) }
        
        if (showReview) {
            AlertDialog(
                onDismissRequest = { selectedStationForEdit = null },
                title = { Text("Published to Review", fontWeight = FontWeight.Bold, color = Color(0xFF10B981)) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CheckCircleOutline, contentDescription = "Success", tint = Color(0xFF10B981), modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("Your changes have been submitted.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        Text("We'll verify the updated details within 48 hours.", color = Color.Gray, textAlign = TextAlign.Center)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { selectedStationForEdit = null },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Close")
                    }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { selectedStationForEdit = null },
                title = { Text("Edit Station Details", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = editedName,
                            onValueChange = { editedName = it },
                            label = { Text("Station Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = editedAddress,
                            onValueChange = { editedAddress = it },
                            label = { Text("Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.OutlinedTextField(
                                value = editedLat,
                                onValueChange = { editedLat = it },
                                label = { Text("Latitude") },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = editedLng,
                                onValueChange = { editedLng = it },
                                label = { Text("Longitude") },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        androidx.compose.material3.OutlinedTextField(
                            value = editedPrice,
                            onValueChange = { editedPrice = it },
                            label = { Text("Price per kWh (${getCurrencySymbol()})") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = editedChargerType,
                            onValueChange = { editedChargerType = it },
                            label = { Text("Charger Type (e.g. Type 2, AC)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = editedPowerKw,
                            onValueChange = { editedPowerKw = it },
                            label = { Text("Power Rating (kW)") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = editedImageUrl,
                            onValueChange = { editedImageUrl = it },
                            label = { Text("Image URL (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (isEditing) return@Button
                            
                            val newPrice = editedPrice.toDoubleOrNull() ?: station.pricePerKwh
                            val newLat = editedLat.toDoubleOrNull() ?: station.latitude
                            val newLng = editedLng.toDoubleOrNull() ?: station.longitude
                            val newPower = editedPowerKw.toDoubleOrNull() ?: station.powerKw
                            val finalImageUrl = if (editedImageUrl.isNotBlank()) editedImageUrl else station.imageUrl
                            
                            isEditing = true
                            coroutineScope.launch {
                                viewModel.activeRepository.updatePricePerKwh(station.id, newPrice)
                                viewModel.activeRepository.updateStationDetails(
                                    stationId = station.id,
                                    name = editedName,
                                    address = editedAddress,
                                    pricePerKwh = newPrice,
                                    chargerType = editedChargerType,
                                    powerKw = newPower,
                                    imageUrl = finalImageUrl,
                                    latitude = newLat,
                                    longitude = newLng
                                )
                                showReview = true
                                isEditing = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        enabled = !isEditing
                    ) {
                        Text(if (isEditing) "Saving..." else "Submit for Review")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedStationForEdit = null }, enabled = !isEditing) {
                        Text("Cancel")
                    }
                }
            )
        }
    }"""

if old_dialog in content:
    content = content.replace(old_dialog, new_dialog)
    with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
        f.write(content)
    print("Patched successfully.")
else:
    print("Old dialog not found.")
