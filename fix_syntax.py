import re

with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'r') as f:
    content = f.read()

broken_code = """override fun clearAllData() {
        // Retain custom user-created data for testing across logouts
        _stations.value = synchronized(customStations) { customStations.toList() }
        // Retain bookings and EV profiles so they survive logout
        _stationIntents.value = emptyMap()
    }
        // Retain bookings and EV profiles so they survive logout
        _stationIntents.value = emptyMap()
    }"""

fixed_code = """    override fun clearAllData() {
        // Retain custom user-created data for testing across logouts
        _stations.value = synchronized(customStations) { customStations.toList() }
        // Retain bookings and EV profiles so they survive logout
        _stationIntents.value = emptyMap()
    }"""

if broken_code in content:
    content = content.replace(broken_code, fixed_code)
    with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'w') as f:
        f.write(content)
    print("Fixed syntax error")
else:
    print("Could not find broken_code")
