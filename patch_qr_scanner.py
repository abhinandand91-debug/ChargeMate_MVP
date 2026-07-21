import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

start_str = "fun QRScannerPlaceholderScreen("
end_str = "fun CameraPreview("

start_idx = content.find(start_str)
end_idx = content.find(end_str)

if start_idx != -1 and end_idx != -1:
    before = content[:start_idx]
    after = content[end_idx:]
    
    new_qr_code = """@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)
fun QRScannerPlaceholderScreen(
    viewModel: ChargeMateViewModel,
    onStationScanned: (String) -> Unit,
    onBack: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current

    var busyStationWarningName by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }

    fun processScannedStationId(scannedId: String) {
        val station = stations.find { it.id == scannedId }
        if (station == null) {
            validationErrorMessage = "Unregistered QR Code: The scanned QR code does not match any registered ChargeMate IoT connectors."
            return
        }
        
        isValidating = true
        coroutineScope.launch {
            val currentDriverId = viewModel.driverId.value
            val myActiveHold = viewModel.bookings.value.find { b ->
                b.stationId == station.id && b.driverId == currentDriverId && b.bookingStatus == "HOLD"
            }
            val anyOtherHold = viewModel.bookings.value.find { b ->
                b.stationId != station.id && b.driverId == currentDriverId && b.bookingStatus == "HOLD"
            }

            val response = viewModel.activeRepository.validateQRCode(station.id, viewModel.driverId.value)
            isValidating = false

            if (anyOtherHold != null) {
                val otherStation = viewModel.repository.getStationById(anyOtherHold.stationId)
                val otherName = otherStation?.stationName ?: "another station"
                validationErrorMessage = "You currently have an active 15-minute reservation hold on \\"$otherName\\". Please scan that station's QR code, or cancel its hold before scanning a different station."
            } else if (response == null) {
                validationErrorMessage = "Unregistered QR Code: The scanned QR code does not match any registered ChargeMate IoT connectors."
            } else if (!response.isAvailable && myActiveHold == null) {
                busyStationWarningName = response.stationName
            } else {
                onStationScanned(station.id)
            }
        }
    }

    val cameraPermissionState = com.google.accompanist.permissions.rememberPermissionState(
        permission = android.Manifest.permission.CAMERA
    )

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isValidating = true
            coroutineScope.launch {
                try {
                    val bitmap = if (android.os.Build.VERSION.SDK_INT < 28) {
                        @Suppress("DEPRECATION")
                        android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    } else {
                        val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
                        android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                            decoder.isMutableRequired = true
                        }
                    }
                    
                    val inputImage = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
                    val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient()
                    scanner.process(inputImage)
                        .addOnSuccessListener { barcodes ->
                            var detected = false
                            for (barcode in barcodes) {
                                val rawValue = barcode.rawValue
                                if (rawValue != null) {
                                    val stationId = if (rawValue.startsWith("chargemate://station/")) {
                                        rawValue.substringAfter("chargemate://station/")
                                    } else {
                                        rawValue
                                    }
                                    val stationExists = stations.any { it.id == stationId }
                                    if (stationExists) {
                                        detected = true
                                        processScannedStationId(stationId)
                                        break
                                    }
                                }
                            }
                            if (!detected) {
                                isValidating = false
                                Toast.makeText(context, "No valid ChargeMate QR Code found in selected image.", Toast.LENGTH_LONG).show()
                            }
                        }
                        .addOnFailureListener { e ->
                            isValidating = false
                            Toast.makeText(context, "Failed to parse image: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                } catch (e: Exception) {
                    isValidating = false
                    Toast.makeText(context, "Error loading image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (isValidating) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Verifying QR Cryptography...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Connecting to ChargeMate's security gateway to validate the physical charger's authenticity and lock status...",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {}
        )
    }

    if (validationErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = "Error Alert",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = "QR Code Unrecognized",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = validationErrorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { validationErrorMessage = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (busyStationWarningName != null) {
        AlertDialog(
            onDismissRequest = { busyStationWarningName = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Occupied Alert",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = "Charger Already in Use",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = "The manless charging station \\"${busyStationWarningName}\\" is currently delivering power to another vehicle.\\n\\nOur real-time server status check reports that this IoT relay is locked. To prevent double-charging conflicts, please wait for their session to complete or select an empty charger on the home map.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = { busyStationWarningName = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Find Free Station", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Full screen camera preview
        if (cameraPermissionState.status.isGranted) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                onQRCodeDetected = { rawValue ->
                    val stationId = rawValue.substringAfter("chargemate://station/")
                    processScannedStationId(stationId)
                }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "No Permission",
                    tint = Color.Gray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Camera Permission Required",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Please grant camera permission to scan QR codes directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { cameraPermissionState.launchPermissionRequest() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Grant Permission", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(8.dp))
                }
            }
        }

        // Overlay UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Scan Charger QR",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            
            // Scanner guide box
            if (cameraPermissionState.status.isGranted) {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .align(Alignment.CenterHorizontally)
                        .border(3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                        .background(Color.Transparent)
                )
            }

            // Bottom Actions Overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Point camera at the charging station's QR code",
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
                
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("load_qr_image_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(imageVector = Icons.Default.Photo, contentDescription = "Gallery", modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Load QR from Gallery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

"""
    
    with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
        f.write(before + new_qr_code + after)
    print("Patched QR Scanner")

