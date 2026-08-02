package com.example.ui.screens.chargemate

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.example.ui.viewmodel.ChargeMateViewModel
import com.google.accompanist.permissions.isGranted
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

// Add Box wrapper to end QRScannerPlaceholderScreen
@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)
@Composable
fun QRScannerPlaceholderScreen(
    viewModel: ChargeMateViewModel,
    onStationScanned: (String) -> Unit,
    onBack: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    
    var busyStationWarningName by remember { mutableStateOf<String?>(null) }
    var occupiedStationId by remember { mutableStateOf<String?>(null) }
    var occupiedStationQueueLength by remember { mutableStateOf<Int>(0) }
    var isValidating by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }

    fun processScannedStationId(scannedId: String) {
        if (isValidating || busyStationWarningName != null || validationErrorMessage != null) return
        isValidating = true
        validationErrorMessage = null
        coroutineScope.launch {
            val queue = viewModel.activeRepository.getQueueState(scannedId)
            val driverId = viewModel.driverId.value
            val myQueueEntry = queue.find { it.driverId == driverId }
            val position = if (myQueueEntry != null) queue.indexOf(myQueueEntry) + 1 else 0

            val response = viewModel.activeRepository.validateQRCode(scannedId, driverId)
            isValidating = false

            if (response == null) {
                validationErrorMessage = "Unregistered QR Code."
            } else if (queue.isNotEmpty() && position != 1) {
                validationErrorMessage = "Queue Access Denied."
            } else if (!response.isAvailable) {
                busyStationWarningName = response.stationName
                occupiedStationId = scannedId
                occupiedStationQueueLength = response.queueLength
            } else {
                onStationScanned(scannedId)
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
                        android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.isMutableRequired = true }
                    }
                    val inputImage = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
                    val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient()
                    scanner.process(inputImage)
                        .addOnSuccessListener { barcodes ->
                            var detected = false
                            for (barcode in barcodes) {
                                val rawValue = barcode.rawValue
                                if (rawValue != null) {
                                    val stationId = rawValue.substringAfter("chargemate://station/")
                                    detected = true
                                    processScannedStationId(stationId)
                                    break
                                }
                            }
                            if (!detected) {
                                isValidating = false
                                Toast.makeText(context, "No valid QR Code found.", Toast.LENGTH_LONG).show()
                            }
                        }
                        .addOnFailureListener {
                            isValidating = false
                        }
                } catch (e: Exception) {
                    isValidating = false
                }
            }
        }
    }

    if (isValidating) {
        AlertDialog(onDismissRequest = {}, title = { Text("Verifying...") }, text = { CircularProgressIndicator() }, confirmButton = {})
    }

    if (validationErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { validationErrorMessage = null },
            title = { Text("Error") },
            text = { Text(validationErrorMessage!!) },
            confirmButton = { Button(onClick = { validationErrorMessage = null }) { Text("OK") } }
        )
    }

    if (busyStationWarningName != null) {
        AlertDialog(
            onDismissRequest = { busyStationWarningName = null; occupiedStationId = null },
            title = { Text("Charger in Use") },
            text = { Text("Station is occupied.") },
            confirmButton = {
                Button(onClick = {
                    occupiedStationId?.let { viewModel.joinQueue(it, System.currentTimeMillis() + 15 * 60 * 1000) }
                    onBack()
                }) { Text("Join Queue") }
            },
            dismissButton = {
                Button(onClick = { busyStationWarningName = null; occupiedStationId = null }) { Text("Cancel") }
            }
        )
    }
    
    // Resume here

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        if (cameraPermissionState.status.isGranted) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                onQRCodeDetected = { rawValue ->
                    var stationId = rawValue
                    if (stationId.contains("chargemate://station/")) {
                        stationId = stationId.substringAfter("chargemate://station/")
                    } else if (stationId.contains("https://chargemate.com/station/")) {
                        stationId = stationId.substringAfter("https://chargemate.com/station/")
                    }
                    processScannedStationId(stationId)
                }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.PhotoCamera, "No Permission", tint = Color.White, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Camera permission is required.", color = Color.White)
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { cameraPermissionState.launchPermissionRequest() }) { Text("Grant") }
            }
        }
        IconButton(onClick = onBack, modifier = Modifier.padding(16.dp).align(Alignment.TopStart)) {
            Icon(Icons.Default.Close, "Close", tint = Color.White)
        }
        Button(
            onClick = { imagePickerLauncher.launch("image/*") },
            modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp).fillMaxWidth().height(56.dp)
        ) {
            Text("Upload QR Code Image")
        }
    }
}

