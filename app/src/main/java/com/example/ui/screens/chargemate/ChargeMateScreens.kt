package com.example.ui.screens.chargemate

import android.widget.Toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Currency
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ChargeMateRoute
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.ChargingStation
import com.example.ui.viewmodel.ChargeMateRole
import com.example.ui.viewmodel.ChargeMateViewModel

// Success themed colors
fun successContainerColors(): Color = Color(0xFFE8F5E9)
fun successContentColors(): Color = Color(0xFF2E7D32)

// Always return Rupees currency symbol (₹)
fun getCurrencySymbol(): String {
    return "₹"
}

private fun getRemainingOccupiedTimeText(booking: ChargingBooking?): String {
    if (booking == null) return "Occupied"
    val createdAtStr = booking.createdAt ?: return "Occupied (${booking.selectedHours} hrs)"
    return try {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val createdDate = format.parse(createdAtStr) ?: return "Occupied (${booking.selectedHours} hrs)"
        val totalMillis = (booking.selectedHours * 60 * 60 * 1000).toLong()
        val endDateMillis = createdDate.time + totalMillis
        val remainingMillis = endDateMillis - System.currentTimeMillis()
        
        if (remainingMillis <= 0) {
            "Ending shortly"
        } else {
            val remainingMinutes = remainingMillis / (60 * 1000)
            if (remainingMinutes < 60) {
                "$remainingMinutes m left"
            } else {
                val hours = remainingMinutes / 60
                val mins = remainingMinutes % 60
                "${hours}h ${mins}m left"
            }
        }
    } catch (e: Exception) {
        "Occupied (${booking.selectedHours} hrs)"
    }
}

