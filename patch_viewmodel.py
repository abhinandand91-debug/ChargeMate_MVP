import re

with open('app/src/main/java/com/example/ui/viewmodel/ChargeMateViewModel.kt', 'r') as f:
    content = f.read()

old_func = """    fun addStation(
        name: String,
        address: String,
        pricePerKwh: Double,
        chargerType: String = "Type 2",
        powerKw: Double = 11.0,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        imageUrl: String? = null,
        onResult: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            activeRepository.registerNewChargingStation(
                hostId = _hostId.value,
                stationName = name,
                address = address,
                pricePerKwh = pricePerKwh,
                isAvailable = true,
                chargerType = chargerType,
                powerKw = powerKw,
                latitude = latitude,
                longitude = longitude,
                imageUrl = imageUrl
            )
            onResult?.invoke()
        }
    }"""
    
new_func = """    fun addStation(
        name: String,
        address: String,
        pricePerKwh: Double,
        chargerType: String = "Type 2",
        powerKw: Double = 11.0,
        latitude: Double = 18.5204,
        longitude: Double = 73.8567,
        imageUrl: String? = null,
        onResult: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val station = activeRepository.registerNewChargingStation(
                hostId = _hostId.value,
                stationName = name,
                address = address,
                pricePerKwh = pricePerKwh,
                isAvailable = true,
                chargerType = chargerType,
                powerKw = powerKw,
                latitude = latitude,
                longitude = longitude,
                imageUrl = imageUrl
            )
            onResult?.invoke(station.id)
        }
    }"""

content = content.replace(old_func, new_func)
with open('app/src/main/java/com/example/ui/viewmodel/ChargeMateViewModel.kt', 'w') as f:
    f.write(content)
print("Patched ViewModel")