@Composable
fun CameraPreview(modifier: Modifier = Modifier, onQRCodeDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val isEmulator = remember { android.os.Build.FINGERPRINT.contains("generic") || android.os.Build.MODEL.contains("sdk") || android.os.Build.MODEL.contains("Emulator") }
    
    if (isEmulator) {
        Box(modifier = modifier.background(Color.DarkGray), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Camera not available on emulator.", color = Color.White)
                Text("Please use 'Upload QR Code Image'.", color = Color.LightGray)
            }
        }
        return
    }
    
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(
                            Executors.newSingleThreadExecutor(),
                            QRCodeAnalyzer { qrCode -> onQRCodeDetected(qrCode) }
                        )
                    }
                try {
                    if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } else {
                        android.util.Log.e("CameraPreview", "No back camera available")
                    }
                } catch (exc: Exception) {
                    android.util.Log.e("CameraPreview", "Use case binding failed", exc)
                }
            }, ContextCompat.getMainExecutor(context))
            previewView
        }
    )
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
class QRCodeAnalyzer(private val onQRCodeDetected: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient()
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = com.google.mlkit.vision.common.InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        barcode.rawValue?.let { onQRCodeDetected(it) }
                    }
                }
                .addOnCompleteListener { imageProxy.close() }
        } else {
            imageProxy.close()
        }
    }
}

