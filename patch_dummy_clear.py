import re

with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'r') as f:
    content = f.read()

old_clear = """    override fun clearAllData() {
        _stations.value = emptyList()
        _bookings.value = emptyList()
        _stationIntents.value = emptyMap()
        synchronized(_evProfiles) {
            _evProfiles.clear()
        }
    }"""

new_clear = """    override fun clearAllData() {
        // Only clear dynamically seeded mock data, retain custom user-created data for testing across logouts
        _stations.value = synchronized(customStations) { customStations.toList() }
        // Retain bookings and EV profiles so they survive logout
        _stationIntents.value = emptyMap()
    }"""

if old_clear in content:
    content = content.replace(old_clear, new_clear)
    with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'w') as f:
        f.write(content)
    print("Patched Dummy clearAllData")
else:
    print("Could not find old_clear")
