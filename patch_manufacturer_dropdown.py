import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

old_dropdown = """                        value = selectedManufacturer,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Manufacturer") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF1955A5),
                            unfocusedBorderColor = Color(0xFF0F2650)
                        )"""

new_dropdown = """                        value = if (selectedManufacturer.isEmpty()) "Select Manufacturer" else selectedManufacturer,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Dropdown") },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color(0xFF001F4E)
                        )"""
content = content.replace(old_dropdown, new_dropdown)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
print("Patched dropdown")
