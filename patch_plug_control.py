import sys, re

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    new_content = re.sub(
        r'Text\("Station", style = MaterialTheme\.typography\.labelMedium\)\s*Text\(station\?\.stationName \?\: "Unknown Charger", fontWeight = FontWeight\.Bold, style = MaterialTheme\.typography\.labelMedium\)',
        r'Text("Station", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))\n                                Text(station?.stationName ?: "Unknown Charger", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)',
        content
    )

    with open(filename, 'w') as f:
        f.write(new_content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt')
