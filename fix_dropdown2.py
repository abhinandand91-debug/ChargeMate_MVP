import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

content = content.replace("androidx.compose.material.icons.Icons.Default.KeyboardArrowUp", "androidx.compose.material.icons.filled.KeyboardArrowUp")
content = content.replace("androidx.compose.material.icons.Icons.Default.KeyboardArrowDown", "androidx.compose.material.icons.filled.KeyboardArrowDown")

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
print("Patched icons")
