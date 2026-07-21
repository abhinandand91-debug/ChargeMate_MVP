import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_confirmation_vars = """    var currentStep by rememberSaveable { mutableStateOf(1) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    var showConfirmation by rememberSaveable { mutableStateOf(false) }"""

new_confirmation_vars = """    val context = LocalContext.current
    var currentStep by rememberSaveable { mutableStateOf(1) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    var createdStationId by rememberSaveable { mutableStateOf<String?>(null) }"""

content = content.replace(old_confirmation_vars, new_confirmation_vars)

old_onResult = """                                    onResult = {
                                        isSubmitting = false
                                        showConfirmation = true
                                    }"""
new_onResult = """                                    onResult = { newId ->
                                        isSubmitting = false
                                        createdStationId = newId
                                        showConfirmation = true
                                    }"""

content = content.replace(old_onResult, new_onResult)

old_confirmation_ui = """    if (showConfirmation) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Default.CheckCircleOutline, contentDescription = "Success", tint = Color(0xFF10B981), modifier = Modifier.size(80.dp))
                Text("Under review", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                Text("We'll verify your charger within 48 hours.", color = Color.Gray)
                Button(
                    onClick = onSubmitSuccess,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2650)),
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text("Return to Dashboard", color = Color.White)
                }
            }
        }
        return
    }"""

new_confirmation_ui = """    if (showConfirmation) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Default.CheckCircleOutline, contentDescription = "Success", tint = Color(0xFF10B981), modifier = Modifier.size(64.dp))
                Text("Station Listed!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                Text("We'll verify your charger within 48 hours.", color = Color.Gray, textAlign = TextAlign.Center)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (createdStationId != null) {
                    Text("Print this QR Code and place it on your charger so drivers can scan it:", color = Color.Black, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    
                    val qrContent = "chargemate://station/${createdStationId}"
                    QRCodeCanvas(
                        content = qrContent,
                        modifier = Modifier.size(200.dp).padding(8.dp)
                    )
                    
                    val qrBitmap = remember(qrContent) {
                        try {
                            generateQRCodeBitmap(qrContent, 512)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    
                    Button(
                        onClick = {
                            if (qrBitmap != null) {
                                val uri = saveBitmapToStorage(context, qrBitmap, "ChargeMate_QR_${createdStationId}")
                                if (uri != null) {
                                    Toast.makeText(context, "QR Code saved to Gallery!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to save QR Code", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = "Save QR")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save QR to Gallery", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onSubmitSuccess,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2650)),
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Return to Dashboard", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }"""

content = content.replace(old_confirmation_ui, new_confirmation_ui)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
print("Patched Add Station Screen")
