import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

# Fix photos rememberSaveable
content = content.replace('var photos by rememberSaveable { mutableStateOf(listOf<String>("", "", "", "")) }', 'var photos by remember { mutableStateOf(listOf<String>("", "", "", "")) }')

# Fix savedStateHandle observation
replacement = """    val navBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = navBackStackEntry?.savedStateHandle
    val selectedLatitude by savedStateHandle?.getStateFlow<Double?>("selected_latitude", null)?.collectAsState() ?: remember { mutableStateOf(null) }
    val selectedLongitude by savedStateHandle?.getStateFlow<Double?>("selected_longitude", null)?.collectAsState() ?: remember { mutableStateOf(null) }"""

content = re.sub(r'    val navBackStackEntry = navController\.currentBackStackEntry\n    val savedStateHandle = navBackStackEntry\?\.savedStateHandle\n    val selectedLatitude = savedStateHandle\?\.get<Double>\("selected_latitude"\)\n    val selectedLongitude = savedStateHandle\?\.get<Double>\("selected_longitude"\)', replacement, content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
