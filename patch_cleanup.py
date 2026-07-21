import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # Find the dialog and variables
    target = """    var showFavorites by remember { mutableStateOf(false) }"""
    replacement = """"""
    if target in content:
        content = content.replace(target, replacement)
        
    target2 = """    if (showFavorites) {
        val favoriteIds by viewModel.favoriteStationIds.collectAsState()
        val allStations by viewModel.stations.collectAsState()
        val favStations = allStations.filter { favoriteIds.contains(it.id) }
        
        AlertDialog(
            onDismissRequest = { showFavorites = false },
            containerColor = Color.White,
            title = { Text("Favorite Stations", fontWeight = FontWeight.Bold) },
            text = {
                if (favStations.isEmpty()) {
                    Text("No favorite stations yet.")
                } else {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(favStations) { station ->
                            Text(station.stationName, modifier = Modifier.padding(vertical = 8.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFavorites = false }) { Text("Close") } }
        )
    }"""
    replacement2 = """"""
    if target2 in content:
        content = content.replace(target2, replacement2)

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
