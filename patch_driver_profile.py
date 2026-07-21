import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # Add imports
    imports = """import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
"""
    if "import androidx.compose.ui.graphics.PathEffect" not in content:
        content = content.replace("import androidx.compose.ui.graphics.Color\n", "import androidx.compose.ui.graphics.Color\n" + imports)

    target1 = """    var showHistory by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }"""
    
    replacement1 = """    var showHistory by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showPersonalDetails by remember { mutableStateOf(false) }
    
    val currentUser by viewModel.currentUser.collectAsState()"""

    if target1 in content:
        content = content.replace(target1, replacement1)
    
    target2 = """                ProfileItem("Personal Details", Icons.Default.PersonOutline, action = { android.widget.Toast.makeText(context, "Personal Details clicked", android.widget.Toast.LENGTH_SHORT).show() })"""
    replacement2 = """                ProfileItem("Personal Details", Icons.Default.PersonOutline, action = { showPersonalDetails = true })"""
    
    if target2 in content:
        content = content.replace(target2, replacement2)

    target3 = """    if (showLogoutDialog) {"""
    replacement3 = """    @OptIn(ExperimentalMaterial3Api::class)
    if (showPersonalDetails) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPersonalDetails = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Personal Details",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F2650)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                var name by remember { mutableStateOf(currentUser?.name ?: "") }
                var email by remember { mutableStateOf(currentUser?.email ?: "") }
                var code by remember { mutableStateOf("+91") }
                var phone by remember { mutableStateOf("9158028269") }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF001F4E),
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color(0xFF001F4E)
                    ),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF001F4E),
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color(0xFF001F4E)
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Code") },
                        modifier = Modifier.weight(0.3f),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = Color(0xFF001F4E)
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone No.") },
                        modifier = Modifier.weight(0.7f),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF001F4E),
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = Color(0xFF001F4E)
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Add Tax Details (Dashed Border)
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .drawBehind {
                            drawRoundRect(
                                color = Color(0xFF1955A5),
                                style = stroke,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
                            )
                        }
                        .clickable { /* Action for tax details */ },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF1955A5))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Tax Details", color = Color(0xFF1955A5), fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = { showPersonalDetails = false },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = Color(0xFF64748B))
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showPersonalDetails = false
                            // Save action here
                            android.widget.Toast.makeText(context, "Details Saved", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1955A5))
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showLogoutDialog) {"""
    
    if target3 in content:
        content = content.replace(target3, replacement3)

    with open(filename, 'w') as f:
        f.write(content)
    print("Patched DriverDashboardScreen.kt")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
