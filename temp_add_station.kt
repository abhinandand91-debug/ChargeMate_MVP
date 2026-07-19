@Composable
fun AddChargingStationScreen(
    viewModel: ChargeMateViewModel,
    navController: androidx.navigation.NavController,
    onNavigateToPicker: () -> Unit,
    onSubmitSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var currentStep by rememberSaveable { mutableStateOf(1) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    var showConfirmation by rememberSaveable { mutableStateOf(false) }

    // Step 1 State
    var selectedCurrentType by rememberSaveable { mutableStateOf("AC") }
    var powerKw by rememberSaveable { mutableStateOf(7f) }
    var selectedPlugTypes by rememberSaveable { mutableStateOf(setOf("Type 2")) }
    
    val currentTypes = listOf("AC", "DC")
    val plugOptions = listOf("Type 2", "CCS2", "GB/T", "CHAdeMO", "Wall Socket")

    // Step 2 State
    val navBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = navBackStackEntry?.savedStateHandle
    val selectedLatitude = savedStateHandle?.getStateFlow<Double?>("selected_latitude", null)?.collectAsState()?.value
    val selectedLongitude = savedStateHandle?.getStateFlow<Double?>("selected_longitude", null)?.collectAsState()?.value
    
    var address by rememberSaveable { mutableStateOf("") }
    var parkingInstructions by rememberSaveable { mutableStateOf("") }

    // Step 3 State
    var photos by rememberSaveable { mutableStateOf(listOf<String>("", "", "", "")) }
    val galleryLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val emptyIndex = photos.indexOfFirst { it.isEmpty() }
            if (emptyIndex != -1) {
                val newPhotos = photos.toMutableList()
                newPhotos[emptyIndex] = uri.toString()
                photos = newPhotos
            }
        }
    }

    // Step 4 State
    var pricePerKwh by rememberSaveable { mutableStateOf("10.0") }
    var availableNow by rememberSaveable { mutableStateOf(true) }

    val canGoNext = when (currentStep) {
        1 -> selectedPlugTypes.isNotEmpty()
        2 -> address.isNotBlank() && selectedLatitude != null
        3 -> photos.any { it.isNotEmpty() }
        4 -> pricePerKwh.toDoubleOrNull() != null && pricePerKwh.toDouble() > 0
        else -> true
    }

    if (showConfirmation) {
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
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Color.White).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (currentStep > 1) currentStep-- else onBack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F2650))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "List My Charger",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F2650)
                    )
                }
                LinearProgressIndicator(
                    progress = { currentStep / 4f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF1955A5),
                    trackColor = Color(0xFFE2E8F0)
                )
                Text(
                    text = "Step $currentStep of 4",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray,
                    modifier = Modifier.padding(start = 24.dp, top = 8.dp)
                )
            }
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (currentStep < 4) {
                            currentStep++
                        } else {
                            if (canGoNext) {
                                isSubmitting = true
                                val finalName = "Host Charger" // Fallback or could ask in step 1/2
                                val finalPrice = pricePerKwh.toDoubleOrNull() ?: 10.0
                                val finalImage = photos.firstOrNull { it.isNotEmpty() } ?: "https://images.unsplash.com/photo-1593941707882-a5bba14938c7?w=500&auto=format&fit=crop&q=60"
                                viewModel.addStation(
                                    name = "$address Charger",
                                    address = address,
                                    pricePerKwh = finalPrice,
                                    chargerType = selectedCurrentType + " " + selectedPlugTypes.joinToString(","),
                                    powerKw = powerKw.toDouble(),
                                    latitude = selectedLatitude ?: 18.5204,
                                    longitude = selectedLongitude ?: 73.8567,
                                    imageUrl = finalImage,
                                    onResult = {
                                        isSubmitting = false
                                        showConfirmation = true
                                    }
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(24.dp).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2650)),
                    enabled = canGoNext && !isSubmitting
                ) {
                    if (isSubmitting) {
                        androidx.compose.material3.CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(if (currentStep < 4) "Continue" else "List My Charger", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            when (currentStep) {
                1 -> {
                    Text("Charger Details", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                    
                    // AC/DC Selection
                    Text("Charger Type", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        currentTypes.forEach { type ->
                            val isSelected = selectedCurrentType == type
                            Card(
                                modifier = Modifier.weight(1f).height(80.dp).clickable { selectedCurrentType = type },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFFE0E7FF) else Color.White),
                                border = if (isSelected) BorderStroke(2.dp, Color(0xFF4338CA)) else BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(type, fontWeight = FontWeight.Bold, color = if (isSelected) Color(0xFF4338CA) else Color(0xFF64748B))
                                }
                            }
                        }
                    }

                    // Power Rating
                    Text("Power Rating: ${powerKw.toInt()} kW", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    Slider(
                        value = powerKw,
                        onValueChange = { powerKw = it },
                        valueRange = 3f..350f,
                        steps = 347,
                        colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Color(0xFF1955A5), activeTrackColor = Color(0xFF1955A5))
                    )

                    // Plug Type
                    Text("Plug Type (Select all that apply)", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    com.google.accompanist.flowlayout.FlowRow(
                        mainAxisSpacing = 8.dp,
                        crossAxisSpacing = 8.dp,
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
                    }
                }
                2 -> {
                    Text("Location", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                    
                    Text("Pin Location", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    Card(
                        modifier = Modifier.fillMaxWidth().height(200.dp).clickable { onNavigateToPicker() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE2E8F0))
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (selectedLatitude != null && selectedLongitude != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.LocationOn, contentDescription = "Pinned", tint = Color.Red, modifier = Modifier.size(48.dp))
                                    Text("Location Selected", color = Color(0xFF0F2650), fontWeight = FontWeight.Bold)
                                    Text("Tap to edit", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Map, contentDescription = "Map", tint = Color.Gray, modifier = Modifier.size(48.dp))
                                    Text("Tap to set on map", color = Color.DarkGray, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Full Address") },
                        placeholder = { Text("e.g. 123 Green Way, Bangalore") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = parkingInstructions,
                        onValueChange = { parkingInstructions = it },
                        label = { Text("Parking Instructions (Optional)") },
                        placeholder = { Text("e.g. Gate 2, first slot on the left") },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 3
                    )
                }
                3 -> {
                    Text("Photos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                    Text("Add clear photos of the charger and parking spot.", color = Color.Gray)
                    
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            PhotoUploadSlot(photoUrl = photos[0], label = "Close-up", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = photos.toMutableList(); p[0] = ""; photos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                            PhotoUploadSlot(photoUrl = photos[1], label = "Parking Spot", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = photos.toMutableList(); p[1] = ""; photos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            PhotoUploadSlot(photoUrl = photos[2], label = "Access Point", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = photos.toMutableList(); p[2] = ""; photos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                            PhotoUploadSlot(photoUrl = photos[3], label = "Optional", onUpload = { galleryLauncher.launch("image/*") }, onRemove = { val p = photos.toMutableList(); p[3] = ""; photos = p }, modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
                4 -> {
                    Text("Pricing & Availability", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                    
                    Text("Rate (₹/kWh)", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    OutlinedTextField(
                        value = pricePerKwh,
                        onValueChange = { pricePerKwh = it },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Text("💡 Most hosts nearby charge ₹8-12/kWh", style = MaterialTheme.typography.bodySmall, color = Color(0xFF10B981))
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Availability", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Available Now", color = Color(0xFF1E293B), fontWeight = FontWeight.Medium)
                        Switch(
                            checked = availableNow,
                            onCheckedChange = { availableNow = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF10B981), checkedTrackColor = Color(0xFF10B981).copy(alpha = 0.5f))
                        )
                    }

                    if (!availableNow) {
                        Text("Schedule Hours (Weekly)", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B), modifier = Modifier.padding(top = 16.dp))
                        // Mock grid for weekly scheduling
                        Card(modifier = Modifier.fillMaxWidth().height(150.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, Color(0xFFE2E8F0))) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Interactive Calendar Grid\n(Tap & drag to select hours)", color = Color.Gray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoUploadSlot(photoUrl: String, label: String, onUpload: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.clickable { if (photoUrl.isEmpty()) onUpload() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE2E8F0)),
        border = BorderStroke(1.dp, Color.LightGray)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (photoUrl.isNotEmpty()) {
                coil.compose.AsyncImage(
                    model = photoUrl,
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).background(Color.Black.copy(alpha=0.5f), CircleShape).size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add $label", tint = Color.Gray, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(label, color = Color.DarkGray, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
