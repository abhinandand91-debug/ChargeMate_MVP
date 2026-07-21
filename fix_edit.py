import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_scope = """    // Dialog for Edit
    selectedStationForEdit?.let { station ->
        var editedPrice by remember { mutableStateOf(station.pricePerKwh.toString()) }
        var editedName by remember { mutableStateOf(station.stationName) }
        var isEditing by remember { mutableStateOf(false) }"""

new_scope = """    // Dialog for Edit
    selectedStationForEdit?.let { station ->
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        var editedPrice by remember { mutableStateOf(station.pricePerKwh.toString()) }
        var editedName by remember { mutableStateOf(station.stationName) }
        var isEditing by remember { mutableStateOf(false) }"""
content = content.replace(old_scope, new_scope)

old_click = """                        val newPrice = editedPrice.toDoubleOrNull() ?: station.pricePerKwh
                        isEditing = true
                        androidx.compose.runtime.rememberCoroutineScope { kotlin.coroutines.EmptyCoroutineContext } // We can't use this directly, need scope
                        
                        // Using viewModel scope via function call
                        viewModel.activeRepository.updatePricePerKwh(station.id, newPrice)
                        viewModel.activeRepository.updateStationDetails(
                            stationId = station.id,
                            name = editedName,
                            address = station.address,
                            pricePerKwh = newPrice,
                            chargerType = station.chargerType,
                            powerKw = station.powerKw,
                            imageUrl = station.imageUrl
                        )
                        
                        selectedStationForEdit = null"""

new_click = """                        val newPrice = editedPrice.toDoubleOrNull() ?: station.pricePerKwh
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
                        }"""
content = content.replace(old_click, new_click)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
print("Fixed edit dialog")
