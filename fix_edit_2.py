import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_click = """                        androidx.compose.runtime.rememberCoroutineScope { kotlin.coroutines.EmptyCoroutineContext } // We can't use this directly, need scope
                        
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

new_click = """                        coroutineScope.launch {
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
print("Fixed edit dialog 2")
