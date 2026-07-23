import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = station.stationName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )"""
                                    
    replacement = """                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = station.stationName,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val favorites by viewModel.favoriteStationIds.collectAsState()
                                        IconButton(
                                            onClick = { viewModel.toggleFavorite(station.id) },
                                            modifier = Modifier.size(36.dp).testTag("favorite_button_${station.id}")
                                        ) {
                                            val isFavorite = favorites.contains(station.id)
                                            Icon(
                                                imageVector = if (isFavorite) androidx.compose.material.icons.Icons.Default.Favorite else androidx.compose.material.icons.Icons.Default.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (isFavorite) androidx.compose.ui.graphics.Color.Red else Color(0xFF6C727F)
                                            )
                                        }
                                    }"""

    content = content.replace(target, replacement)
    
    target_join = """                                    Button(
                                        onClick = {
                                            viewModel.joinQueue(station.id, System.currentTimeMillis() + 15 * 60000) // 15 min mock ETA
                                        },
                                        modifier = Modifier.fillMaxWidth().height(40.dp).padding(bottom = 4.dp),"""
    
    replacement_join = """                                    Button(
                                        onClick = {
                                            viewModel.joinQueue(station.id, System.currentTimeMillis() + 15 * 60000) // 15 min mock ETA
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),"""
    
    content = content.replace(target_join, replacement_join)

    with open(filename, 'w') as f:
        f.write(content)
    print("Done bottom sheet patch")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
