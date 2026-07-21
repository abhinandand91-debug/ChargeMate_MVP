import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

content = content.replace("androidx.compose.material.icons.filled.KeyboardArrowUp", "androidx.compose.material.icons.Icons.Default.KeyboardArrowUp")
content = content.replace("androidx.compose.material.icons.filled.KeyboardArrowDown", "androidx.compose.material.icons.Icons.Default.KeyboardArrowDown")

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
print("Patched icons")
