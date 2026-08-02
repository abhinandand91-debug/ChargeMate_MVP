package com.example

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.chargemate.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ChargeMateViewModel

// Sealed Class representing type-safe routing destinations for ChargeMate MVP
sealed class ChargeMateRoute(val route: String) {
    object Login : ChargeMateRoute("login")
    object DriverHome : ChargeMateRoute("driver_home")
    object QRScanner : ChargeMateRoute("qr_scanner")
    
    object TimeSelection : ChargeMateRoute("time_selection/{stationId}") {
        fun createRoute(stationId: String) = "time_selection/$stationId"
    }
    
    object AmountPreview : ChargeMateRoute("amount_preview/{stationId}/{hours}") {
        fun createRoute(stationId: String, hours: Double) = "amount_preview/$stationId/$hours"
    }
    
    object Summary : ChargeMateRoute("summary/{bookingId}") {
        fun createRoute(bookingId: String) = "summary/$bookingId"
    }
    
    object Favorites : ChargeMateRoute("favorites")
    object MyVehicles : ChargeMateRoute("my_vehicles")
    object ChargingHistory : ChargeMateRoute("charging_history")
    object Wallet : ChargeMateRoute("wallet")
    
    object HostHome : ChargeMateRoute("host_home")
    object HostLiveSession : ChargeMateRoute("host_live_session")
    object HostEarnings : ChargeMateRoute("host_earnings")
    object AddStation : ChargeMateRoute("add_station_form")
    object EditStation : ChargeMateRoute("edit_station_form/{stationId}") {
        fun createRoute(stationId: String) = "edit_station_form/$stationId"
    }
    object HostStationList : ChargeMateRoute("host_station_list")
    object StationMap : ChargeMateRoute("station_map")
    object LocationPicker : ChargeMateRoute("location_picker")
}


class MainActivity : ComponentActivity(), com.razorpay.PaymentResultWithDataListener {
    
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    
    override fun onPaymentSuccess(razorpayPaymentID: String?, paymentData: com.razorpay.PaymentData?) {
        paymentData?.let {
            com.example.ui.screens.chargemate.RazorpayResultHandler.resultFlow.tryEmit(com.example.ui.screens.chargemate.RazorpayResult.Success(it))
        }
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: com.razorpay.PaymentData?) {
        com.example.ui.screens.chargemate.RazorpayResultHandler.resultFlow.tryEmit(com.example.ui.screens.chargemate.RazorpayResult.Error(code, response, paymentData))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.razorpay.Checkout.preload(applicationContext)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                ChargeMateApp()
            }
        }
    }
}

