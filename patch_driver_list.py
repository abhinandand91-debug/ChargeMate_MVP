import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'r') as f:
    content = f.read()

replacement = """    val context = LocalContext.current
    val currentDriverId by viewModel.driverId.collectAsState()"""

content = content.replace("    val currentDriverId by viewModel.driverId.collectAsState()", replacement)

nav_replacement = """                        onNavigate = { 
                            val uri = android.net.Uri.parse("google.navigation:q=${station.latitude},${station.longitude}")
                            val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                            mapIntent.setPackage("com.google.android.apps.maps")
                            if (mapIntent.resolveActivity(context.packageManager) != null) {
                                context.startActivity(mapIntent)
                            } else {
                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${station.latitude},${station.longitude}")))
                            }
                        },"""

content = content.replace("                        onNavigate = { viewModel.startTrip(station.id); mapInitialStationId = station.id; isMapView = true },", nav_replacement)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'w') as f:
    f.write(content)
