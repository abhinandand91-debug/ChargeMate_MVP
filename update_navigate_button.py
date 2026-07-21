import re

with open('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', 'r') as f:
    content = f.read()

replacement = """                                OutlinedButton(
                                    onClick = {
                                        val uri = android.net.Uri.parse("google.navigation:q=${station.latitude},${station.longitude}")
                                        val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                        mapIntent.setPackage("com.google.android.apps.maps")
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        } else {
                                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${station.latitude},${station.longitude}")))
                                        }
                                    },"""

content = content.replace("""                                OutlinedButton(
                                    onClick = {
                                        viewModel.startTrip(station.id)
                                    },""", replacement)

with open('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', 'w') as f:
    f.write(content)
