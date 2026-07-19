@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.example.ui.screens.chargemate

import com.example.util.TapoP110Connector
import com.example.util.TapoCommand
import com.example.util.TapoLogItem
import android.widget.Toast
import kotlinx.coroutines.delay
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCodeScanner
import kotlinx.coroutines.launch
import java.util.Currency
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SettingsEthernet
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
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.core.Preview
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageProxy
import com.google.accompanist.permissions.isGranted
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.data.ocpp.OcppConnectionStatus
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PlugsPointLogo
import com.example.BuildConfig
import com.example.ChargeMateRoute
import com.example.data.model.chargemate.ChargingBooking
import com.example.data.model.chargemate.ChargingStation
import com.example.ui.viewmodel.ChargeMateRole
import com.example.ui.viewmodel.ChargeMateViewModel

// Success themed colors
fun successContainerColors(): Color = Color(0xFFE3F2FD)
fun successContentColors(): Color = Color(0xFF1565C0)

// Always return Rupees currency symbol (₹)
fun getCurrencySymbol(): String {
    return "₹"
}

private fun isBookingHoldActive(booking: ChargingBooking): Boolean {
    if (booking.bookingStatus == "APPROVED" || booking.bookingStatus == "COMPLETED") return true
    if (booking.bookingStatus == "HOLD" || booking.bookingStatus == "PENDING") {
        val createdAtStr = booking.createdAt ?: return false
        return try {
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val createdDate = format.parse(createdAtStr) ?: return false
            val estimatedHours = booking.selectedKwh / 11.0
            val holdDuration = (estimatedHours * 60 * 60 * 1000L).toLong()
            val elapsed = System.currentTimeMillis() - createdDate.time
            elapsed < holdDuration
        } catch (e: Exception) {
            false
        }
    }
    return false
}

private fun getRemainingOccupiedTimeText(booking: ChargingBooking?): String {
    if (booking == null) return "Occupied"
    val createdAtStr = booking.createdAt ?: return "Occupied"
    
    if (booking.bookingStatus == "HOLD" || booking.bookingStatus == "PENDING") {
        return try {
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val createdDate = format.parse(createdAtStr) ?: return "Blocked"
            val holdDuration = 10 * 60 * 1000L
            val elapsed = System.currentTimeMillis() - createdDate.time
            val remainingMillis = holdDuration - elapsed
            if (remainingMillis <= 0) {
                "Hold Expired"
            } else {
                val remainingMinutes = remainingMillis / (60 * 1000)
                "Blocked ($remainingMinutes m left)"
            }
        } catch (e: Exception) {
            "Blocked"
        }
    }
    
    return try {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val createdDate = format.parse(createdAtStr) ?: return "Occupied (${booking.selectedKwh} kWh)"
        val estimatedHours = booking.selectedKwh / 11.0
        val totalMillis = (estimatedHours * 60 * 60 * 1000).toLong()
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
        "Occupied (${booking.selectedKwh} kWh)"
    }
}


