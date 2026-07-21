import os

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_flowrow = """                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                    ) {
                        plugOptions.forEach { plug ->
                            val isSelected = selectedPlugTypes.contains(plug)
                            FilterChip(
                                selected = isSelected,
                                onClick = { 
                                    if (isSelected) selectedPlugTypes = selectedPlugTypes - plug 
                                    else selectedPlugTypes = selectedPlugTypes + plug
                                },
                                label = { Text(plug) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF0F2650),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }"""

new_flowrow = """                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        plugOptions.chunked(3).forEach { rowPlugs ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowPlugs.forEach { plug ->
                                    val isSelected = selectedPlugTypes.contains(plug)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { 
                                            if (isSelected) selectedPlugTypes = selectedPlugTypes - plug 
                                            else selectedPlugTypes = selectedPlugTypes + plug
                                        },
                                        label = { Text(plug) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF0F2650),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }"""

if old_flowrow in content:
    content = content.replace(old_flowrow, new_flowrow)
    with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
        f.write(content)
    print("Replaced FlowRow")
else:
    print("Could not find FlowRow")
