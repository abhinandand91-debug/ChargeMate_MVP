import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_edit_state = """    // Dialog for Edit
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
        var showReview by remember { mutableStateOf(false) }"""

new_edit_state = """    // Dialog for Edit
    selectedStationForEdit?.let { station ->
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        var editedPrice by remember { mutableStateOf(station.pricePerKwh.toString()) }
        var editedName by remember { mutableStateOf(station.stationName) }
        var editedAddress by remember { mutableStateOf(station.address) }
        var editedLat by remember { mutableStateOf(station.latitude.toString()) }
        var editedLng by remember { mutableStateOf(station.longitude.toString()) }
        var editedChargerType by remember { mutableStateOf(station.chargerType) }
        var editedPowerKw by remember { mutableStateOf(station.powerKw.toString()) }
        
        var editedPhotos by remember { mutableStateOf(listOf(station.imageUrl ?: "", "", "", "")) }
        val galleryLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
        ) { uri: android.net.Uri? ->
            if (uri != null) {
                val emptyIndex = editedPhotos.indexOfFirst { it.isEmpty() }
                if (emptyIndex != -1) {
                    val newPhotos = editedPhotos.toMutableList()
                    newPhotos[emptyIndex] = uri.toString()
                    editedPhotos = newPhotos
                } else {
                    val newPhotos = editedPhotos.toMutableList()
                    newPhotos[0] = uri.toString()
                    editedPhotos = newPhotos
                }
            }
        }
        
        var isEditing by remember { mutableStateOf(false) }
        var showReview by remember { mutableStateOf(false) }"""

old_edit_ui = """                        androidx.compose.material3.OutlinedTextField(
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
                },"""

new_edit_ui = """                        androidx.compose.material3.OutlinedTextField(
                            value = editedPowerKw,
                            onValueChange = { editedPowerKw = it },
                            label = { Text("Power Rating (kW)") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Text("Station Photos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                PhotoUploadSlot(photoUrl = editedPhotos[0], label = "Close-up", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = editedPhotos.toMutableList(); p[0] = ""; editedPhotos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                                PhotoUploadSlot(photoUrl = editedPhotos[1], label = "Parking Spot", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = editedPhotos.toMutableList(); p[1] = ""; editedPhotos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                PhotoUploadSlot(photoUrl = editedPhotos[2], label = "Access Point", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = editedPhotos.toMutableList(); p[2] = ""; editedPhotos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                                PhotoUploadSlot(photoUrl = editedPhotos[3], label = "Optional", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = editedPhotos.toMutableList(); p[3] = ""; editedPhotos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                },"""
                
old_edit_save = """                            val newLat = editedLat.toDoubleOrNull() ?: station.latitude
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
                            }"""

new_edit_save = """                            val newLat = editedLat.toDoubleOrNull() ?: station.latitude
                            val newLng = editedLng.toDoubleOrNull() ?: station.longitude
                            val newPower = editedPowerKw.toDoubleOrNull() ?: station.powerKw
                            val finalImageUrl = editedPhotos.firstOrNull { it.isNotBlank() } ?: station.imageUrl
                            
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
                            }"""

if old_edit_state in content:
    content = content.replace(old_edit_state, new_edit_state)
    content = content.replace(old_edit_ui, new_edit_ui)
    content = content.replace(old_edit_save, new_edit_save)
    with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
        f.write(content)
    print("Patched Edit dialog successfully")
else:
    print("Could not find old_edit_state")
