import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

# Replace the OutlinedTextField for Registration No to perfectly match the placeholder and label.
old_reg_textfield = """                OutlinedTextField(
                    value = registrationNo,
                    onValueChange = { registrationNo = it },
                    label = { Text("Registration No") },
                    placeholder = { Text("Enter Your Vehicle Registration Number") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1955A5),
                        unfocusedBorderColor = Color(0xFF0F2650)
                    )
                )"""

new_reg_textfield = """                OutlinedTextField(
                    value = registrationNo,
                    onValueChange = { registrationNo = it },
                    label = { Text("Registration No", color = Color(0xFF1955A5)) },
                    placeholder = { Text("Enter Your Vehicle Registration Number", color = Color.DarkGray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1955A5),
                        unfocusedBorderColor = Color(0xFF1955A5),
                        cursorColor = Color(0xFF1955A5)
                    ),
                    singleLine = true
                )"""

content = content.replace(old_reg_textfield, new_reg_textfield)

# Also update the title to look exactly like the mock
old_title_row = """                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vehicle Details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }"""
new_title_row = """                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vehicle Details", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }"""
content = content.replace(old_title_row, new_title_row)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
print("Patched Vehicle Details dialog")