// ==========================================
// 0. SERVER AUTHENTICATION LOGIN SCREEN (REQUIRED FOR SECURE SERVER AUTH ONLY)
// ==========================================
@Composable
fun LoginScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToDriver: () -> Unit,
    onNavigateToHost: () -> Unit
) {
    var selectedRole by remember { mutableStateOf(ChargeMateRole.DRIVER) }
    var email by remember { mutableStateOf(if (BuildConfig.DEBUG) "driver@chargemate.com" else "") }
    var password by remember { mutableStateOf(if (BuildConfig.DEBUG) "password" else "") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    val isAuthenticating by viewModel.isAuthenticating.collectAsState()
    val authError by viewModel.authError.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // High-fidelity App Logo with glowing double-layer shadow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                // outer glow
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                // inner container
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                )
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .border(
                            1.5.dp, 
                            MaterialTheme.colorScheme.primaryContainer, 
                            shape = RoundedCornerShape(20.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "ChargeMate Logo",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Welcome to ChargeMate",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Find, Book & Charge EV Anywhere",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }

            // Segmented Role Selector Card with highly responsive visual highlight
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { 
                            selectedRole = ChargeMateRole.DRIVER 
                            if (BuildConfig.DEBUG) {
                                email = "driver@chargemate.com"
                                password = "password"
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_select_driver"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRole == ChargeMateRole.DRIVER) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                Color.Transparent,
                            contentColor = if (selectedRole == ChargeMateRole.DRIVER) 
                                MaterialTheme.colorScheme.onPrimary 
                            else 
                                MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = if (selectedRole == ChargeMateRole.DRIVER) 
                            ButtonDefaults.buttonElevation(defaultElevation = 2.dp) 
                        else 
                            ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = "Driver",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("EV Driver", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { 
                            selectedRole = ChargeMateRole.HOST 
                            if (BuildConfig.DEBUG) {
                                email = "host@chargemate.com"
                                password = "password"
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_select_host"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRole == ChargeMateRole.HOST) 
                                MaterialTheme.colorScheme.primary 
                            else 
                                Color.Transparent,
                            contentColor = if (selectedRole == ChargeMateRole.HOST) 
                                MaterialTheme.colorScheme.onPrimary 
                            else 
                                MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = if (selectedRole == ChargeMateRole.HOST) 
                            ButtonDefaults.buttonElevation(defaultElevation = 2.dp) 
                        else 
                            ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddBusiness,
                            contentDescription = "Host",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Host", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Input fields
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    placeholder = { 
                        Text(
                            if (selectedRole == ChargeMateRole.DRIVER) 
                                "driver@chargemate.com" 
                            else 
                                "host@chargemate.com"
                        ) 
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Email Icon"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    placeholder = { Text("••••••••") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock Icon"
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            }

            // Real-time backend server toggle configuration
            val useLiveServer by viewModel.useLiveServer.collectAsState()
            val liveServerUrl by viewModel.liveServerUrl.collectAsState()
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (useLiveServer) 
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) 
                    else 
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                ),
                border = BorderStroke(
                    1.dp, 
                    if (useLiveServer) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) 
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (useLiveServer) Icons.Default.Wifi else Icons.Default.WifiOff,
                                contentDescription = "Server Connection Status",
                                tint = if (useLiveServer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text(
                                    text = "Live Backend Mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (useLiveServer) "Connecting to $liveServerUrl" else "Using local offline mock",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = useLiveServer,
                            onCheckedChange = { viewModel.setUseLiveServer(it) },
                            modifier = Modifier.testTag("auth_live_server_switch")
                        )
                    }

                    if (useLiveServer) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            OutlinedTextField(
                                value = liveServerUrl,
                                onValueChange = { viewModel.setLiveServerUrl(it) },
                                label = { Text("Mock Server Base URL") },
                                placeholder = { Text("e.g. http://10.0.2.2:3000") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_live_server_url_input"),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Use http://10.0.2.2:3000 for standard local Android emulator. For physical device, use your PC's local IP (e.g. http://192.168.1.50:3000).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (authError != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = authError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }



            Spacer(modifier = Modifier.height(10.dp))

            // Action submit button with dynamic progress Indicator
            Button(
                onClick = {
                    viewModel.loginWithServer(
                        email = email,
                        password = password,
                        role = selectedRole,
                        onResult = { success ->
                            if (success) {
                                if (selectedRole == ChargeMateRole.DRIVER) {
                                    onNavigateToDriver()
                                } else {
                                    onNavigateToHost()
                                }
                            }
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("auth_submit_button"),
                enabled = !isAuthenticating && email.isNotBlank() && password.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isAuthenticating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = "Log In",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
// ==========================================
// 2. DRIVER HOME/DASHBOARD SCREEN
// ==========================================
@Composable
fun DriverHomeScreen(
    viewModel: ChargeMateViewModel,
    onSelectStation: (String) -> Unit,
    onNavigateToScanner: () -> Unit,
    onNavigateToMap: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    var searchTxt by remember { mutableStateOf("") }

    val filtered = remember(stations, searchTxt) {
        if (searchTxt.isEmpty()) stations else {
            stations.filter {
                it.stationName.contains(searchTxt, ignoreCase = true) ||
                        it.address.contains(searchTxt, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToRoleSelection,
                            modifier = Modifier.testTag("driver_back_to_role")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "Driver Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    var showTopUpDialog by remember { mutableStateOf(false) }

                    if (showTopUpDialog) {
                        AlertDialog(
                            onDismissRequest = { showTopUpDialog = false },
                            title = { Text("Top Up Wallet", fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Text(
                                        text = "Add funds to your driver wallet to book premium chargers. Select an amount:",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(10.0, 25.0, 50.0, 100.0).forEach { amount ->
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.topUpWallet(amount)
                                                    showTopUpDialog = false
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.primary
                                                )
                                            ) {
                                                Text("${getCurrencySymbol()}${amount.toInt()}", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    
                                    // High-fidelity Sandbox Payment Disclaimer Badge
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = "Sandbox Disclaimer",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "This is a secure Sandbox/MVP environment. Real credit cards or bank accounts are not processed. No real-world currency will be charged.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showTopUpDialog = false }) {
                                    Text("Close")
                                }
                            }
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { showTopUpDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "Wallet",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            val walletBalance by viewModel.driverWalletBalance.collectAsState()
                            Text(
                                text = "${getCurrencySymbol()}${String.format("%.2f", walletBalance)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search field + Map view button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = searchTxt,
                    onValueChange = { searchTxt = it },
                    placeholder = { Text("Search by name or address") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("driver_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                IconButton(
                    onClick = onNavigateToMap,
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("driver_navigate_to_map"),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = "Show Map",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // High-fidelity Quick Action banner for QR Scanning with premium gradient
            Card(
                onClick = onNavigateToScanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_qr_button")
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                            )
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent // overlay over gradient background below
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                            )
                                        ),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Scan Icon",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ready to Recharge?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Scan the QR code printed on the station connector to link and start power delivery instantly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Button(
                            onClick = onNavigateToScanner,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("scan_qr_to_start_charging_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = "Scan icon")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Scan QR to Start Charging",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Text(
                text = "Nearby Charging Stations",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = "No Results",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "No stations match your criteria",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered) { station ->
                        val occupiedBooking = bookings.find { it.stationId == station.id && it.bookingStatus == "APPROVED" }
                        val isAvailable = occupiedBooking == null

                        Card(
                            onClick = { onSelectStation(station.id) },
                            enabled = isAvailable,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("station_card_${station.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isAvailable) MaterialTheme.colorScheme.surface 
                                                 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isAvailable) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                                    .then(if (!isAvailable) Modifier.alpha(0.6f) else Modifier),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Charger Photo Thumbnail
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!station.imageUrl.isNullOrEmpty()) {
                                        coil.compose.AsyncImage(
                                            model = station.imageUrl,
                                            contentDescription = "Station Photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.EvStation,
                                            contentDescription = "EV Station Icon",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = station.stationName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = station.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            color = if (isAvailable) successContainerColors() else MaterialTheme.colorScheme.errorContainer,
                                            contentColor = if (isAvailable) successContentColors() else MaterialTheme.colorScheme.onErrorContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (isAvailable) "Available" else getRemainingOccupiedTimeText(occupiedBooking),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Bolt,
                                                contentDescription = "charging connector",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${station.chargerType} • ${station.powerKw} kW",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = "${getCurrencySymbol()}${String.format("%.2f", station.pricePerHour)}/hr",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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

// ==========================================
// 3. QR SCANNER PLACEHOLDER SCREEN
// ==========================================
@Composable
fun QRScannerPlaceholderScreen(
    viewModel: ChargeMateViewModel,
    onStationScanned: (String) -> Unit,
    onBack: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    var busyStationWarningName by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val translationY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 280f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam"
    )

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
                    text = "The manless charging station \"${busyStationWarningName}\" is currently delivering power to another vehicle.\n\nOur real-time server status check reports that this IoT relay is locked. To prevent double-charging conflicts, please wait for their session to complete or select an empty charger on the home map.",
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
            .background(Color(0xFF121212))
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "QR Scan Charger",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            // Animated Scanner Viewfinder
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .offset(y = translationY.dp)
                        .background(Color.Green)
                )

                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Simulated QR Code",
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .size(130.dp)
                        .align(Alignment.Center)
                )
            }

            Text(
                text = "Point camera at any ChargeMate QR code pasted on the physical connector.",
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Dynamic Charger Scanner Simulations List
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E1E1E)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF333333))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SIMULATE REGISTERED QR CODES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    if (stations.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No registered stations found on server.",
                                color = Color.Gray,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(stations) { station ->
                                val isBusy = !station.isAvailable
                                ElevatedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isValidating) {
                                            isValidating = true
                                            coroutineScope.launch {
                                                val response = viewModel.activeRepository.validateQRCode(station.id)
                                                isValidating = false
                                                if (response == null) {
                                                    validationErrorMessage = "Unregistered QR Code: The scanned QR code does not match any registered ChargeMate IoT connectors."
                                                } else if (!response.isAvailable) {
                                                    busyStationWarningName = response.stationName
                                                } else {
                                                    onStationScanned(station.id)
                                                }
                                            }
                                        }
                                        .testTag("scan_simulate_${station.id}"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isBusy) Color(0xFF2A1C1C) else Color(0xFF1C2A1C)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = station.stationName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Connector: ${station.chargerType} (${station.powerKw}kW)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.LightGray
                                            )
                                        }

                                        Surface(
                                            color = if (isBusy) Color(0xFFE57373) else Color(0xFF81C784),
                                            contentColor = Color.Black,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isBusy) Icons.Default.Lock else Icons.Default.QrCode,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (isBusy) "Busy (Relay Locked)" else "Scan QR",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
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
    }
}

// ==========================================
// 4. CHARGING TIME SELECTION SCREEN
// ==========================================
@Composable
fun ChargingTimeSelectionScreen(
    viewModel: ChargeMateViewModel,
    stationId: String,
    onNavigateToPreview: (String, Double) -> Unit,
    onBack: () -> Unit
) {
    val station = remember(stationId) { viewModel.repository.getStationById(stationId) }
    var selectedHours by remember { mutableStateOf(1.0) }

    LaunchedEffect(stationId) {
        viewModel.createHoldBooking(stationId) { success ->
            android.util.Log.d("ChargingTimeSelectionScreen", "Created HOLD booking: success=$success")
        }
    }

    if (station == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Station not found")
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    val options = remember {
        listOf(
            Triple("30 minutes", 0.5, "Quick top-up"),
            Triple("1 hour", 1.0, "Standard charge"),
            Triple("2 hours", 2.0, "Deep recharge"),
            Triple("3 hours", 3.0, "High battery fill"),
            Triple("4 hours", 4.0, "Full charge")
        )
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("time_selection_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Select Charging Hours",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Station Info Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = station.stationName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = station.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Station Hourly Rate",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${getCurrencySymbol()}${String.format("%.2f", station.pricePerHour)}/hr",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!station.isAvailable) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Occupied warning",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column {
                                    Text(
                                        text = "Station Currently Occupied",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "The IoT power relay is active and locked for another driver. Charging cannot be started.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Duration Selection Area
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose Charging Duration",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )

                options.forEach { (label, valHrs, desc) ->
                    val isSelected = selectedHours == valHrs
                    val cardBg = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    val borderStroke = if (isSelected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedHours = valHrs }
                            .testTag("time_option_${valHrs.toString().replace('.', '_')}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = cardBg
                        ),
                        border = borderStroke
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedHours = valHrs }
                                )
                                Column {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            var customHoursInput by remember(selectedHours) { mutableStateOf(selectedHours.toString()) }

            OutlinedTextField(
                value = customHoursInput,
                onValueChange = { newVal ->
                    customHoursInput = newVal
                    val parsed = newVal.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        selectedHours = parsed
                    }
                },
                label = { Text("Display or customize hours") },
                placeholder = { Text("e.g. 1.5") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_hours_text_field"),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = "Time icon"
                    )
                },
                trailingIcon = {
                    Text(
                        text = "Hours",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 12.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            )

            // Estimate and Live Math Display
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Estimated Total",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$selectedHours hrs × ${getCurrencySymbol()}${String.format("%.2f", station.pricePerHour)}/hr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${getCurrencySymbol()}${String.format("%.2f", selectedHours * station.pricePerHour)}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("live_amount_text")
                    )
                }

                Button(
                    onClick = {
                        viewModel.selectHours(selectedHours)
                        onNavigateToPreview(stationId, selectedHours)
                    },
                    enabled = station.isAvailable,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("continue_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (station.isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    )
                ) {
                    val btnText = if (station.isAvailable) "Continue" else "Station already in use"
                    val btnIcon = if (station.isAvailable) Icons.Default.ArrowForward else Icons.Default.Lock
                    Text(btnText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(btnIcon, contentDescription = "Next")
                }
            }
        }
    }
}

// ==========================================
// 5. CHARGING AMOUNT PREVIEW SCREEN
// ==========================================
@Composable
fun ChargingAmountPreviewScreen(
    viewModel: ChargeMateViewModel,
    stationId: String,
    hours: Double,
    onNavigateToSummary: (String) -> Unit,
    onBack: () -> Unit
) {
    val station = remember(stationId) { viewModel.repository.getStationById(stationId) }
    val bookingError by viewModel.bookingError.collectAsState()

    if (bookingError != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearBookingError() },
            title = { Text("Booking Conflict Detected", fontWeight = FontWeight.Bold) },
            text = { Text(bookingError ?: "This station is currently unavailable or already booked by another driver.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearBookingError() }) {
                    Text("OK")
                }
            }
        )
    }

    if (station == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Station details not found")
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    val totalCost = hours * station.pricePerHour

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("amount_preview_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Confirm Booking Details",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "BILLING DETAILS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Selected Charger", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(station.stationName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Station Location", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(station.address, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Rate per Hour", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${getCurrencySymbol()}${String.format("%.2f", station.pricePerHour)}/hr", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Duration", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$hours hr${if (hours > 1) "s" else ""}", fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Bill Amount",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${getCurrencySymbol()}${String.format("%.2f", totalCost)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = successContainerColors()
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Ready",
                            tint = successContentColors()
                        )
                        Column {
                            Text(
                                "Payment Guaranteed via Balance",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = successContentColors()
                            )
                            Text(
                                "Your driver wallet balance (${getCurrencySymbol()}50.00) is locked to fund this checkout.",
                                style = MaterialTheme.typography.labelSmall,
                                color = successContentColors().copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            var showConfirmationDialog by remember { mutableStateOf(false) }

            if (showConfirmationDialog) {
                AlertDialog(
                    onDismissRequest = { showConfirmationDialog = false },
                    title = { Text("Confirm Charging Reservation", fontWeight = FontWeight.Bold) },
                    text = {
                        Text("You are reserving ${station.stationName} for $hours hour(s). The total amount of ${getCurrencySymbol()}${String.format("%.2f", totalCost)} will be reserved from your driver wallet balance.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showConfirmationDialog = false
                                viewModel.createBooking(
                                    stationId = stationId,
                                    driverId = viewModel.driverId.value,
                                    hours = hours,
                                    price = station.pricePerHour,
                                    onResult = { booking ->
                                        viewModel.approveBooking(booking.id)
                                        onNavigateToSummary(booking.id)
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Confirm")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showConfirmationDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Button(
                onClick = {
                    showConfirmationDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("submit_booking_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "Authorize & Confirm Charging Session",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

// ==========================================
// 6. CHARGING SUMMARY SCREEN
// ==========================================
@Composable
fun ChargingSummaryScreen(
    viewModel: ChargeMateViewModel,
    bookingId: String,
    onNavigateBackToHome: () -> Unit
) {
    val bookings by viewModel.bookings.collectAsState()
    val booking = remember(bookings, bookingId) { bookings.find { it.id == bookingId } }

    if (booking == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Booking record not found")
            Button(onClick = onNavigateBackToHome) { Text("Go Home") }
        }
        return
    }

    val station = remember(booking) { viewModel.repository.getStationById(booking.stationId) }

    var isSimulating by remember { mutableStateOf(false) }
    var simulationProgress by remember { mutableFloatStateOf(0f) }
    var currentSimulationStep by remember { mutableFloatStateOf(0.002f) } // Default to realistic slower charging

    val chargerPower = station?.powerKw ?: 11.0
    val totalKwhExpected = booking.selectedHours * chargerPower

    LaunchedEffect(isSimulating, currentSimulationStep) {
        if (isSimulating) {
            while (simulationProgress < 1f) {
                delay(200)
                simulationProgress = (simulationProgress + currentSimulationStep).coerceAtMost(1f)
            }
            viewModel.completeBooking(bookingId)
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = onNavigateBackToHome,
                    modifier = Modifier.testTag("summary_back_home_button")
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSimulating) "Charging Simulation" else "Booking Receipt",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSimulating) {
                    // LIVE CHARGING PROGRESS PANEL
                    val totalSeconds = (booking.selectedHours * 3600).toInt()
                    val remainingSeconds = ((1f - simulationProgress) * totalSeconds).toInt()
                    val elapsedSeconds = (simulationProgress * totalSeconds).toInt()

                    val rHours = remainingSeconds / 3600
                    val rMinutes = (remainingSeconds % 3600) / 60
                    val rSecs = remainingSeconds % 60

                    val eHours = elapsedSeconds / 3600
                    val eMinutes = (elapsedSeconds % 3600) / 60
                    val eSecs = elapsedSeconds % 60

                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { simulationProgress },
                            modifier = Modifier.size(130.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 8.dp,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Timer Icon",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format("%02d:%02d:%02d", rHours, rMinutes, rSecs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = if (simulationProgress < 1f) "Simulating Session Time..." else "Simulation Time Completed!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (simulationProgress < 1f) MaterialTheme.colorScheme.primary else successContentColors()
                    )

                    // Real-time speed controller during active charging simulation
                    if (simulationProgress < 1f) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "CHARGING SIMULATION SPEED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        Triple("Real-Time", 0.0005f, "realistic"),
                                        Triple("10x Speed", 0.005f, "10x"),
                                        Triple("50x Warp", 0.03f, "50x")
                                    ).forEach { (label, step, tag) ->
                                        val isSelected = currentSimulationStep == step
                                        Card(
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                                else MaterialTheme.colorScheme.surface
                                            ),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { currentSimulationStep = step }
                                                .testTag("sim_speed_$tag")
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .padding(vertical = 8.dp)
                                                    .align(Alignment.CenterHorizontally)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "LIVE SESSION METRICS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Connector Type", style = MaterialTheme.typography.bodyMedium)
                                Text(station?.chargerType ?: "Type 2", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Charging Speed", style = MaterialTheme.typography.bodyMedium)
                                Text("${chargerPower} kW", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Simulated Duration", style = MaterialTheme.typography.bodyMedium)
                                Text("${booking.selectedHours} Hours", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Simulated Time Elapsed", style = MaterialTheme.typography.bodyMedium)
                                Text(String.format("%02d:%02d:%02d", eHours, eMinutes, eSecs), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Simulated Time Remaining", style = MaterialTheme.typography.bodyMedium)
                                Text(String.format("%02d:%02d:%02d", rHours, rMinutes, rSecs), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                } else {
                    // Success Illustration / Icon
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                color = if (booking.bookingStatus == "CANCELLED") MaterialTheme.colorScheme.errorContainer
                                        else MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (booking.bookingStatus == "CANCELLED") Icons.Default.Close
                                          else Icons.Default.CheckCircle,
                            contentDescription = "Status Icon",
                            tint = if (booking.bookingStatus == "CANCELLED") MaterialTheme.colorScheme.error
                                   else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(64.dp)
                        )
                    }

                    Text(
                        text = when (booking.bookingStatus) {
                            "COMPLETED" -> "Session Completed!"
                            "CANCELLED" -> "Booking Cancelled"
                            else -> "Booking Confirmed!"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (booking.bookingStatus == "CANCELLED") MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = when (booking.bookingStatus) {
                            "COMPLETED" -> "Your simulated session time has completed. Payment is processed securely!"
                            "CANCELLED" -> "This charging reservation has been cancelled. Any locked funds have been fully returned to your wallet balance."
                            else -> "Your charging session has been premium booked. Present receipt details to host as needed."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Rich Details Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_success_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "TRANSACTION DETAILS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // Booking ID
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Booking ID",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = booking.id,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("receipt_booking_id")
                                )
                            }

                            // Station name
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Station Name",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = station?.stationName ?: "NACS Fast Charger",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("receipt_station_name")
                                )
                            }

                            // Selected charging time
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Selected Charging Time",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${booking.selectedHours} Hours",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("receipt_charging_time")
                                )
                            }

                            // Price per hour
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Price per Hour",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${getCurrencySymbol()}${String.format("%.2f", booking.pricePerHour)}/hr",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("receipt_price_per_hour")
                                )
                            }

                            // Status
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Status",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = when (booking.bookingStatus) {
                                        "COMPLETED" -> successContainerColors()
                                        "CANCELLED" -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = booking.bookingStatus,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when (booking.bookingStatus) {
                                            "COMPLETED" -> successContentColors()
                                            "CANCELLED" -> MaterialTheme.colorScheme.onErrorContainer
                                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("receipt_status_text")
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                            // Total amount
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Amount",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${getCurrencySymbol()}${String.format("%.2f", booking.totalAmount)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("receipt_total_amount")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (!isSimulating && booking.bookingStatus == "APPROVED") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "CHOOSE SIMULATION INTENSITY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Select how fast you want the charging timer and metrics to progress during verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Real-Time", 0.0005f, "realistic"),
                                    Triple("10x Speed", 0.005f, "10x"),
                                    Triple("50x Warp", 0.03f, "50x")
                                ).forEach { (label, step, tag) ->
                                    val isSelected = currentSimulationStep == step
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                                            else MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.secondary
                                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { currentSimulationStep = step }
                                            .testTag("pre_sim_speed_$tag")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .padding(vertical = 8.dp)
                                                .align(Alignment.CenterHorizontally)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { isSimulating = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_charging_simulation_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Bolt, contentDescription = "Bolt")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start Live Charging Session",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Cancellation Button for Active/Pending Bookings
            if (booking.bookingStatus == "PENDING" || booking.bookingStatus == "APPROVED") {
                OutlinedButton(
                    onClick = {
                        viewModel.rejectBooking(booking.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("cancel_booking_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cancel Charging Reservation",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Action Button
            Button(
                onClick = onNavigateBackToHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("back_to_driver_home_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(imageVector = Icons.Default.Home, contentDescription = "Home")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Back to Driver Home",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

// ==========================================
// 7. HOST HOME/DASHBOARD SCREEN
// ==========================================
@Composable
fun HostHomeScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToAddStation: () -> Unit,
    onNavigateToStationList: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()

    val myStations = remember(stations) {
        stations.filter { 
            it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") 
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToRoleSelection,
                            modifier = Modifier.testTag("host_back_to_role")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "Host Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Host Account",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active listings statistic card with pulsing green indicator
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Active Listings", 
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${myStations.size}", 
                            style = MaterialTheme.typography.headlineMedium, 
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically, 
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(successContentColors(), CircleShape)
                            )
                            Text(
                                text = "Online now", 
                                style = MaterialTheme.typography.labelSmall, 
                                color = successContentColors(),
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Total earnings card with subtle gold/primary gradient accent
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Total Earnings", 
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val totalEarnings = bookings.filter { it.bookingStatus == "COMPLETED" }.sumOf { it.totalAmount }
                        Text(
                            text = "${getCurrencySymbol()}${String.format("%.2f", totalEarnings)}", 
                            style = MaterialTheme.typography.headlineMedium, 
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "+ Live payout", 
                            style = MaterialTheme.typography.labelSmall, 
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onNavigateToAddStation,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("add_charging_station_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Icon")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Station", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onNavigateToStationList,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("view_my_charging_stations_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.List, contentDescription = "List icon")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("My Stations", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
            }

            HorizontalDivider()

            Text(
                text = "Live Driver Activity Tracker",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (bookings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = "empty",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No active driver transactions yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                bookings.reversed().forEach { req ->
                    val stat = stations.find { it.id == req.stationId }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stat?.stationName ?: "My Connector Spot",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${req.selectedHours} Hours | ${req.id}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    color = when (req.bookingStatus) {
                                        "PENDING" -> MaterialTheme.colorScheme.secondaryContainer
                                        "APPROVED" -> successContainerColors()
                                        "COMPLETED" -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.errorContainer
                                    },
                                    contentColor = when (req.bookingStatus) {
                                        "PENDING" -> MaterialTheme.colorScheme.onSecondaryContainer
                                        "APPROVED" -> successContentColors()
                                        "COMPLETED" -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = req.bookingStatus,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Payout: ${getCurrencySymbol()}${String.format("%.2f", req.totalAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (req.bookingStatus == "PENDING" || req.bookingStatus == "APPROVED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(
                                            onClick = { viewModel.rejectBooking(req.id) },
                                            colors = IconButtonDefaults.iconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.error
                                            )
                                        ) {
                                            Icon(Icons.Default.Clear, contentDescription = "Reject")
                                        }

                                        if (req.bookingStatus == "PENDING") {
                                            IconButton(
                                                onClick = { viewModel.approveBooking(req.id) },
                                                colors = IconButtonDefaults.iconButtonColors(
                                                    containerColor = successContainerColors(),
                                                    contentColor = successContentColors()
                                                )
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Approve")
                                            }
                                        } else if (req.bookingStatus == "APPROVED") {
                                            Button(
                                                onClick = { viewModel.completeBooking(req.id) },
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Force Complete")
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
    }
}

// ==========================================
// 8. ADD CHARGING STATION SCREEN
// ==========================================
@Composable
fun AddChargingStationScreen(
    viewModel: ChargeMateViewModel,
    navController: androidx.navigation.NavController,
    onNavigateToPicker: () -> Unit,
    onSubmitSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val navBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = navBackStackEntry?.savedStateHandle
    val selectedLatitude = savedStateHandle?.get<Double>("selected_latitude")
    val selectedLongitude = savedStateHandle?.get<Double>("selected_longitude")

    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var pricePerHr by rememberSaveable { mutableStateOf("3.00") }
    var photoUrl by rememberSaveable { mutableStateOf("https://images.unsplash.com/photo-1563720223185-11003d516935?w=500&auto=format&fit=crop&q=60") }

    var hasSubmitted by rememberSaveable { mutableStateOf(false) }

    val nameError = if (hasSubmitted && name.trim().isEmpty()) "Station name is required" else null
    val addressError = if (hasSubmitted && address.trim().isEmpty()) "Address is required" else null
    val locationError = if (hasSubmitted && selectedLatitude == null) "Selecting a location on the map is required" else null
    
    val parsedPrice = pricePerHr.toDoubleOrNull()
    val priceError = if (hasSubmitted) {
        if (parsedPrice == null) {
            "Price per hour must be a valid decimal number"
        } else if (parsedPrice <= 0) {
            "Price per hour must be greater than 0"
        } else {
            null
        }
    } else {
        null
    }

    val context = LocalContext.current

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("add_station_back")
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Add Charging Station",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "LIST YOUR SMART CHARGER",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Station Name") },
                placeholder = { Text("e.g. Alice's Driveway Charger") },
                isError = nameError != null,
                supportingText = if (nameError != null) {
                    { Text(nameError, color = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_name_input"),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                placeholder = { Text("e.g. 148 S Sunnyvale Ave, Sunnyvale, CA") },
                isError = addressError != null,
                supportingText = if (addressError != null) {
                    { Text(addressError, color = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_address_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Text(
                text = "Station Photo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Preview card of the selected photo
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (photoUrl.isNotEmpty()) {
                        coil.compose.AsyncImage(
                            model = photoUrl,
                            contentDescription = "Selected Station Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No Image Selected",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Realtime picker triggers
            val galleryLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                if (uri != null) {
                    photoUrl = uri.toString()
                }
            }

            val cameraLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.TakePicturePreview()
            ) { bitmap: Bitmap? ->
                if (bitmap != null) {
                    try {
                        val file = File(context.cacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
                        file.outputStream().use { out ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                        }
                        photoUrl = file.toURI().toString()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(context, "Failed to capture image", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("capture_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = "Camera")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Take Photo")
                }

                Button(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("gallery_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(imageVector = Icons.Default.Image, contentDescription = "Gallery")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gallery")
                }
            }

            // Preset photo choices (with nice EV Charger templates)
            val presets = remember {
                listOf(
                    Pair("Home Wallbox", "https://images.unsplash.com/photo-1563720223185-11003d516935?w=400&auto=format&fit=crop&q=60"),
                    Pair("Fast Charger", "https://images.unsplash.com/photo-1620121692029-d088224ddc74?w=400&auto=format&fit=crop&q=60"),
                    Pair("Smart Outlet", "https://images.unsplash.com/photo-1558441719-ff34b0524a24?w=400&auto=format&fit=crop&q=60"),
                    Pair("Driveway Post", "https://images.unsplash.com/photo-1593941707882-a5bba1491017?w=400&auto=format&fit=crop&q=60")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = photoUrl == preset.second
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { photoUrl = preset.second }
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            coil.compose.AsyncImage(
                                model = preset.second,
                                contentDescription = preset.first,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = preset.first,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = photoUrl,
                onValueChange = { photoUrl = it },
                label = { Text("Or Enter Custom Photo URL / File Path") },
                placeholder = { Text("https://example.com/charger-image.jpg") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_photo_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Text(
                text = "Map Location",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Card(
                onClick = onNavigateToPicker,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_location_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedLatitude != null) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (locationError != null) MaterialTheme.colorScheme.error
                    else if (selectedLatitude != null) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = if (selectedLatitude != null) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PinDrop,
                            contentDescription = "PinDrop Icon",
                            tint = if (selectedLatitude != null) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        if (selectedLatitude != null && selectedLongitude != null) {
                            Text(
                                text = "Location Confirmed",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Lat: %.5f, Lng: %.5f".format(selectedLatitude, selectedLongitude),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Pick location on map",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Select precise coordinates for drivers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Go to picker",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (locationError != null) {
                Text(
                    text = locationError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }

            OutlinedTextField(
                value = pricePerHr,
                onValueChange = { pricePerHr = it },
                label = { Text("Price per Hour (${getCurrencySymbol()})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = priceError != null,
                supportingText = if (priceError != null) {
                    { Text(priceError, color = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_price_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Text(
                text = "Connector Type",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            var selectedConnector by rememberSaveable { mutableStateOf("Type 2") }
            val connectors = listOf("Type 2", "NACS", "CCS2", "Wall Outlet")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                connectors.forEach { conn ->
                    val isSelected = selectedConnector == conn
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedConnector = conn }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = conn,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            var powerKwText by rememberSaveable { mutableStateOf("11.0") }
            val parsedPower = powerKwText.toDoubleOrNull()
            val powerError = if (hasSubmitted && (parsedPower == null || parsedPower <= 0)) "Power capacity must be a valid number greater than 0" else null

            OutlinedTextField(
                value = powerKwText,
                onValueChange = { powerKwText = it },
                label = { Text("Power Capacity (kW)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = powerError != null,
                supportingText = if (powerError != null) {
                    { Text(powerError, color = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("station_power_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = {
                    hasSubmitted = true
                    if (name.trim().isNotEmpty() && address.trim().isNotEmpty() && parsedPrice != null && parsedPrice > 0 && parsedPower != null && parsedPower > 0 && selectedLatitude != null && selectedLongitude != null) {
                        viewModel.addStation(
                            name = name.trim(),
                            address = address.trim(),
                            pricePerHour = parsedPrice,
                            chargerType = selectedConnector,
                            powerKw = parsedPower,
                            latitude = selectedLatitude,
                            longitude = selectedLongitude,
                            imageUrl = photoUrl.trim(),
                            onResult = {
                                Toast.makeText(context, "Charging station added successfully!", Toast.LENGTH_LONG).show()
                                onSubmitSuccess()
                            }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_station_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = "Publish Icon")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publish Charger Listing", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// 9. HOST STATION LIST SCREEN (MANAGE PRICES)
// ==========================================
@Composable
fun HostStationListScreen(
    viewModel: ChargeMateViewModel,
    navController: androidx.navigation.NavController,
    onBack: () -> Unit
) {
    val navBackStackEntry = navController.currentBackStackEntry
    val savedStateHandle = navBackStackEntry?.savedStateHandle
    val selectedLatitude = savedStateHandle?.get<Double>("selected_latitude")
    val selectedLongitude = savedStateHandle?.get<Double>("selected_longitude")

    val stations by viewModel.stations.collectAsState()
    val myStations = remember(stations) {
        stations.filter { 
            it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") 
        }
    }

    var editingStationId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingStation = remember(editingStationId, stations) {
        stations.find { it.id == editingStationId }
    }

    var viewingQrStationId by rememberSaveable { mutableStateOf<String?>(null) }
    val viewingQrStation = remember(viewingQrStationId, stations) {
        stations.find { it.id == viewingQrStationId }
    }

    var editName by rememberSaveable { mutableStateOf("") }
    var editAddress by rememberSaveable { mutableStateOf("") }
    var editPrice by rememberSaveable { mutableStateOf("") }
    var editConnector by rememberSaveable { mutableStateOf("") }
    var editPower by rememberSaveable { mutableStateOf("") }
    var editPhotoUrl by rememberSaveable { mutableStateOf("") }
    var editLatitude by rememberSaveable { mutableStateOf(0.0) }
    var editLongitude by rememberSaveable { mutableStateOf(0.0) }

    LaunchedEffect(selectedLatitude, selectedLongitude) {
        if (selectedLatitude != null && selectedLongitude != null) {
            editLatitude = selectedLatitude
            editLongitude = selectedLongitude
            savedStateHandle?.remove<Double>("selected_latitude")
            savedStateHandle?.remove<Double>("selected_longitude")
        }
    }

    LaunchedEffect(editingStation) {
        val s = editingStation
        if (s != null) {
            editName = s.stationName
            editAddress = s.address
            editPrice = String.format("%.2f", s.pricePerHour)
            editConnector = s.chargerType
            editPower = s.powerKw.toString()
            editPhotoUrl = s.imageUrl ?: ""
            editLatitude = s.latitude
            editLongitude = s.longitude
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("manage_stations_back")
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Manage My Charging Stations",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            if (myStations.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("You have no listed chargers yet.")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(myStations) { item ->
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("host_station_item_${item.id}"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.stationName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Current Rate:",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${getCurrencySymbol()}${String.format("%.2f", item.pricePerHour)}/hr",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Surface(
                                        color = if (item.isAvailable) successContainerColors() else MaterialTheme.colorScheme.errorContainer,
                                        contentColor = if (item.isAvailable) successContentColors() else MaterialTheme.colorScheme.onErrorContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (item.isAvailable) "Available" else "Busy",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { editingStationId = item.id },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("edit_details_button_${item.id}"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit details",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit Details", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    }

                                    Button(
                                        onClick = { viewingQrStationId = item.id },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("view_qr_button_${item.id}"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCode,
                                            contentDescription = "View QR",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("View QR", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewingQrStation != null) {
        val station = viewingQrStation!!
        val context = LocalContext.current
        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
        val annotatedString = androidx.compose.ui.text.AnnotatedString("chargemate://station/${station.id}")

        AlertDialog(
            onDismissRequest = { viewingQrStationId = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode,
                        contentDescription = "QR Code Icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Station QR Code",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "This QR code is uniquely generated for your manless charging station. Print and paste this QR code on physical connector at the station location so drivers can scan and unlock the power supply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        QRCodeCanvas(
                            content = "chargemate://station/${station.id}",
                            modifier = Modifier.size(140.dp),
                            color = Color.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = station.stationName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Deep Link: chargemate://station/${station.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(annotatedString)
                                Toast.makeText(context, "Deep link copied to clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1.5f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = {
                                viewingQrStationId = null
                                // Navigate straight to driver-side QR scanning flow for this station!
                                viewModel.selectStation(station.id)
                                Toast.makeText(context, "Simulating QR Code detection...", Toast.LENGTH_SHORT).show()
                                navController.navigate(ChargeMateRoute.QRScanner.route)
                            },
                            modifier = Modifier.weight(2f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = "Scan", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Scan Flow", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewingQrStationId = null }
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (editingStation != null) {
        val station = editingStation!!

        var showError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingStationId = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditRoad,
                        contentDescription = "Edit Icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Edit Station Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showError != null) {
                        Text(
                            text = showError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Station Name") },
                        modifier = Modifier.fillMaxWidth().testTag("dialog_edit_name"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = { editAddress = it },
                        label = { Text("Address") },
                        modifier = Modifier.fillMaxWidth().testTag("dialog_edit_address"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = editPrice,
                        onValueChange = { editPrice = it },
                        label = { Text("Price per Hour (${getCurrencySymbol()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("dialog_edit_price"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text("Connector Type", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Type 2", "NACS", "CCS2", "Wall Outlet").forEach { conn ->
                            val isSel = editConnector == conn
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { editConnector = conn }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conn,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editPower,
                        onValueChange = { editPower = it },
                        label = { Text("Power Capacity (kW)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("dialog_edit_power"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    val context = LocalContext.current

                    Text("Station Location on Map", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PinDrop,
                            contentDescription = "Map Location",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = String.format("Lat: %.5f\nLng: %.5f", editLatitude, editLongitude),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                // Pass current coordinates to map picker
                                navController.currentBackStackEntry?.savedStateHandle?.set("initial_latitude", editLatitude)
                                navController.currentBackStackEntry?.savedStateHandle?.set("initial_longitude", editLongitude)
                                navController.navigate(ChargeMateRoute.LocationPicker.route)
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("dialog_update_location_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "Change Location",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Update", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Text("Station Photo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (editPhotoUrl.isNotEmpty()) {
                                coil.compose.AsyncImage(
                                    model = editPhotoUrl,
                                    contentDescription = "Station Image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No Image Selected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    val editGalleryLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.GetContent()
                    ) { uri: Uri? ->
                        if (uri != null) {
                            editPhotoUrl = uri.toString()
                        }
                    }

                    val editCameraLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.TakePicturePreview()
                    ) { bitmap: Bitmap? ->
                        if (bitmap != null) {
                            try {
                                val file = File(context.cacheDir, "camera_edit_${System.currentTimeMillis()}.jpg")
                                file.outputStream().use { out ->
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                                }
                                editPhotoUrl = file.toURI().toString()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { editCameraLauncher.launch(null) },
                            modifier = Modifier.weight(1f).height(40.dp).testTag("dialog_capture_button"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = "Camera", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Camera", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = { editGalleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f).height(40.dp).testTag("dialog_gallery_button"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(imageVector = Icons.Default.Image, contentDescription = "Gallery", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gallery", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedTextField(
                        value = editPhotoUrl,
                        onValueChange = { editPhotoUrl = it },
                        label = { Text("Or enter Photo URL / File Path") },
                        modifier = Modifier.fillMaxWidth().testTag("dialog_edit_photo"),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.deleteStation(station.id, onResult = {
                                editingStationId = null
                            })
                        },
                        modifier = Modifier.fillMaxWidth().height(45.dp).testTag("dialog_delete_button_${station.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Station", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Station", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedP = editPrice.toDoubleOrNull()
                        val parsedKw = editPower.toDoubleOrNull()
                        if (editName.trim().isEmpty()) {
                            showError = "Name cannot be empty"
                        } else if (editAddress.trim().isEmpty()) {
                            showError = "Address cannot be empty"
                        } else if (parsedP == null || parsedP <= 0) {
                            showError = "Please enter a valid price greater than 0"
                        } else if (parsedKw == null || parsedKw <= 0) {
                            showError = "Please enter a valid power greater than 0"
                        } else {
                            viewModel.updateStationDetails(
                                stationId = station.id,
                                name = editName.trim(),
                                address = editAddress.trim(),
                                pricePerHour = parsedP,
                                chargerType = editConnector,
                                powerKw = parsedKw,
                                imageUrl = editPhotoUrl.trim(),
                                latitude = editLatitude,
                                longitude = editLongitude,
                                onResult = {
                                    editingStationId = null
                                }
                            )
                        }
                    },
                    modifier = Modifier.testTag("dialog_save_button")
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingStationId = null },
                    modifier = Modifier.testTag("dialog_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// ==========================================
// DYNAMIC HIGH-FIDELITY QR CODE CANVAS
// ==========================================
@Composable
fun QRCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val sizePx = size.minDimension
        val numModules = 21 // 21x21 grid for QR Code Version 1
        val moduleSize = sizePx / numModules

        // Draw position detection patterns (three corners)
        fun drawFinderPattern(offsetX: Float, offsetY: Float) {
            // Outer 7x7 square
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(offsetX, offsetY),
                size = androidx.compose.ui.geometry.Size(moduleSize * 7, moduleSize * 7)
            )
            // Inner 5x5 hollow square (draw white background to clear center)
            drawRect(
                color = Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(offsetX + moduleSize, offsetY + moduleSize),
                size = androidx.compose.ui.geometry.Size(moduleSize * 5, moduleSize * 5)
            )
            // Center 3x3 solid square
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(offsetX + moduleSize * 2, offsetY + moduleSize * 2),
                size = androidx.compose.ui.geometry.Size(moduleSize * 3, moduleSize * 3)
            )
        }

        // Top-Left Finder
        drawFinderPattern(0f, 0f)
        // Top-Right Finder
        drawFinderPattern(moduleSize * (numModules - 7), 0f)
        // Bottom-Left Finder
        drawFinderPattern(0f, moduleSize * (numModules - 7))

        // Draw deterministic random data modules based on hash of the content string
        val seed = content.hashCode()
        val random = java.util.Random(seed.toLong())

        for (row in 0 until numModules) {
            for (col in 0 until numModules) {
                // Skip finder pattern zones
                val inTopLeft = row < 8 && col < 8
                val inTopRight = row < 8 && col >= numModules - 8
                val inBottomLeft = row >= numModules - 8 && col < 8
                if (inTopLeft || inTopRight || inBottomLeft) continue

                // 50% chance of drawing a square module
                if (random.nextBoolean()) {
                    drawRect(
                        color = color,
                        topLeft = androidx.compose.ui.geometry.Offset(col * moduleSize, row * moduleSize),
                        size = androidx.compose.ui.geometry.Size(moduleSize, moduleSize)
                    )
                }
            }
        }
    }
}

