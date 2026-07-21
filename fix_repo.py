import re

with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'r') as f:
    content = f.read()

old_clear_dummy = """    override fun clearAllData() {
        _stations.value = emptyList()
        _bookings.value = emptyList()
        customStations.clear()
        customBookings.clear()
        _evProfiles.value = emptyMap()
        _stationIntents.value = emptyMap()
        _walletBalances.value = emptyMap()
        _queues.value = emptyMap()
    }"""

new_clear_dummy = """    override fun clearAllData() {
        _stations.value = customStations.toList()
        _bookings.value = customBookings.toList()
        // Do not clear customStations or customBookings so they persist across logout
        _evProfiles.value = emptyMap()
        _stationIntents.value = emptyMap()
        _walletBalances.value = emptyMap()
        _queues.value = emptyMap()
    }"""
content = content.replace(old_clear_dummy, new_clear_dummy)
with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'w') as f:
    f.write(content)

with open('app/src/main/java/com/example/data/repository/ApiChargingRepository.kt', 'r') as f:
    content = f.read()

old_clear_api = """    override fun clearAllData() {
        android.util.Log.d("ApiChargingRepository", "clearAllData - clearing caches and session token")
        _stations.value = emptyList()
        _bookings.value = emptyList()
        _stationIntents.value = emptyMap()
        authToken = ""
    }"""

new_clear_api = """    override fun clearAllData() {
        android.util.Log.d("ApiChargingRepository", "clearAllData - clearing caches and session token")
        // Keep fallback stations across logouts for testing
        val fallbacks = _stations.value.filter { it.id.startsWith("station_api_fallback_") || it.id.startsWith("station_") }
        _stations.value = fallbacks
        _bookings.value = _bookings.value.filter { it.id.startsWith("booking_") }
        _stationIntents.value = emptyMap()
        authToken = ""
    }"""
content = content.replace(old_clear_api, new_clear_api)
with open('app/src/main/java/com/example/data/repository/ApiChargingRepository.kt', 'w') as f:
    f.write(content)
print("Patched repositories to retain custom data on logout")
