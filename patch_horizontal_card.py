import sys, re

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()
        
    # 1. Increase width from 280.dp to 320.dp
    content = content.replace(
        """.width(280.dp)""",
        """.width(320.dp)"""
    )
    
    # 2. Increase photo size from 54.dp to 80.dp
    content = content.replace(
        """modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(8.dp))""",
        """modifier = Modifier
                                            .size(80.dp)
                                            .clip(RoundedCornerShape(8.dp))"""
    )
    
    # 3. Remove favorite icon and extra badges from the card
    # We will just replace the whole Column content from lines 726 to 803
    
    target_column_content = """                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = station.stationName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F2650),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!station.reasonBadge.isNullOrEmpty()) {
                                                    Surface(
                                                        color = Color(0xFFF2F4F7),
                                                        contentColor = Color(0xFF6C727F),
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = station.reasonBadge ?: "",
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                if (station.predictedAvailability != null) {
                                                    val (textStr, colorScheme) = when (station.predictedAvailability) {
                                                        "likely_free" -> Pair("Likely free", Color(0xFFE3F2FD))
                                                        "usually_busy" -> Pair("Usually occupied at this time", Color(0xFFFFEBEE))
                                                        else -> Pair("Might be busy", Color(0xFFF2F4F7))
                                                    }
                                                    val onColor = when (station.predictedAvailability) {
                                                        "likely_free" -> Color(0xFF1565C0)
                                                        "usually_busy" -> Color(0xFFC62828)
                                                        else -> Color(0xFF6C727F)
                                                    }
                                                    Surface(
                                                        color = colorScheme,
                                                        contentColor = onColor,
                                                        shape = RoundedCornerShape(4.dp),
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = androidx.compose.material.icons.Icons.Default.Schedule,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(12.dp).padding(end = 4.dp)
                                                            )
                                                            Text(
                                                                text = textStr,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            val favorites by viewModel.favoriteStationIds.collectAsState()
                                            IconButton(
                                                onClick = { viewModel.toggleFavorite(station.id) },
                                                modifier = Modifier.size(24.dp).testTag("favorite_button_${station.id}")
                                            ) {
                                                val isFavorite = favorites.contains(station.id)
                                                Icon(
                                                    imageVector = if (isFavorite) androidx.compose.material.icons.Icons.Default.Favorite else androidx.compose.material.icons.Icons.Default.FavoriteBorder,
                                                    contentDescription = "Favorite",
                                                    tint = if (isFavorite) androidx.compose.ui.graphics.Color.Red else Color(0xFF6C727F)
                                                )
                                            }
                                        }"""
    
    replacement_column_content = """                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = station.stationName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F2650),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )"""
    
    content = content.replace(target_column_content, replacement_column_content)

    with open(filename, 'w') as f:
        f.write(content)
    print("Done horizontal card")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