@Composable
fun FloatingThumbsUpAnimation(
    visible: Boolean,
    count: Int,
    onAnimationEnd: () -> Unit
) {
    var animTrigger by remember { mutableStateOf(false) }
    
    LaunchedEffect(visible) {
        if (visible) {
            animTrigger = true
        } else {
            animTrigger = false
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (animTrigger) 0f else 1f,
        animationSpec = tween(durationMillis = 1500, easing = LinearEasing),
        finishedListener = {
            if (it == 0f) {
                onAnimationEnd()
            }
        },
        label = "alpha"
    )

    val scale by animateFloatAsState(
        targetValue = if (animTrigger) 2.2f else 0.5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val offsetY by animateFloatAsState(
        targetValue = if (animTrigger) (-120f) else 0f,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "offsetY"
    )

    if (visible && alpha > 0.02f) {
        Box(
            modifier = Modifier
                .offset(y = offsetY.dp)
                .scale(scale)
                .alpha(alpha)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "👍",
                    style = MaterialTheme.typography.headlineMedium
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "Intent Shown!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$count expressed interest",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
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
    val context = LocalContext.current
    var selectedRole by remember { mutableStateOf(ChargeMateRole.DRIVER) }
    var email by remember { mutableStateOf(if (BuildConfig.DEBUG) "driver@chargemate.com" else "") }
    var password by remember { mutableStateOf(if (BuildConfig.DEBUG) "password" else "") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    var showOtpDialog by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    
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
            // High-fidelity Plugs.Point Logo & Brand Title
            PlugsPointLogo()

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

            Spacer(modifier = Modifier.height(16.dp))

            // Or Continue With Divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
                Text(
                    text = " Or Continue With ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Google & Phone OTP buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Continue with Google Button
                OutlinedButton(
                    onClick = {
                        val googleEmail = if (selectedRole == ChargeMateRole.DRIVER) "google.driver@chargemate.com" else "google.host@chargemate.com"
                        viewModel.loginWithServer(
                            email = googleEmail,
                            password = "google_authenticated",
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
                        .weight(1f)
                        .height(48.dp)
                        .testTag("google_login_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("Google", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Phone OTP Button
                OutlinedButton(
                    onClick = {
                        showOtpDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("otp_login_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "OTP Login",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Phone OTP", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showOtpDialog) {
        AlertDialog(
            onDismissRequest = {
                showOtpDialog = false
                otpSent = false
                phoneNumber = ""
                otpCode = ""
            },
            title = {
                Text(
                    text = if (!otpSent) "Enter Phone Number" else "Verify OTP",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!otpSent) {
                        Text(
                            text = "Enter your 10-digit mobile number to receive a verification code via SMS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { if (it.length <= 10 && it.all { char -> char.isDigit() }) phoneNumber = it },
                            placeholder = { Text("98765 43210") },
                            leadingIcon = {
                                Text(
                                    text = "+91 ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("otp_phone_input"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    } else {
                        Text(
                            text = "We've sent a 4-digit verification code to +91 $phoneNumber. For testing, please enter code: 1234",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { if (it.length <= 4 && it.all { char -> char.isDigit() }) otpCode = it },
                            placeholder = { Text("0 0 0 0") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "OTP Code",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("otp_code_input"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!otpSent) {
                            if (phoneNumber.length == 10) {
                                otpSent = true
                            } else {
                                Toast.makeText(context, "Please enter a valid 10-digit number", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            if (otpCode == "1234" || BuildConfig.DEBUG) {
                                val otpEmail = "otp.${phoneNumber}@chargemate.com"
                                viewModel.loginWithServer(
                                    email = otpEmail,
                                    password = "otp_authenticated",
                                    role = selectedRole,
                                    onResult = { success ->
                                        if (success) {
                                            showOtpDialog = false
                                            otpSent = false
                                            phoneNumber = ""
                                            otpCode = ""
                                            if (selectedRole == ChargeMateRole.DRIVER) {
                                                onNavigateToDriver()
                                            } else {
                                                onNavigateToHost()
                                            }
                                        }
                                    }
                                )
                            } else {
                                Toast.makeText(context, "Invalid OTP code. Enter 1234 for testing.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = if (!otpSent) phoneNumber.length == 10 else otpCode.length == 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("otp_dialog_confirm")
                ) {
                    Text(if (!otpSent) "Send OTP" else "Verify & Log In")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOtpDialog = false
                        otpSent = false
                        phoneNumber = ""
                        otpCode = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

@Composable
fun OnboardingScreen(
    targetRole: String,
    onOnboardingComplete: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Skip Button on Top Right
        TextButton(
            onClick = onOnboardingComplete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("onboarding_skip")
        ) {
            Text(
                "Skip",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .testTag("onboarding_pager")
            ) { page ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Unique Hero Icon per Page
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (page) {
                                    0 -> Icons.Default.People
                                    1 -> Icons.Default.Power
                                    else -> Icons.Default.ElectricBolt
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = when (page) {
                                0 -> "Roles & Community"
                                1 -> "Standard Socket-Only Listing"
                                else -> "Bring Your Own Cable (BYOC)"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = when (page) {
                                0 -> {
                                    if (targetRole == "driver") {
                                        "As a Driver, discover crowdsourced power sockets listed by hosts nearby. Seamlessly check in, reserve time blocks, and pay securely."
                                    } else {
                                        "As a Host, rent out your spare power outlets or wall sockets to earn extra income. Help expand the EV ecosystem right from your home or shop."
                                    }
                                }
                                1 -> "Hosts don't need expensive EV charging equipment! Anyone can host using standard home or commercial power sockets. Easy listing, zero overhead, maximum accessibility."
                                else -> "Drivers carry their own portable charging cables (BYOC) to plug into the host's utility outlet. This simplifies hosting, lowers costs, and keeps the energy prices affordable!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Pager Indicator & Control Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Page Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(3) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 24.dp else 10.dp, 10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                        )
                    }
                }

                // Next / Finish Button
                Button(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onOnboardingComplete()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("onboarding_next_button")
                ) {
                    Text(
                        text = if (pagerState.currentPage == 2) "Get Started" else "Next",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0 // Earth radius in kilometers
    val latDistance = Math.toRadians(lat2 - lat1)
    val lonDistance = Math.toRadians(lon2 - lon1)
    val a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2)
    val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    return r * c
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
    val rankedStations by viewModel.rankedStations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val currentDriverId by viewModel.driverId.collectAsState()
    val stationIntents by viewModel.stationIntents.collectAsState()
    var expandedStationId by remember { mutableStateOf<String?>(null) }
    var searchTxt by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0 = Browse Nearby, 1 = My Intents

    val context = androidx.compose.ui.platform.LocalContext.current
    var driverLocation by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<android.location.Location?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.fetchRankedStations(18.5204, 73.8567, 50.0)
    }
    androidx.compose.runtime.LaunchedEffect(context) {
        try {
            val loc = com.example.util.LocationProvider.getCurrentLocation(context)
            driverLocation = loc
        } catch (e: Exception) {
            android.util.Log.e("ChargeMateScreens", "Error getting location", e)
        }
    }

    val showOnlyCompatible by viewModel.showOnlyCompatible.collectAsState()
    val selectedEvProfile by viewModel.selectedEvProfile.collectAsState()
    val carryingOwnCharger by viewModel.carryingOwnCharger.collectAsState()

    val favorites by viewModel.favoriteStationIds.collectAsState()

    val filtered = remember(stations, rankedStations, searchTxt, selectedTab, stationIntents, currentDriverId, showOnlyCompatible, selectedEvProfile, carryingOwnCharger) {
        val baseListSource = if (rankedStations.isNotEmpty()) rankedStations else stations
        val baseList = if (searchTxt.isEmpty()) baseListSource else {
            baseListSource.filter {
                it.stationName.contains(searchTxt, ignoreCase = true) ||
                        it.address.contains(searchTxt, ignoreCase = true)
            }
        }
        
        val compatibleFiltered = if (showOnlyCompatible && selectedEvProfile != null) {
            val currentProfile = selectedEvProfile!!
            baseList.filter { station ->
                val stationConnector = station.chargerType.replace(" ", "").lowercase()
                val connectorMatches = currentProfile.connectors.any { 
                    it.replace(" ", "").lowercase() == stationConnector 
                }
                
                val isSocketType = stationConnector.contains("walloutlet") || stationConnector.contains("type2") || stationConnector.contains("socket") || stationConnector.contains("universal")
                val canUseByoc = carryingOwnCharger && isSocketType

                if (!connectorMatches && !canUseByoc) return@filter false

                val isDC = station.chargerType.contains("CCS", ignoreCase = true) || station.chargerType.contains("DC", ignoreCase = true)
                val maxPower = if (!isDC) currentProfile.maxACPowerKw else currentProfile.maxDCPowerKw
                
                if (canUseByoc && !connectorMatches) {
                    true
                } else {
                    station.powerKw <= maxPower
                }
            }
        } else {
            baseList
        }

        if (selectedTab == 1) {
            compatibleFiltered.filter { (stationIntents[it.id] ?: emptySet()).contains(currentDriverId) }
        } else {
            compatibleFiltered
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
        },
    floatingActionButton = {
        FloatingActionButton(
            onClick = onNavigateToScanner,
            containerColor = Color(0xFF1955A5), // teal
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .padding(bottom = 16.dp, end = 8.dp)
                .testTag("qr_scan_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Scan QR Code",
                modifier = Modifier.size(28.dp)
            )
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

            // Persistent EV compatibility filter top strip (chips)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compatibility toggle chip
                item {
                    val hasProfile = selectedEvProfile != null
                    val textToShow = if (showOnlyCompatible && hasProfile) {
                        "Showing compatible for ${selectedEvProfile?.brand} ${selectedEvProfile?.model}"
                    } else {
                        "Show compatible only"
                    }
                    
                    FilterChip(
                        selected = showOnlyCompatible,
                        onClick = {
                            viewModel.setShowOnlyCompatible(!showOnlyCompatible)
                        },
                        label = { Text(textToShow) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (showOnlyCompatible) Icons.Default.Check else Icons.Default.FilterList,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = if (showOnlyCompatible) {
                            {
                                IconButton(
                                    onClick = { viewModel.setShowOnlyCompatible(false) },
                                    modifier = Modifier.size(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear compatibility filter",
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                // BYOC mode chip
                item {
                    val textToShow = if (carryingOwnCharger) {
                        "BYOC Active (Carry Cable)"
                    } else {
                        "Carry portable charger (BYOC)"
                    }
                    
                    FilterChip(
                        selected = carryingOwnCharger,
                        onClick = { viewModel.setCarryingOwnCharger(!carryingOwnCharger) },
                        label = { Text(textToShow) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (carryingOwnCharger) Icons.Default.Check else Icons.Default.Power,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = if (carryingOwnCharger) {
                            {
                                IconButton(
                                    onClick = { viewModel.setCarryingOwnCharger(false) },
                                    modifier = Modifier.size(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear BYOC filter",
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.PrimaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            width = tabPositions[selectedTab].width,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { 
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EvStation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Browse Sockets", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) 
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { 
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("My Intents (${stations.count { (stationIntents[it.id] ?: emptySet()).contains(currentDriverId) }})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) 
                        }
                    }
                )
            }

            Text(
                text = if (selectedTab == 0) "Nearby Charging Stations" else "My Sockets with Intent Expressed",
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
                        val occupiedBooking = bookings.find { b ->
                            b.stationId == station.id && (
                                b.bookingStatus == "APPROVED" ||
                                b.bookingStatus == "PENDING"
                            )
                        }
                        val isAvailable = occupiedBooking == null
                        val isExpanded = expandedStationId == station.id

                        var showThumbsUp by remember { mutableStateOf(false) }
                        val intentsForThisStation = stationIntents[station.id] ?: emptySet()
                        val hasMyIntent = intentsForThisStation.contains(currentDriverId)
                        val intentCount = intentsForThisStation.size

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                onClick = { expandedStationId = if (isExpanded) null else station.id },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("station_card_${station.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                                     else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isExpanded) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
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
                                                IconButton(
                                                    onClick = { viewModel.toggleFavorite(station.id) },
                                                    modifier = Modifier.size(28.dp).padding(start = 4.dp).testTag("favorite_button_${station.id}")
                                                ) {
                                                    val isFavorite = favorites.contains(station.id)
                                                    Icon(
                                                        imageVector = if (isFavorite) androidx.compose.material.icons.Icons.Default.Favorite else androidx.compose.material.icons.Icons.Default.FavoriteBorder,
                                                        contentDescription = "Favorite",
                                                        tint = if (isFavorite) androidx.compose.ui.graphics.Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            // Reason Badge
                                            if (!station.reasonBadge.isNullOrEmpty()) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = station.reasonBadge ?: "",
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            if (station.predictedAvailability != null) {
                                                val (textStr, colorScheme) = when (station.predictedAvailability) {
                                                    "likely_free" -> Pair("Likely free", MaterialTheme.colorScheme.primaryContainer)
                                                    "usually_busy" -> Pair("Usually occupied at this time", MaterialTheme.colorScheme.errorContainer)
                                                    else -> Pair("Might be busy", MaterialTheme.colorScheme.surfaceVariant)
                                                }
                                                val onColor = when (station.predictedAvailability) {
                                                    "likely_free" -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    "usually_busy" -> MaterialTheme.colorScheme.onErrorContainer
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                Surface(
                                                    color = colorScheme,
                                                    contentColor = onColor,
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.padding(top = 4.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = androidx.compose.material.icons.Icons.Default.Schedule,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(12.dp).padding(end = 4.dp)
                                                        )
                                                        Text(
                                                            text = textStr,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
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
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            val distanceKm = station.distance ?: calculateDistance(
                                                lat1 = driverLocation?.latitude ?: 18.5204,
                                                lon1 = driverLocation?.longitude ?: 73.8567,
                                                lat2 = station.latitude,
                                                lon2 = station.longitude
                                            )

                                            // Unified Price, Distance and Availability badges always visible on the card face
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // 1. Price Badge
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "${getCurrencySymbol()}${String.format(Locale.US, "%.2f", station.pricePerKwh)}/kWh",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                // 2. Distance Badge
                                                Surface(
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.MyLocation,
                                                            contentDescription = "Distance",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = String.format(Locale.US, "%.1f km", distanceKm),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }

                                                // 3. Availability Badge with Red/Green dot
                                                Surface(
                                                    color = if (isAvailable) successContainerColors() 
                                                            else MaterialTheme.colorScheme.errorContainer,
                                                    contentColor = if (isAvailable) successContentColors() 
                                                            else MaterialTheme.colorScheme.onErrorContainer,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .background(
                                                                    color = if (isAvailable) Color(0xFF1955A5) else Color(0xFFEF4444),
                                                                    shape = CircleShape
                                                                )
                                                        )
                                                        Text(
                                                            text = if (isAvailable) {
                                                                "Available"
                                                            } else {
                                                                getRemainingOccupiedTimeText(occupiedBooking)
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (isExpanded) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "Location Detail: ${station.address}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Groups,
                                                            contentDescription = "Intent Count",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = if (intentCount == 1) "1 driver intends to charge" else "$intentCount drivers intend to charge",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(4.dp))

                                                val intentsForThisStation = stationIntents[station.id] ?: emptySet()

                                                // Unified "Show Intent" CTA button
                                                Button(
                                                    onClick = {
                                                        val intentsBefore = stationIntents[station.id] ?: emptySet()
                                                        val alreadyHas = intentsBefore.contains(currentDriverId)
                                                        viewModel.toggleIntent(station.id)
                                                        if (!alreadyHas) {
                                                            showThumbsUp = true
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("list_intent_button_${station.id}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (hasMyIntent) MaterialTheme.colorScheme.secondaryContainer 
                                                                         else MaterialTheme.colorScheme.primary,
                                                        contentColor = if (hasMyIntent) MaterialTheme.colorScheme.onSecondaryContainer 
                                                                       else MaterialTheme.colorScheme.onPrimary
                                                    )
                                                ) {
                                                    val btnIcon = if (hasMyIntent) Icons.Default.CheckCircle else Icons.Default.Bolt
                                                    val btnText = if (hasMyIntent) "Intent Shown ($intentCount)" else "Show Intent to Charge ($intentCount)"
                                                    Icon(btnIcon, contentDescription = btnText, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(btnText, fontWeight = FontWeight.Bold)
                                                }

                                                Spacer(modifier = Modifier.height(8.dp))

                                                // Active Intent Queue Card displaying drivers in queue
                                                Card(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "Active Intent Queue (${intentsForThisStation.size})",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        if (intentsForThisStation.isEmpty()) {
                                                            Text(
                                                                text = "No drivers have expressed intent yet. Be the first!",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        } else {
                                                            Column(
                                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                intentsForThisStation.forEachIndexed { index, driver ->
                                                                    val isMe = driver == currentDriverId
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                        modifier = Modifier.fillMaxWidth()
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = if (isMe) Icons.Default.Person else Icons.Default.AccountCircle,
                                                                            contentDescription = null,
                                                                            tint = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                            modifier = Modifier.size(16.dp)
                                                                        )
                                                                        Text(
                                                                            text = if (isMe) "Driver: $driver (You)" else "Driver: $driver",
                                                                            style = MaterialTheme.typography.bodySmall,
                                                                            fontWeight = if (isMe) FontWeight.Bold else FontWeight.Normal,
                                                                            color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                                        )
                                                                        Spacer(modifier = Modifier.weight(1f))
                                                                        androidx.compose.material3.Badge(
                                                                            containerColor = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                                                        ) {
                                                                            Text(
                                                                                text = "#${index + 1}",
                                                                                color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                                style = MaterialTheme.typography.labelSmall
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

                            FloatingThumbsUpAnimation(
                                visible = showThumbsUp,
                                count = intentCount,
                                onAnimationEnd = { showThumbsUp = false }
                            )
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
@OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)

@Composable
fun QRScannerPlaceholderScreen(
    viewModel: ChargeMateViewModel,
    onStationScanned: (String) -> Unit,
    onBack: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val rankedStations by viewModel.rankedStations.collectAsState()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current

    var busyStationWarningName by remember { mutableStateOf<String?>(null) }
    var isValidating by remember { mutableStateOf(false) }
    var validationErrorMessage by remember { mutableStateOf<String?>(null) }

    // Unified helper for processing scanned or loaded station IDs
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
                validationErrorMessage = "You currently have an active 15-minute reservation hold on \"$otherName\". Please scan that station's QR code, or cancel its hold before scanning a different station."
            } else if (response == null) {
                validationErrorMessage = "Unregistered QR Code: The scanned QR code does not match any registered ChargeMate IoT connectors."
            } else if (!response.isAvailable && myActiveHold == null) {
                busyStationWarningName = response.stationName
            } else {
                onStationScanned(station.id)
            }
        }
    }

    // Camera permission state using Accompanist
    val cameraPermissionState = com.google.accompanist.permissions.rememberPermissionState(
        permission = android.Manifest.permission.CAMERA
    )

    // Image Picker launcher for loading local image QR codes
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

    val infiniteTransition = rememberInfiniteTransition(label = "scanner")
    val translationY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 240f,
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

            // Real Camera feed or Viewfinder
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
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
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "No Permission",
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Camera Permission Required",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { cameraPermissionState.launchPermissionRequest() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Grant Permission", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Laser scan animated beam line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .offset(y = (translationY - 120).dp)
                        .background(Color(0xFF1955A5))
                )
            }

            // Options for scanning / loading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { imagePickerLauncher.launch("image/*") },
                    modifier = Modifier.weight(1.5f).testTag("load_qr_image_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Photo, contentDescription = "Gallery", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Load from Gallery", style = MaterialTheme.typography.labelMedium)
                }
            }

            Text(
                text = "Point camera at station QR or load QR image from your local device storage.",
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
                                            processScannedStationId(station.id)
                                        }
                                        .testTag("scan_simulate_${station.id}"),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isBusy) Color(0xFF2A1C1C) else Color(0xFF0F2650)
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
                                            color = if (isBusy) Color(0xFFE57373) else Color(0xFF2196F3),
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

// CameraPreview Helper Composable with CameraX & ML Kit
@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onQRCodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = androidx.camera.core.Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(
                            java.util.concurrent.Executors.newSingleThreadExecutor(),
                            QRCodeAnalyzer { qrCode ->
                                onQRCodeDetected(qrCode)
                            }
                        )
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (exc: Exception) {
                    android.util.Log.e("CameraPreview", "Use case binding failed", exc)
                }
            }, androidx.core.content.ContextCompat.getMainExecutor(context))

            previewView
        },
        modifier = modifier
    )
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
class QRCodeAnalyzer(
    private val onQRCodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {
    private val scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient()
    private var isScanning = true

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null && isScanning) {
            val image = com.google.mlkit.vision.common.InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue
                        if (rawValue != null && rawValue.startsWith("chargemate://station/")) {
                            isScanning = false
                            onQRCodeDetected(rawValue)
                            break
                        }
                    }
                }
                .addOnFailureListener {
                    // Fail silently
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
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
    var selectedKwh by remember { mutableStateOf(15.0) }
    
    val bookings by viewModel.bookings.collectAsState()
    val currentDriverId = viewModel.driverId.collectAsState().value
    val occupiedBooking = bookings.find { b ->
        b.stationId == stationId && (
            b.bookingStatus == "APPROVED" ||
            b.bookingStatus == "PENDING" ||
            (b.bookingStatus == "HOLD" && isBookingHoldActive(b) && b.driverId != currentDriverId)
        )
    }
    val isAvailableToMe = occupiedBooking == null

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
            Triple("15 kWh", 15.0, "Quick top-up"),
            Triple("30 kWh", 30.0, "Standard charge"),
            Triple("45 kWh", 45.0, "Deep recharge"),
            Triple("60 kWh", 60.0, "High battery fill"),
            Triple("75 kWh", 75.0, "Full charge")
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
                    text = "Select Charging Energy",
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
                            text = "Station Energy Rate",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${getCurrencySymbol()}${String.format("%.2f", station.pricePerKwh)}/kWh",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!isAvailableToMe) {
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
                    text = "Choose Charging Energy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )

                options.forEach { (label, valKwh, desc) ->
                    val isSelected = selectedKwh == valKwh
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
                            .clickable { selectedKwh = valKwh }
                            .testTag("time_option_${valKwh.toString().replace('.', '_')}"),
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
                                    onClick = { selectedKwh = valKwh }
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

            var customKwhInput by remember(selectedKwh) { mutableStateOf(selectedKwh.toString()) }

            OutlinedTextField(
                value = customKwhInput,
                onValueChange = { newVal ->
                    customKwhInput = newVal
                    val parsed = newVal.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        selectedKwh = parsed
                    }
                },
                label = { Text("Display or customize energy") },
                placeholder = { Text("e.g. 25.5") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_hours_text_field"),
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = "Energy icon"
                    )
                },
                trailingIcon = {
                    Text(
                        text = "kWh",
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
                            text = "$selectedKwh kWh × ${getCurrencySymbol()}${String.format("%.2f", station.pricePerKwh)}/kWh",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${getCurrencySymbol()}${String.format("%.2f", selectedKwh * station.pricePerKwh)}",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("live_amount_text")
                    )
                }

                Button(
                    onClick = {
                        viewModel.selectKwh(selectedKwh)
                        onNavigateToPreview(stationId, selectedKwh)
                    },
                    enabled = isAvailableToMe,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("continue_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAvailableToMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    )
                ) {
                    val btnText = if (isAvailableToMe) "Continue" else "Station already in use"
                    val btnIcon = if (isAvailableToMe) Icons.Default.ArrowForward else Icons.Default.Lock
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
    hours: Double, // Treat as kWh internally for compatibility with navigation signature
    onNavigateToSummary: (String) -> Unit,
    onBack: () -> Unit
) {
    val station = remember(stationId) { viewModel.repository.getStationById(stationId) }
    val bookingError by viewModel.bookingError.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val currentDriverId = viewModel.driverId.collectAsState().value
    val walletBalance by viewModel.driverWalletBalance.collectAsState()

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

    val totalCost = hours * station.pricePerKwh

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
                            Text("Rate per kWh", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${getCurrencySymbol()}${String.format("%.2f", station.pricePerKwh)}/kWh", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Energy", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$hours kWh", fontWeight = FontWeight.Bold)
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
                                "Your driver wallet balance (${getCurrencySymbol()}${String.format("%.2f", walletBalance)}) is locked to fund this checkout.",
                                style = MaterialTheme.typography.labelSmall,
                                color = successContentColors().copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            var showConfirmationDialog by remember { mutableStateOf(false) }

            if (showConfirmationDialog) {
                val dialogTitle = "Confirm Booking Details"
                val dialogText = "This will deduct ${getCurrencySymbol()}${String.format("%.2f", totalCost)} from your wallet balance to pay for $hours kWh of charging at ${station.stationName}. The booking will be requested immediately."
                val confirmBtnText = "Pay & Confirm"

                AlertDialog(
                    onDismissRequest = { showConfirmationDialog = false },
                    title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
                    text = { Text(dialogText) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showConfirmationDialog = false
                                viewModel.createBooking(
                                    stationId = stationId,
                                    driverId = currentDriverId,
                                    kwh = hours,
                                    price = station.pricePerKwh,
                                    onResult = { booking ->
                                        onNavigateToSummary(booking.id)
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(confirmBtnText)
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
                    text = "Confirm & Request Booking",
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
    onNavigateBackToHome: () -> Unit,
    onNavigateToScanner: () -> Unit = {}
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
    val totalKwhExpected = booking.selectedKwh

    val isTapoConfigured = remember(booking) { TapoP110Connector.isTapoConfigured(booking.stationId) }
    val tapoLogs by TapoP110Connector.logs.collectAsState()
    val tapoLoadWatts by TapoP110Connector.currentLoadWatts.collectAsState()

    LaunchedEffect(isSimulating) {
        if (isSimulating && isTapoConfigured) {
            TapoP110Connector.executeCommand(booking.stationId, TapoCommand.TURN_ON) {}
        }
    }

    LaunchedEffect(isSimulating, currentSimulationStep) {
        if (isSimulating) {
            while (simulationProgress < 1f) {
                delay(200)
                simulationProgress = (simulationProgress + currentSimulationStep).coerceAtMost(1f)
                if (isTapoConfigured) {
                    TapoP110Connector.updateTelemetry(
                        watts = 1650.0 + (java.util.Random().nextDouble() - 0.5) * 50.0, // active load ~ 1.65kW
                        energyAdded = simulationProgress * totalKwhExpected
                    )
                    TapoP110Connector.executeCommand(booking.stationId, TapoCommand.GET_ENERGY) {}
                }
            }
            if (isTapoConfigured) {
                TapoP110Connector.executeCommand(booking.stationId, TapoCommand.TURN_OFF) {}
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
                    val estimatedHours = booking.selectedKwh / chargerPower
                    val totalSeconds = (estimatedHours * 3600).toInt()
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
                                Text("Total Simulated Energy", style = MaterialTheme.typography.bodyMedium)
                                Text("${booking.selectedKwh} kWh", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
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

                    if (isTapoConfigured) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f)
                            ),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SettingsInputComponent,
                                            contentDescription = "Tapo Plug Active",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Tapo P110 IoT Controller",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }

                                    Surface(
                                        color = successContainerColors(),
                                        contentColor = successContentColors(),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Live Telemetry",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Active Socket Power", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = String.format(Locale.US, "%.1f W (%.3f kW)", tapoLoadWatts, tapoLoadWatts / 1000.0),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Energy Readout (Tapo)", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = String.format(Locale.US, "%.4f kWh", simulationProgress * totalKwhExpected),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("IP Socket Connection", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = TapoP110Connector.getTapoConfig(booking.stationId)?.ipAddress ?: "Offline",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Tapo Real-time Handshake & Encrypted API Console
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF0D0E15)
                            ),
                            border = BorderStroke(1.dp, Color(0xFF1F2030))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TAPO LOCAL PROTOCOL LOGGER",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00E5FF),
                                        letterSpacing = 1.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFF00E5FF), CircleShape)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                val scrollState = rememberScrollState()
                                LaunchedEffect(tapoLogs.size) {
                                    scrollState.animateScrollTo(scrollState.maxValue)
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (tapoLogs.isEmpty()) {
                                        Text(
                                            text = "[Console] Awaiting socket handshake packets...",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = Color.Gray
                                        )
                                    } else {
                                        tapoLogs.forEach { logItem ->
                                            Text(
                                                text = "[${logItem.timestamp}] [${logItem.type}] ${logItem.message}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                color = when (logItem.type) {
                                                    "TX" -> Color(0xFF38BDF8) // Blue for transmit
                                                    "RX" -> Color(0xFF00E5FF) // Green for receive
                                                    "ERROR" -> Color(0xFFEF4444) // Red for error
                                                    else -> Color(0xFFE2E8F0) // White/Gray for general info
                                                }
                                            )
                                        }
                                    }
                                }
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
                            "HOLD" -> "Charger Reserved & Held!"
                            else -> "Booking Confirmed!"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (booking.bookingStatus == "CANCELLED") MaterialTheme.colorScheme.error
                                else if (booking.bookingStatus == "HOLD") MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = when (booking.bookingStatus) {
                            "COMPLETED" -> "Your simulated session time has completed. Payment is processed securely!"
                            "CANCELLED" -> "This charging reservation has been cancelled. Any locked funds have been fully returned to your wallet balance."
                            "HOLD" -> "Your station charger is locked and reserved for you. Please reach the station, plug in your vehicle, and scan the QR code to pay and start charging."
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
                                    text = "Selected Charging Energy",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${booking.selectedKwh} kWh",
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
                                    text = "Price per kWh",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${getCurrencySymbol()}${String.format("%.2f", booking.pricePerKwh)}/kWh",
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

            // Scan QR to validate and enter Payment Mode for Hold bookings
            if (booking.bookingStatus == "HOLD") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onNavigateToScanner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("scan_qr_to_pay_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = "Scan")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Scan Station QR Code",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Cancellation Button for Active/Pending/Hold Bookings
            if (booking.bookingStatus == "PENDING" || booking.bookingStatus == "APPROVED" || booking.bookingStatus == "HOLD") {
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
                        text = if (booking.bookingStatus == "HOLD") "Release Charger Hold" else "Cancel Charging Reservation",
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
    onNavigateToLiveSession: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()

    val myStations = remember(stations) {
        stations.filter { 
            it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") 
        }
    }
    
    val myBookings = remember(bookings, myStations) {
        val myStationIds = myStations.map { it.id }.toSet()
        bookings.filter { it.stationId in myStationIds }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F2650))
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Host Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Manage your stations & earnings",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    
                    androidx.compose.material3.IconButton(
                        onClick = onBackToRoleSelection,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("host_logout_button")
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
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
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        color = Color(0xFF0F2650),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
            ) {
                // Background curve for top section
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (-60).dp)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Stats Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Stations", color = Color(0xFF6C727F), style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${myStations.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                        }
                        
                        Box(modifier = Modifier.width(1.dp).height(50.dp).background(Color(0xFFE2E8F0)))
                        
                        val totalEarnings = myBookings.filter { it.bookingStatus == "COMPLETED" }.sumOf { it.totalAmount }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Earnings", color = Color(0xFF6C727F), style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${getCurrencySymbol()}${String.format("%.2f", totalEarnings)}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                    }
                }

                // Quick Actions
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650), modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f).clickable { onNavigateToAddStation() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(48.dp).background(Color(0xFFE0E7FF), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.AddLocation, contentDescription = null, tint = Color(0xFF4338CA))
                            }
                            Text("Add Station", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f).clickable { onNavigateToStationList() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(48.dp).background(Color(0xFFDCFCE7), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.EvStation, contentDescription = null, tint = Color(0xFF15803D))
                            }
                            Text("My Stations", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToLiveSession() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(modifier = Modifier.size(48.dp).background(Color(0xFFFEF3C7), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFD97706))
                        }
                        Text("Monitor Live Session", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                    }
                }

                // Recent Bookings
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Driver Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                }
                
                if (myBookings.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.EventNote, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                            Text("No recent activity.", color = Color.Gray, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    myBookings.reversed().take(5).forEach { req ->
                        val stat = myStations.find { it.id == req.stationId }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp).background(Color(0xFFF1F5F9), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.ElectricCar, contentDescription = null, tint = Color(0xFF64748B))
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stat?.stationName ?: "Unknown Station", fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                    Text(req.bookingStatus, style = MaterialTheme.typography.bodySmall, color = if (req.bookingStatus == "COMPLETED") Color(0xFF10B981) else Color(0xFFF59E0B), fontWeight = FontWeight.SemiBold)
                                }
                                Text("${getCurrencySymbol()}${String.format("%.2f", req.totalAmount)}", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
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
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
                    androidx.compose.foundation.layout.FlowRow(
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
    val selectedLatitude = savedStateHandle?.getStateFlow<Double?>("selected_latitude", null)?.collectAsState()?.value
    val selectedLongitude = savedStateHandle?.getStateFlow<Double?>("selected_longitude", null)?.collectAsState()?.value

    val stations by viewModel.stations.collectAsState()
    val rankedStations by viewModel.rankedStations.collectAsState()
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

    var configuringTapoStationId by rememberSaveable { mutableStateOf<String?>(null) }
    var tapoIp by rememberSaveable { mutableStateOf("") }
    var tapoEmail by rememberSaveable { mutableStateOf("") }
    var tapoPass by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(configuringTapoStationId) {
        val sId = configuringTapoStationId
        if (sId != null) {
            val config = TapoP110Connector.getTapoConfig(sId)
            tapoIp = config?.ipAddress ?: "192.168.1.105"
            tapoEmail = config?.email ?: "tapo@chargemate.com"
            tapoPass = config?.pass ?: "tapo_password"
        }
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
            editPrice = String.format("%.2f", s.pricePerKwh)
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
                                                text = "${getCurrencySymbol()}${String.format("%.2f", item.pricePerKwh)}/kWh",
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

                    Button(
                        onClick = {
                            try {
                                val qrBitmap = generateQRCodeBitmap("chargemate://station/${station.id}", 512)
                                val savedUri = saveBitmapToStorage(context, qrBitmap, "ChargeMate_${station.stationName.replace(" ", "_")}_QR")
                                if (savedUri != null) {
                                    Toast.makeText(context, "QR Code saved to Pictures/ChargeMate!", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Failed to save QR Code to storage.", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_qr_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = "Save", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save QR Code to Local Storage", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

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

    if (configuringTapoStationId != null) {
        val sId = configuringTapoStationId!!
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { configuringTapoStationId = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SettingsInputComponent,
                        contentDescription = "Tapo Configuration",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Tapo P110 Plug Setup",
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Configure direct local communication with a TP-Link Tapo P110 Smart Plug. The app sends encrypted local commands (handshake/AES) to toggle the socket and monitor power usage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = tapoIp,
                        onValueChange = { tapoIp = it },
                        label = { Text("Plug IP Address") },
                        placeholder = { Text("192.168.1.105") },
                        modifier = Modifier.fillMaxWidth().testTag("tapo_ip_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = tapoEmail,
                        onValueChange = { tapoEmail = it },
                        label = { Text("Tapo Account Email") },
                        placeholder = { Text("tapo@chargemate.com") },
                        modifier = Modifier.fillMaxWidth().testTag("tapo_email_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = tapoPass,
                        onValueChange = { tapoPass = it },
                        label = { Text("Tapo Account Password") },
                        modifier = Modifier.fillMaxWidth().testTag("tapo_password_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tapoIp.isNotBlank() && tapoEmail.isNotBlank() && tapoPass.isNotBlank()) {
                            TapoP110Connector.registerTapoDevice(sId, tapoIp, tapoEmail, tapoPass)
                            Toast.makeText(context, "Tapo P110 plug linked successfully!", Toast.LENGTH_SHORT).show()
                            configuringTapoStationId = null
                        } else {
                            Toast.makeText(context, "All fields are required.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("tapo_dialog_save")
                ) {
                    Text("Link Plug")
                }
            },
            dismissButton = {
                Row {
                    if (TapoP110Connector.isTapoConfigured(sId)) {
                        TextButton(
                            onClick = {
                                TapoP110Connector.removeTapoDevice(sId)
                                Toast.makeText(context, "Tapo P110 plug disconnected.", Toast.LENGTH_SHORT).show()
                                configuringTapoStationId = null
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Disconnect")
                        }
                    }
                    TextButton(
                        onClick = { configuringTapoStationId = null }
                    ) {
                        Text("Cancel")
                    }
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
                        label = { Text("Price per kWh (${getCurrencySymbol()})") },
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
                                pricePerKwh = parsedP,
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
// DYNAMIC HIGH-FIDELITY QR CODE CANVAS (ZXing Real QR Renderer)
// ==========================================

@Composable
fun QRCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val qrCodeBitmap = remember(content) {
        try {
            generateQRCodeBitmap(content, 256)
        } catch (e: Exception) {
            null
        }
    }

    if (qrCodeBitmap != null) {
        androidx.compose.foundation.Image(
            bitmap = qrCodeBitmap.asImageBitmap(),
            contentDescription = "Real QR Code",
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text("Error generating QR", style = MaterialTheme.typography.bodySmall, color = color)
        }
    }
}

// Helper utility to generate real Bitmap from content string using ZXing
fun generateQRCodeBitmap(content: String, size: Int): Bitmap {
    val writer = com.google.zxing.qrcode.QRCodeWriter()
    val hints = java.util.HashMap<com.google.zxing.EncodeHintType, Any>()
    hints[com.google.zxing.EncodeHintType.CHARACTER_SET] = "UTF-8"
    hints[com.google.zxing.EncodeHintType.MARGIN] = 1
    
    val bitMatrix = writer.encode(content, com.google.zxing.BarcodeFormat.QR_CODE, size, size, hints)
    val width = bitMatrix.width
    val height = bitMatrix.height
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val offset = y * width
        for (x in 0 until width) {
            pixels[offset + x] = if (bitMatrix.get(x, y)) {
                android.graphics.Color.BLACK
            } else {
                android.graphics.Color.WHITE
            }
        }
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap
}

// Helper utility to save generated Bitmap to local gallery storage
fun saveBitmapToStorage(context: android.content.Context, bitmap: Bitmap, fileName: String): android.net.Uri? {
    val contentValues = android.content.ContentValues().apply {
        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "$fileName.png")
        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/ChargeMate")
            put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }
    
    val resolver = context.contentResolver
    val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    
    if (uri != null) {
        try {
            resolver.openOutputStream(uri)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            return uri
        } catch (e: java.lang.Exception) {
            android.util.Log.e("QRUtils", "Failed to save bitmap to storage", e)
        }
    }
    return null
}

// ==========================================
// DIRECT PLUG & CHARGE PLUG CONTROL DASHBOARD
// ==========================================
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

@Composable
fun StationPlugControlScreen(
    viewModel: ChargeMateViewModel,
    stationId: String,
    onBack: () -> Unit
) {
    val station = viewModel.stations.collectAsState().value.find { it.id == stationId }
    val walletBalance by viewModel.driverWalletBalance.collectAsState()
    val isCharging by viewModel.isPlugCharging.collectAsState()
    val liveKwh by viewModel.plugChargingKwhUsage.collectAsState()
    val liveCost by viewModel.plugChargingCost.collectAsState()
    val targetKwhLimit by viewModel.plugChargingTargetKwh.collectAsState()
    val ocppStatus by viewModel.ocppManager.connectionStatus.collectAsState()
    val ocppLastMessage by viewModel.ocppManager.lastOcppMessage.collectAsState()

    var customTargetKwh by remember { mutableStateOf(25.0) }
    var showReceiptDialog by remember { mutableStateOf(false) }
    var actualFinalKwh by remember { mutableStateOf(0.0) }
    var actualFinalCost by remember { mutableStateOf(0.0) }
    var connectionStatus by remember { mutableStateOf("Ready to Plug In") } // "Connecting", "Relay ON", "Charging"

    // Real-time charger simulation when active
    LaunchedEffect(isCharging) {
        if (isCharging) {
            connectionStatus = "Activating Socket..."
            delay(1200)
            connectionStatus = "Relay Connected & ON"
            delay(800)
            connectionStatus = "Delivering Power..."
            
            val priceRate = station?.pricePerKwh ?: 1.5
            var currentKwh = 0.0
            while (viewModel.isPlugCharging.value && currentKwh < customTargetKwh) {
                delay(300) // update tick
                // Increment based on station power output (faster simulation: 0.15 kWh per tick)
                currentKwh += 0.15
                if (currentKwh > customTargetKwh) {
                    currentKwh = customTargetKwh
                }
                val cost = currentKwh * priceRate
                viewModel.updatePlugChargingUsage(currentKwh, cost)
            }
            if (currentKwh >= customTargetKwh && viewModel.isPlugCharging.value) {
                // Auto stop on target reached
                actualFinalKwh = currentKwh
                actualFinalCost = currentKwh * priceRate
                viewModel.endPlugCharging(actualFinalKwh, actualFinalCost)
                showReceiptDialog = true
            }
        } else {
            connectionStatus = "Ready to Plug In"
        }
    }

    if (showReceiptDialog) {
        AlertDialog(
            onDismissRequest = { showReceiptDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Session Completed", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        "The IoT power relay has been safely shut off. The plug supply is now inactive.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Station", style = MaterialTheme.typography.labelMedium)
                                Text(station?.stationName ?: "Unknown Charger", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Consumed Energy", style = MaterialTheme.typography.labelMedium)
                                Text(String.format("%.2f kWh", actualFinalKwh), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Unit Price", style = MaterialTheme.typography.labelMedium)
                                Text("${getCurrencySymbol()}${String.format("%.2f", station?.pricePerKwh ?: 1.5)}/kWh", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Total Charged", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${getCurrencySymbol()}${String.format("%.2f", actualFinalCost)}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Text(
                        "Deducted directly from your wallet balance. Thank you for using ChargeMate!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReceiptDialog = false
                        onBack()
                    },
                    modifier = Modifier.testTag("receipt_dialog_close")
                ) {
                    Text("Back to Map")
                }
            }
        )
    }

    if (isCharging) {
        // FULL-SCREEN LOCK-SCREEN DOMINANT LAYOUT (Midnight/Slate dark gradient)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A), // Slate 900
                            Color(0xFF020617)  // Slate 950
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row: Station name & active status pulse
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Surface(
                        color = Color(0xFF1955A5).copy(alpha = 0.15f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0xFF1955A5))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(0xFF1955A5), CircleShape)
                            )
                            Text(
                                text = "CHARGING ACTIVE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1955A5)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = station?.stationName ?: "NACS High-Output Stand",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = station?.address ?: "Location Address",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }

                // Middle: HUGE Numbers readable at a distance!
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = Color(0xFF1955A5), // teal
                        modifier = Modifier.size(64.dp)
                    )
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "%.2f kWh", liveKwh),
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "DELIVERED",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.5f),
                            letterSpacing = 2.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${getCurrencySymbol()}${String.format(Locale.US, "%.2f", liveCost)}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1955A5)
                        )
                        Text(
                            text = "ACCUMULATED COST",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f),
                            letterSpacing = 1.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val progress = (liveKwh / customTargetKwh).toFloat().coerceIn(0f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(280.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF1955A5),
                            trackColor = Color.White.copy(alpha = 0.1f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        val remainingKwh = (customTargetKwh - liveKwh).coerceAtLeast(0.0)
                        val power = station?.powerKw ?: 11.0
                        val hoursLeft = remainingKwh / power
                        val totalSecondsLeft = (hoursLeft * 3600).toInt()
                        val minLeft = totalSecondsLeft / 60
                        val secLeft = totalSecondsLeft % 60
                        val timeRemainingText = if (minLeft > 0) "${minLeft}m ${secLeft}s remaining" else "${secLeft}s remaining"

                        Text(
                            text = timeRemainingText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Target limit: ${String.format(Locale.US, "%.1f", customTargetKwh)} kWh",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }
                }

                // Bottom: Prominent Stop Button
                Button(
                    onClick = {
                        actualFinalKwh = liveKwh
                        actualFinalCost = liveCost
                        viewModel.endPlugCharging(actualFinalKwh, actualFinalCost)
                        showReceiptDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(bottom = 12.dp)
                        .testTag("end_charging_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "STOP CHARGING",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    } else {
        Scaffold(
            topBar = {
                androidx.compose.material3.TopAppBar(
                    title = { Text("Plug Control Dashboard", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                onBack()
                            }
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Station Details Banner Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.EvStation, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(station?.stationName ?: "NACS High-Output Stand", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(station?.address ?: "Location Address", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.material3.SuggestionChip(
                                    onClick = {},
                                    label = { Text(station?.chargerType ?: "CCS Type 2") }
                                )
                                androidx.compose.material3.SuggestionChip(
                                    onClick = {},
                                    label = { Text("${station?.powerKw ?: 11.0} kW") }
                                )
                            }
                        }
                    }
                }

                // Pricing Rate Banner (No Payment Flow upfront)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("HOST SET PRICING RATE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${getCurrencySymbol()}${String.format("%.2f", station?.pricePerKwh ?: 1.5)}",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "per kWh",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "No upfront bookings or deposit holds. Pay only for the exact amount of kilowatt-hours consumed. Power supply is activated instantly.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Wallet Balance Info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("YOUR WALLET BALANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${getCurrencySymbol()}${String.format("%.2f", walletBalance)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.topUpWallet(20.0) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.primary),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("plug_top_up")
                        ) {
                            Text("Top-Up $20", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Pre-charging config & target setup
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("TARGET CHARGING LIMIT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Desired Energy Target:", style = MaterialTheme.typography.bodyMedium)
                            Text(String.format("%.1f kWh", customTargetKwh), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }

                        Slider(
                            value = customTargetKwh.toFloat(),
                            onValueChange = { customTargetKwh = it.toDouble() },
                            valueRange = 5f..80f,
                            steps = 15,
                            modifier = Modifier.testTag("energy_limit_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15.0, 30.0, 50.0).forEach { amount ->
                                OutlinedButton(
                                    onClick = { customTargetKwh = amount },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (customTargetKwh == amount) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                    ),
                                    border = BorderStroke(1.dp, if (customTargetKwh == amount) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text("${amount.toInt()} kWh", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Estimated Maximum Cost:", style = MaterialTheme.typography.bodyMedium)
                            Text("${getCurrencySymbol()}${String.format("%.2f", customTargetKwh * (station?.pricePerKwh ?: 1.5))}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }

                // START CHARGING ACTION BUTTON
                Button(
                    onClick = {
                        viewModel.startPlugCharging(stationId, customTargetKwh)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_plug_charging_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Activate Plug & Start Charging", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

