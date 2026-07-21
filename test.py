import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

old_dropdown = """                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = if (selectedManufacturer.isEmpty()) "Select Manufacturer" else selectedManufacturer,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color(0xFF001F4E)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        manufacturers.forEach { mfg ->
                            DropdownMenuItem(
                                text = { Text(mfg) },
                                onClick = {
                                    selectedManufacturer = mfg
                                    expanded = false
                                }
                            )
                        }
                    }
                }"""

new_dropdown = """                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = if (selectedManufacturer.isEmpty()) "Select Manufacturer" else selectedManufacturer,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { 
                            IconButton(onClick = { expanded = true }) {
                                Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, "dropdown")
                            } 
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color(0xFF001F4E)
                        ),
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            .also { interactionSource ->
                                androidx.compose.runtime.LaunchedEffect(interactionSource) {
                                    interactionSource.interactions.collect {
                                        if (it is androidx.compose.foundation.interaction.PressInteraction.Release) {
                                            expanded = true
                                        }
                                    }
                                }
                            }
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.fillMaxWidth(0.9f).background(Color.White)
                    ) {
                        manufacturers.forEach { mfg ->
                            DropdownMenuItem(
                                text = { Text(mfg) },
                                onClick = {
                                    selectedManufacturer = mfg
                                    expanded = false
                                }
                            )
                        }
                    }
                }"""

if old_dropdown in content:
    content = content.replace(old_dropdown, new_dropdown)
    with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
        f.write(content)
    print("Patched dropdown")
else:
    print("Could not find dropdown")
