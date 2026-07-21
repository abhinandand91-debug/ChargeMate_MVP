import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()
    
    target = """                properties = MapProperties(
                    isMyLocationEnabled = isLocationGranted
                ),"""
    replacement = """                properties = MapProperties(
                    isMyLocationEnabled = isLocationGranted,
                    mapStyleOptions = MapStyleOptions.loadRawResourceStyle(context, com.example.R.raw.map_style)
                ),"""
    
    if target in content:
        content = content.replace(target, replacement)
        with open(filename, 'w') as f:
            f.write(content)
        print(f"Patched {filename}")
    else:
        print(f"Target not found in {filename}")

patch_file('/app/applet/app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
patch_file('/app/applet/app/src/main/java/com/example/ui/screens/chargemate/LocationPickerScreen.kt')
