import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'r') as f:
    content = f.read()

replacement = """fun DriverDashboardScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToScanner: () -> Unit,
    onNavigateToStationDetails: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToMyVehicles: () -> Unit,
    onNavigateToChargingHistory: () -> Unit,
    onLogout: () -> Unit
) {"""

content = re.sub(r'fun DriverDashboardScreen\(\n    viewModel: ChargeMateViewModel,\n    onNavigateToScanner: \(\) -> Unit,\n    onNavigateToStationDetails: \(String\) -> Unit,\n    onLogout: \(\) -> Unit\n\) \{', replacement, content, flags=re.DOTALL)

items_replacement = """                    items.forEach { (title, icon) ->
                        NavigationDrawerItem(
                            icon = { Icon(icon, contentDescription = null, tint = Color.White) },
                            label = { Text(title, color = Color.White) },
                            selected = false,
                            onClick = { 
                                coroutineScope.launch { drawerState.close() } 
                                when (title) {
                                    "Favorites" -> onNavigateToFavorites()
                                    "My Vehicles" -> onNavigateToMyVehicles()
                                    "Charging History" -> onNavigateToChargingHistory()
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).height(48.dp),
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color(0xFF1955A5))
                        )
                    }"""

content = re.sub(r'                    items.forEach \{ \(title, icon\) ->\n.*?colors = NavigationDrawerItemDefaults.colors\(unselectedContainerColor = Color\(0xFF1955A5\)\)\n                        \)\n                    \}', items_replacement, content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'w') as f:
    f.write(content)
