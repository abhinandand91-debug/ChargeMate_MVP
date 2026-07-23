import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # FlowRow in ChargeMateScreens.kt
    target_row = """                                            // Unified Price, Distance and Availability badges always visible on the card face
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {"""
    
    replacement_row = """                                            // Unified Price, Distance and Availability badges always visible on the card face
                                            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                            androidx.compose.foundation.layout.FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {"""

    if target_row in content:
        content = content.replace(target_row, replacement_row)
        print("Patched EVStationCard badges Row to FlowRow")

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt')