@Composable
fun ChargingModeSelectionScreen(
    viewModel: ChargeMateViewModel,
    stationId: String,
    onNavigateToSummary: (String) -> Unit,
    onBack: () -> Unit
) {
    val station = remember(stationId) { viewModel.stations.value.find { it.id == stationId } }
    val context = LocalContext.current
    val walletBalance by viewModel.walletBalance.collectAsState()
    
    var pendingPaymentAmount by remember { mutableStateOf(0.0) }
    var showPaymentSuccess by remember { mutableStateOf(false) }
    val razorpayOrder by viewModel.razorpayOrder.collectAsState()
    
    LaunchedEffect(razorpayOrder) {
        val order = razorpayOrder
        if (order != null) {
            val activity = context as? android.app.Activity
            if (activity != null) {
                try {
                    val co = com.razorpay.Checkout()
                    co.setKeyID("rzp_test_rYjH2h2V7yW6U7") // Use your Razorpay key
                    val options = org.json.JSONObject()
                    options.put("name", "ChargeMate")
                    options.put("description", "Wallet Topup")
                    options.put("order_id", order.orderId)
                    options.put("currency", "INR")
                    options.put("amount", (order.amount * 100).toInt()) // amount in paisa
                    co.open(activity, options)
                    viewModel.clearRazorpayOrder()
                } catch (e: Exception) {
                    android.util.Log.e("Razorpay", "Error launching Razorpay", e)
                }
            }
        }
    }
    var targetAmount by remember { mutableStateOf(10.0) }

    LaunchedEffect(Unit) {
        RazorpayResultHandler.resultFlow.collect { result ->
            when (result) {
                is RazorpayResult.Success -> {
                    val orderId = result.paymentData.orderId
                    val paymentId = result.paymentData.paymentId
                    val signature = result.paymentData.signature
                    if (orderId != null && paymentId != null && signature != null) {
                        viewModel.verifyRazorpayPayment(orderId, paymentId, signature)
                        showPaymentSuccess = true
                    } else {
                        Toast.makeText(context, "Payment succeeded but verification data was missing. Contact support if your balance doesn't update.", Toast.LENGTH_LONG).show()
                    }
                    pendingPaymentAmount = 0.0
                }
                is RazorpayResult.Error -> {
                    pendingPaymentAmount = 0.0
                    Toast.makeText(context, "Payment Failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showPaymentSuccess) {
        AlertDialog(
            onDismissRequest = { showPaymentSuccess = false },
            title = { Text("Payment Successful") },
            text = { Text("Your wallet has been topped up. You can now start charging.") },
            confirmButton = {
                TextButton(onClick = { showPaymentSuccess = false }) { Text("OK") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text("Charging Setup for ${station?.stationName ?: "Unknown"}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(32.dp))
        Text("Select Amount ($)", style = MaterialTheme.typography.labelLarge)
        Slider(value = targetAmount.toFloat(), onValueChange = { targetAmount = it.toDouble() }, valueRange = 5f..100f)
        Text("Amount: $${String.format("%.2f", targetAmount)}")
        Spacer(modifier = Modifier.weight(1f))
        
        val requiredAmount = targetAmount
        val isSufficientBalance = walletBalance >= requiredAmount
        
        Button(
            onClick = {
                if (isSufficientBalance) {
                    viewModel.createBooking(stationId, viewModel.driverId.value, targetAmount, targetAmount) {}
                    onNavigateToSummary("booking_${System.currentTimeMillis()}")
                } else {
                    pendingPaymentAmount = requiredAmount - walletBalance
                    viewModel.createRazorpayOrder(pendingPaymentAmount)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (isSufficientBalance) "Start Charging" else "Pay Shortfall ($${String.format("%.2f", requiredAmount - walletBalance)})")
        }
    }
}


@Composable
fun ChargingSummaryScreen(
    viewModel: ChargeMateViewModel,
    bookingId: String,
    onNavigateBackToHome: () -> Unit,
    onNavigateToScanner: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Charging Session Completed", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onNavigateBackToHome) { Text("Home") }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HostHomeScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToAddStation: () -> Unit,
    onNavigateToStationList: () -> Unit,
    onNavigateToLiveSession: () -> Unit,
    onNavigateToEarnings: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text("Host Dashboard", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onBackToRoleSelection) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dashboard Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Welcome back, Host!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Manage your charging stations and track your earnings.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
            }

            // Quick Actions Grid
            Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HostActionCard(
                    title = "Add Station",
                    icon = Icons.Default.Add,
                    onClick = onNavigateToAddStation,
                    modifier = Modifier.weight(1f)
                )
                HostActionCard(
                    title = "Manage Stations",
                    icon = Icons.Default.EvStation,
                    onClick = onNavigateToStationList,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HostActionCard(
                    title = "Live Sessions",
                    icon = Icons.Default.Bolt,
                    onClick = onNavigateToLiveSession,
                    modifier = Modifier.weight(1f)
                )
                HostActionCard(
                    title = "Earnings",
                    icon = Icons.Default.AttachMoney,
                    onClick = onNavigateToEarnings,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Delete Account Button
            Button(
                onClick = { /* Handle Delete Account */ },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Account", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HostActionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.aspectRatio(1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AddChargingStationScreen(
    viewModel: ChargeMateViewModel,
    navController: androidx.navigation.NavController,
    stationId: String? = null,
    onNavigateToPicker: () -> Unit,
    onSubmitSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val station = remember(stationId) { 
        if (stationId != null) viewModel.stations.value.find { it.id == stationId } else null 
    }

    var name by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.stationName ?: "") }
    var address by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.address ?: "") }
    var priceStr by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.pricePerKwh?.toString() ?: "") }
    var description by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.description ?: "") }
    
    val allAmenities = listOf("Parking", "Restroom", "Waiting Area", "Security/CCTV", "Covered", "Food Nearby", "WiFi")
    var selectedAmenities by androidx.compose.runtime.remember(stationId) { mutableStateOf(station?.amenities?.toSet() ?: setOf<String>()) }
    
    var is24x7 by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.is24x7 ?: true) }
    var openTime by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.openTime ?: "09:00") }
    var closeTime by androidx.compose.runtime.saveable.rememberSaveable(stationId) { mutableStateOf(station?.closeTime ?: "18:00") }
    
    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    val lat by savedStateHandle?.getStateFlow<Double?>("selected_latitude", null)?.collectAsState() ?: remember { mutableStateOf(null as Double?) }
    val lng by savedStateHandle?.getStateFlow<Double?>("selected_longitude", null)?.collectAsState() ?: remember { mutableStateOf(null as Double?) }
    
    var finalLat by remember(lat, station) { mutableStateOf(lat ?: station?.latitude ?: 0.0) }
    var finalLng by remember(lng, station) { mutableStateOf(lng ?: station?.longitude ?: 0.0) }
    
    val context = LocalContext.current

    Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(if (stationId != null) "Edit Station" else "Add New Station") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Station Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Station Name") },
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.OutlinedTextField(
                value = priceStr,
                onValueChange = { priceStr = it },
                label = { Text("Price per kWh ($)") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Finding Instructions (e.g., Gate 2, left)") },
                modifier = Modifier.fillMaxWidth()
            )
            
            // Amenities
            Text("Amenities", style = MaterialTheme.typography.labelLarge)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(modifier = Modifier.width(4.dp)) }
                items(allAmenities.size) { index ->
                    val amenity = allAmenities[index]
                    androidx.compose.material3.FilterChip(
                        selected = selectedAmenities.contains(amenity),
                        onClick = {
                            selectedAmenities = if (selectedAmenities.contains(amenity)) {
                                selectedAmenities - amenity
                            } else {
                                selectedAmenities + amenity
                            }
                        },
                        label = { Text(amenity) }
                    )
                }
            }
            
            // Operating Hours
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Available 24/7", modifier = Modifier.weight(1f))
                androidx.compose.material3.Switch(checked = is24x7, onCheckedChange = { is24x7 = it })
            }
            
            if (!is24x7) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.OutlinedTextField(
                        value = openTime,
                        onValueChange = { openTime = it },
                        label = { Text("Open (HH:mm)") },
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = closeTime,
                        onValueChange = { closeTime = it },
                        label = { Text("Close (HH:mm)") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            
            // Photos (Coming Soon)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Image, contentDescription = "Photos")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Photo uploads coming soon! (Awaiting backend storage support)", style = MaterialTheme.typography.bodyMedium)
                }
            }
            
            if (lat != null && lng != null) {
                Text("Selected Location: Lat: %.4f, Lng: %.4f".format(lat, lng), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            } else {
                Text("No location selected yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            
            Button(
                onClick = onNavigateToPicker,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (lat != null && lng != null) "Change Location on Map" else "Pick Location on Map")
            }
            
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    if (name.isBlank() || address.isBlank() || priceStr.isBlank()) {
                        Toast.makeText(context, "Please fill required details", Toast.LENGTH_SHORT).show()
                    } else {
                        val price = priceStr.toDoubleOrNull() ?: 0.0
                        if (stationId != null) {
                            viewModel.updateStationDetails(
                                stationId = stationId,
                                name = name,
                                address = address,
                                pricePerKwh = price,
                                chargerType = station?.chargerType ?: "Type 2",
                                powerKw = station?.powerKw ?: 11.0,
                                imageUrl = station?.imageUrl,
                                latitude = finalLat,
                                longitude = finalLng,
                                description = description.takeIf { it.isNotBlank() },
                                photos = station?.photos,
                                amenities = selectedAmenities.toList(),
                                is24x7 = is24x7,
                                openTime = if (is24x7) null else openTime,
                                closeTime = if (is24x7) null else closeTime,
                                status = null, // Let the backend decide -- editing a live station queues a review, it does not reset it to draft
                                onResult = { result ->
                                    Toast.makeText(
                                        context,
                                        result.message ?: "Station updated.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    if (result.success) onSubmitSuccess()
                                }
                            )
                        } else {
                            viewModel.addStation(
                                name = name,
                                address = address,
                                pricePerKwh = price,
                                latitude = finalLat,
                                longitude = finalLng,
                                description = description.takeIf { it.isNotBlank() },
                                photos = emptyList(), // Backend upload pending
                                amenities = selectedAmenities.toList(),
                                is24x7 = is24x7,
                                openTime = if (is24x7) null else openTime,
                                closeTime = if (is24x7) null else closeTime,
                                status = "DRAFT",
                                onResult = {
                                    onSubmitSuccess()
                                }
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (stationId != null) "Update Station" else "Submit & Add Station")
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HostStationListScreen(
    viewModel: ChargeMateViewModel,
    navController: androidx.navigation.NavController,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text("Manage Stations") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }
            )
        }
    ) { paddingValues ->
        val stations by viewModel.stations.collectAsState()
        val hostStations = stations.filter { it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") }
        android.util.Log.d("HostStationListScreen", "stations count: ${stations.size}")
        android.util.Log.d("HostStationListScreen", "hostStations count: ${hostStations.size}, viewModel.hostId: ${viewModel.hostId.value}")
        
        if (hostStations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Text("You don't have any stations yet.", color = Color.Gray)
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(hostStations.size) { index ->
                    val station = hostStations[index]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(station.stationName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(station.address, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Price: $${station.pricePerKwh}/kWh", style = MaterialTheme.typography.labelMedium)
                                    val statusText = when (station.status) {
                                        "DRAFT" -> "Draft"
                                        "PENDING_REVIEW" -> "Under Review"
                                        "REJECTED" -> "Rejected"
                                        else -> if (station.isAvailable) "Live" else "Unavailable"
                                    }
                                    val statusColor = when (station.status) {
                                        "DRAFT" -> Color.Gray
                                        "PENDING_REVIEW" -> Color(0xFFFF9800)
                                        "REJECTED" -> Color(0xFFF44336)
                                        else -> if (station.isAvailable) Color(0xFF4CAF50) else Color(0xFFF44336)
                                    }
                                    Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)

                                    if (station.status == "REJECTED" && !station.rejectionReason.isNullOrBlank()) {
                                        Text(
                                            "Not approved: ${station.rejectionReason}",
                                            color = Color(0xFFF44336),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }

                                    if (station.status == "PUBLISHED" && station.pendingRevision != null) {
                                        Text(
                                            "Edit pending review",
                                            color = Color(0xFFFF9800),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { navController.navigate("edit_station_form/${station.id}") },
                                        modifier = Modifier.padding(end = 8.dp)
                                    ) {
                                        Text("Edit")
                                    }
                                    if (station.status == "DRAFT" || station.status == "REJECTED") {
                                        val canPublish = station.stationName.isNotBlank() &&
                                                         station.address.isNotBlank() &&
                                                         station.chargerType.isNotBlank() &&
                                                         station.powerKw > 0.0 &&
                                                         station.pricePerKwh > 0.0 &&
                                                         station.latitude != 0.0 &&
                                                         station.longitude != 0.0
                                        
                                        val context = LocalContext.current
                                        Button(
                                            onClick = {
                                                viewModel.publishStation(station.id) { result ->
                                                    result.onSuccess {
                                                        Toast.makeText(context, "Station submitted for review!", Toast.LENGTH_SHORT).show()
                                                    }.onFailure { err ->
                                                        Toast.makeText(context, err.message ?: "Failed to publish", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            },
                                            enabled = canPublish,
                                            modifier = Modifier.padding(end = 8.dp)
                                        ) {
                                            Text("Submit for Review")
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteStation(station.id) },
                                        modifier = Modifier.size(36.dp).align(Alignment.CenterVertically)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Station", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}