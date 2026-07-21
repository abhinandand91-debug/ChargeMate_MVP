import re

with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'r') as f:
    content = f.read()

old_logic = 'val filteredBase = baseList.filter { !isHost || it.hostId == "host_alice84" }'
new_logic = """val mappedBase = if (hostId != null) baseList.map { it.copy(hostId = hostId) } else baseList
            val filteredBase = mappedBase.filter { !isHost || it.hostId == hostId || (hostId == null && it.hostId == "host_alice84") }"""

if old_logic in content:
    content = content.replace(old_logic, new_logic)
    with open('app/src/main/java/com/example/data/repository/DummyChargingRepository.kt', 'w') as f:
        f.write(content)
    print("Replaced logic")
else:
    print("Could not find old logic")

