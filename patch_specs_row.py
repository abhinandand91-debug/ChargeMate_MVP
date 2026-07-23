import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Specs
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Column {
                                        Text("POWER", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text("${station.powerKw} kW", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("TYPE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text(station.chargerType, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Google Directions Info or Fallback
                                Column(horizontalAlignment = Alignment.End) {"""
                                
    replacement = """                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                // Specs
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column {
                                        Text("POWER", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text("${station.powerKw} kW", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("TYPE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C727F))
                                        Text(
                                            text = station.chargerType,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            softWrap = true
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))

                                // Google Directions Info or Fallback
                                Column(horizontalAlignment = Alignment.End) {"""

    content = content.replace(target, replacement)
    
    with open(filename, 'w') as f:
        f.write(content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
