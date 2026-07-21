import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

content = content.replace("androidx.compose.material.icons.Icons.Default.KeyboardArrowUp", "Icons.Default.Close")
content = content.replace("androidx.compose.material.icons.Icons.Default.KeyboardArrowDown", "Icons.Default.Add")

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
print("Patched icons to simple ones")
