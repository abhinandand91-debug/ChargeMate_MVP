import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_edit = """                        // Using viewModel scope via function call
                        viewModel.activeRepository.updatePricePerKwh(station.id, newPrice)
                        // Note: The repository currently doesn't have an updateName method, 
                        // but let's see if we can do updateStationDetails
                        viewModel.activeRepository.updateStationDetails(station.id, editedName, newPrice)"""

new_edit = """                        viewModel.activeRepository.updatePricePerKwh(station.id, newPrice)
                        viewModel.activeRepository.updateStationDetails(
                            stationId = station.id,
                            name = editedName,
                            address = station.address,
                            pricePerKwh = newPrice,
                            chargerType = station.chargerType,
                            powerKw = station.powerKw,
                            imageUrl = station.imageUrl
                        )"""
content = content.replace(old_edit, new_edit)
with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
print("Patched Edit")
