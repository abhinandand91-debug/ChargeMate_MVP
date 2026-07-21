import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

content = content.replace('androidx.compose.material.icons.automirrored.filled.ArrowBack', 'Icons.AutoMirrored.Filled.ArrowBack')

if 'import androidx.compose.material.icons.automirrored.filled.ArrowBack' not in content:
    content = content.replace('import androidx.compose.material.icons.Icons', 'import androidx.compose.material.icons.Icons\nimport androidx.compose.material.icons.automirrored.filled.ArrowBack')

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
