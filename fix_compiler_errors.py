import os

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

# Fix duplicate OptIn and missing Composable
old_qr = """@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)

@Composable
@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)
fun QRScannerPlaceholderScreen("""
new_qr = """@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)
@Composable
fun QRScannerPlaceholderScreen("""
content = content.replace(old_qr, new_qr)

if old_qr not in content:
    # Just to be safe if exact match failed
    content = content.replace("@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)\\n\\n@Composable\\n@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)\\nfun QRScannerPlaceholderScreen(", new_qr)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
print("Fixed duplicate annotation")

