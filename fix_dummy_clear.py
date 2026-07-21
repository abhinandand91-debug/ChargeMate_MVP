import re

with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'r') as f:
    content = f.read()

# Replace the entire clearAllData function
old_clear = r'override fun clearAllData\(\)\s*\{[\s\S]*?\}'

new_clear = """override fun clearAllData() {
        // Retain custom user-created data for testing across logouts
        _stations.value = synchronized(customStations) { customStations.toList() }
        // Retain bookings and EV profiles so they survive logout
        _stationIntents.value = emptyMap()
    }"""

content = re.sub(old_clear, new_clear, content)

with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'w') as f:
    f.write(content)
print("Patched DummyChargingRepository.kt")
