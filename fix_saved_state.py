import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

replacement = """    val navBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = navBackStackEntry?.savedStateHandle
    val selectedLatitude = savedStateHandle?.get<Double>("selected_latitude")
    val selectedLongitude = savedStateHandle?.get<Double>("selected_longitude")"""

content = content.replace("""    val navBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = navBackStackEntry?.savedStateHandle
    val selectedLatitude = savedStateHandle?.getStateFlow<Double?>("selected_latitude", null)?.collectAsState()?.value
    val selectedLongitude = savedStateHandle?.getStateFlow<Double?>("selected_longitude", null)?.collectAsState()?.value""", replacement)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
