import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Selected Charger", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(station.stationName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Station Location", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(station.address, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }"""
                        
    # Try just replacing it manually without hardcoded indents if possible, or exact indents
    # Wait, let's use re module.
    import re
    
    # We will replace the text elements
    new_content = re.sub(
        r'Text\("Selected Charger", color = MaterialTheme.colorScheme.onSurfaceVariant\)\s*Text\(station.stationName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis\)',
        r'Text("Selected Charger", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))\n                            Text(station.stationName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)',
        content
    )
    
    new_content = re.sub(
        r'Text\("Station Location", color = MaterialTheme.colorScheme.onSurfaceVariant\)\s*Text\(station.address, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis\)',
        r'Text("Station Location", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))\n                            Text(station.address, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)',
        new_content
    )

    with open(filename, 'w') as f:
        f.write(new_content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt')
