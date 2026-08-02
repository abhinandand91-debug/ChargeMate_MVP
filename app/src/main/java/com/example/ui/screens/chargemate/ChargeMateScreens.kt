@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.example.ui.screens.chargemate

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


private fun getRemainingOccupiedTimeText(booking: ChargingBooking?): String {
    if (booking == null) return "Occupied"
    val createdAtStr = booking.createdAt ?: return "Occupied"
    
    if (false) {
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
    var email by remember { mutableStateOf(if (BuildConfig.DEBUG) "driver@plugspoint.com" else "") }
    var password by remember { mutableStateOf(if (BuildConfig.DEBUG) "password" else "") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    
    var showOtpDialog by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    
    val isAuthenticating by viewModel.isAuthenticating.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val useLiveServer by viewModel.useLiveServer.collectAsState()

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
                                email = "driver@plugspoint.com"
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
                                email = "host@plugspoint.com"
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
                if (isSignUpMode) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        placeholder = { Text("e.g. John Doe") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Person Icon"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_name_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    placeholder = { 
                        Text(
                            if (selectedRole == ChargeMateRole.DRIVER) 
                                "driver@plugspoint.com" 
                            else 
                                "host@plugspoint.com"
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
                                placeholder = { Text("e.g. https://plugspoint-backend-production.up.railway.app") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_live_server_url_input"),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Use your real hosted backend URL (e.g. https://plugspoint-backend-production.up.railway.app). For physical device, use your PC's local IP (e.g. http://192.168.1.50:3000).",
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
                    if (isSignUpMode) {
                        viewModel.registerWithServer(
                            name = fullName,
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
                    } else {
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
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("auth_submit_button"),
                enabled = !isAuthenticating && email.isNotBlank() && password.isNotBlank() && (!isSignUpMode || fullName.isNotBlank()),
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
                        text = if (isSignUpMode) "Sign Up" else "Log In",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = { isSignUpMode = !isSignUpMode }
            ) {
                Text(
                    text = if (isSignUpMode) "Already have an account? Log In" else "Don't have an account? Sign Up",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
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
                if (!useLiveServer) {
                    OutlinedButton(
                        onClick = {
                            val googleEmail = if (selectedRole == ChargeMateRole.DRIVER) "google.driver@plugspoint.com" else "google.host@plugspoint.com"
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
                }

                // Phone OTP Button
                if (com.example.BuildConfig.DEBUG) {
                    OutlinedButton(
                        onClick = {
                            showOtpDialog = true
                        },
                        modifier = if (!useLiveServer) Modifier.weight(1f).height(48.dp).testTag("otp_login_button") else Modifier.fillMaxWidth().height(48.dp).testTag("otp_login_button"),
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
                            if (BuildConfig.DEBUG && otpCode == "1234") {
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
    val useLiveServer by viewModel.useLiveServer.collectAsState()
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
                                                text = if (useLiveServer) "This adds test credit directly to your wallet for demo purposes — no card is charged, but the balance is real and can be used to pay hosts for actual charging sessions." else "This is a secure Sandbox/MVP environment. Real credit cards or bank accounts are not processed. No real-world currency will be charged.",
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
                                b.bookingStatus == "ACTIVE" ||
                                false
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
                                            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                            androidx.compose.foundation.layout.FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