@Composable
fun ChargeMateApp() {
    val navController = rememberNavController()
    val chargeMateViewModel: ChargeMateViewModel = viewModel()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Request permissions on launch
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }
    
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val permissions = mutableListOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.CAMERA
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }


    val sharedPrefs = androidx.compose.runtime.remember(context) {
        context.getSharedPreferences("chargemate_prefs", android.content.Context.MODE_PRIVATE)
    }

    val intent = (context as? android.app.Activity)?.intent
    val targetStationId = intent?.getStringExtra("stationId")
    androidx.compose.runtime.LaunchedEffect(targetStationId) {
        if (!targetStationId.isNullOrEmpty()) {
            navController.navigate(ChargeMateRoute.TimeSelection.createRoute(targetStationId))
        }
    }


    NavHost(
        navController = navController,
        startDestination = ChargeMateRoute.Login.route,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Server-Auth-Only Authentication Login Screen
        composable(ChargeMateRoute.Login.route) {
            LoginScreen(
                viewModel = chargeMateViewModel,
                onNavigateToDriver = {
                    val hasSeenOnboarding = sharedPrefs.getBoolean("has_seen_onboarding", false)
                    if (hasSeenOnboarding) {
                        navController.navigate(ChargeMateRoute.DriverHome.route) {
                            popUpTo(ChargeMateRoute.Login.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate("onboarding/driver") {
                            popUpTo(ChargeMateRoute.Login.route) { inclusive = true }
                        }
                    }
                },
                onNavigateToHost = {
                    val hasSeenOnboarding = sharedPrefs.getBoolean("has_seen_onboarding", false)
                    if (hasSeenOnboarding) {
                        navController.navigate(ChargeMateRoute.HostHome.route) {
                            popUpTo(ChargeMateRoute.Login.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate("onboarding/host") {
                            popUpTo(ChargeMateRoute.Login.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // 1.5. Post-Login Onboarding Screen (3 Swipe Cards explaining roles and socket focus)
        composable(
            route = "onboarding/{targetRole}",
            arguments = listOf(navArgument("targetRole") { type = NavType.StringType })
        ) { backStackEntry ->
            val targetRole = backStackEntry.arguments?.getString("targetRole") ?: "driver"
            OnboardingScreen(
                targetRole = targetRole,
                onOnboardingComplete = {
                    sharedPrefs.edit().putBoolean("has_seen_onboarding", true).apply()
                    val destination = if (targetRole == "driver") {
                        ChargeMateRoute.DriverHome.route
                    } else {
                        ChargeMateRoute.HostHome.route
                    }
                    navController.navigate(destination) {
                        popUpTo("onboarding/{targetRole}") { inclusive = true }
                    }
                }
            )
        }

        // 2. Driver Home Screen (Peer Charger Map - Default Dashboard)
        composable(ChargeMateRoute.DriverHome.route) {
            DriverDashboardScreen(
                viewModel = chargeMateViewModel,
                onNavigateToScanner = {
                    navController.navigate(ChargeMateRoute.QRScanner.route)
                },
                onNavigateToStationDetails = { stationId ->
                    navController.navigate(ChargeMateRoute.TimeSelection.createRoute(stationId))
                },
                onNavigateToFavorites = {
                    navController.navigate(ChargeMateRoute.Favorites.route)
                },
                onNavigateToMyVehicles = {
                    navController.navigate(ChargeMateRoute.MyVehicles.route)
                },
                onNavigateToChargingHistory = {
                    navController.navigate(ChargeMateRoute.ChargingHistory.route)
                },
                onLogout = {
                    chargeMateViewModel.logout()
                    navController.navigate(ChargeMateRoute.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 3. QR Code Scanner Placeholder Screen
        composable(ChargeMateRoute.QRScanner.route) {
            QRScannerPlaceholderScreen(
                viewModel = chargeMateViewModel,
                onStationScanned = { stationId ->
                    navController.navigate(ChargeMateRoute.TimeSelection.createRoute(stationId)) {
                        popUpTo(ChargeMateRoute.QRScanner.route) { this.inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 4. Charging Time (Duration) Selection Screen
        composable(
            route = ChargeMateRoute.TimeSelection.route,
            arguments = listOf(navArgument("stationId") { type = NavType.StringType }),
            deepLinks = listOf(
                androidx.navigation.navDeepLink { uriPattern = "chargemate://station/{stationId}" },
                androidx.navigation.navDeepLink { uriPattern = "https://chargemate.com/station/{stationId}" },
                androidx.navigation.navDeepLink { uriPattern = "http://chargemate.com/station/{stationId}" }
            )
        ) { backStackEntry ->
            val stationId = backStackEntry.arguments?.getString("stationId") ?: ""
            ChargingModeSelectionScreen(
                viewModel = chargeMateViewModel,
                stationId = stationId,
                onNavigateToSummary = { bookingId ->
                    navController.navigate(ChargeMateRoute.Summary.createRoute(bookingId)) {
                        popUpTo(ChargeMateRoute.StationMap.route) { this.inclusive = false }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 6. Charging Summary Screen (Active charging & Receipt)
        composable(
            route = ChargeMateRoute.Summary.route,
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
            ChargingSummaryScreen(
                viewModel = chargeMateViewModel,
                bookingId = bookingId,
                onNavigateBackToHome = {
                    navController.navigate(ChargeMateRoute.DriverHome.route) {
                        popUpTo(ChargeMateRoute.DriverHome.route) { inclusive = true }
                    }
                },
                onNavigateToScanner = {
                    navController.navigate(ChargeMateRoute.QRScanner.route)
                }
            )
        }

        // 7. Host Dashboard Settings manager Home Screen
        
        composable(ChargeMateRoute.Favorites.route) {
            com.example.ui.screens.chargemate.FavoritesScreen(
                viewModel = chargeMateViewModel,
                onNavigateBack = { navController.popBackStack() },
                onFindNearest = { 
                    navController.popBackStack(ChargeMateRoute.DriverHome.route, inclusive = false)
                }
            )
        }
        
        composable(ChargeMateRoute.MyVehicles.route) {
            com.example.ui.screens.chargemate.MyVehiclesScreen(
                viewModel = chargeMateViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
                composable(ChargeMateRoute.Wallet.route) {
            com.example.ui.screens.chargemate.WalletScreen(
                viewModel = chargeMateViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(ChargeMateRoute.ChargingHistory.route) {
            com.example.ui.screens.chargemate.ChargingHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToWallet = { navController.navigate(ChargeMateRoute.Wallet.route) }
            )
        }

        composable(ChargeMateRoute.HostHome.route) {
            HostHomeScreen(
                viewModel = chargeMateViewModel,
                onNavigateToAddStation = {
                    navController.navigate(ChargeMateRoute.AddStation.route)
                },
                onNavigateToEarnings = {
                    navController.navigate(ChargeMateRoute.HostEarnings.route)
                },
                onNavigateToLiveSession = {
                    navController.navigate(ChargeMateRoute.HostLiveSession.route)
                },
                onNavigateToStationList = {
                    navController.navigate(ChargeMateRoute.HostStationList.route)
                },
                onBackToRoleSelection = {
                    chargeMateViewModel.logout()
                    navController.navigate(ChargeMateRoute.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 8. Register a New Host Charging Station Screen
        composable(ChargeMateRoute.AddStation.route) {
            AddChargingStationScreen(
                viewModel = chargeMateViewModel,
                navController = navController,
                stationId = null,
                onNavigateToPicker = {
                    navController.navigate(ChargeMateRoute.LocationPicker.route)
                },
                onSubmitSuccess = {
                    navController.navigate(ChargeMateRoute.HostStationList.route) {
                        popUpTo(ChargeMateRoute.HostHome.route) { this.inclusive = false }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = ChargeMateRoute.EditStation.route,
            arguments = listOf(androidx.navigation.navArgument("stationId") { type = androidx.navigation.NavType.StringType })
        ) { backStackEntry ->
            val stationId = backStackEntry.arguments?.getString("stationId") ?: ""
            AddChargingStationScreen(
                viewModel = chargeMateViewModel,
                navController = navController,
                stationId = stationId,
                onNavigateToPicker = {
                    navController.navigate(ChargeMateRoute.LocationPicker.route)
                },
                onSubmitSuccess = {
                    navController.navigate(ChargeMateRoute.HostStationList.route) {
                        popUpTo(ChargeMateRoute.HostHome.route) { this.inclusive = false }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 9. Host Charging Station List Screen (Manage prices)
        composable(ChargeMateRoute.HostEarnings.route) {
            com.example.ui.screens.chargemate.HostEarningsScreen(
                viewModel = chargeMateViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(ChargeMateRoute.HostLiveSession.route) {
            com.example.ui.screens.chargemate.HostLiveSessionScreen(
                viewModel = chargeMateViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToHistory = { navController.navigate(ChargeMateRoute.HostEarnings.route) }
            )
        }

        composable(ChargeMateRoute.HostStationList.route) {
            HostStationListScreen(
                viewModel = chargeMateViewModel,
                navController = navController,
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 10. Driver Station List Screen
        composable(ChargeMateRoute.StationMap.route) {
            DriverHomeScreen(
                viewModel = chargeMateViewModel,
                onSelectStation = { stationId ->
                    navController.navigate(ChargeMateRoute.TimeSelection.createRoute(stationId))
                },
                onNavigateToScanner = {
                    navController.navigate(ChargeMateRoute.QRScanner.route)
                },
                onNavigateToMap = {
                    navController.popBackStack()
                },
                onBackToRoleSelection = {
                    navController.popBackStack()
                }
            )
        }

        // 11. Location Picker Screen (Host drops pin)
        composable(ChargeMateRoute.LocationPicker.route) {
            LocationPickerScreen(
                navController = navController,
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

// Extension to safely read Int types from bundle arguments
private fun android.os.Bundle.getScalarInt(key: String): Int {
    return this.getInt(key, 1)
}
