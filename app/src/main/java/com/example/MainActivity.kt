package com.example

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
    
    object HostHome : ChargeMateRoute("host_home")
    object AddStation : ChargeMateRoute("add_station_form")
    object HostStationList : ChargeMateRoute("host_station_list")
    object StationMap : ChargeMateRoute("station_map")
    object LocationPicker : ChargeMateRoute("location_picker")
    object StationPlugControl : ChargeMateRoute("station_plug_control/{stationId}") {
        fun createRoute(stationId: String) = "station_plug_control/$stationId"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                    navController.navigate(ChargeMateRoute.DriverHome.route) {
                        popUpTo(ChargeMateRoute.Login.route) { inclusive = true }
                    }
                },
                onNavigateToHost = {
                    navController.navigate(ChargeMateRoute.HostHome.route) {
                        popUpTo(ChargeMateRoute.Login.route) { inclusive = true }
                    }
                }
            )
        }

        // 2. Driver Home Screen (Peer Charger Map - Default Dashboard)
        composable(ChargeMateRoute.DriverHome.route) {
            StationMapScreen(
                viewModel = chargeMateViewModel,
                onSelectStation = { stationId ->
                    navController.navigate(ChargeMateRoute.TimeSelection.createRoute(stationId))
                },
                onBack = {
                    chargeMateViewModel.logout()
                    navController.navigate(ChargeMateRoute.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToScanner = {
                    navController.navigate(ChargeMateRoute.QRScanner.route)
                },
                onNavigateToList = {
                    navController.navigate(ChargeMateRoute.StationMap.route)
                }
            )
        }

        // 3. QR Code Scanner Placeholder Screen
        composable(ChargeMateRoute.QRScanner.route) {
            QRScannerPlaceholderScreen(
                viewModel = chargeMateViewModel,
                onStationScanned = { stationId ->
                    navController.navigate(ChargeMateRoute.StationPlugControl.createRoute(stationId)) {
                        popUpTo(ChargeMateRoute.QRScanner.route) { this.inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 3b. Direct Plug & Supply Plug Control Dashboard (Bypassing upfront payment details/holds)
        composable(
            route = ChargeMateRoute.StationPlugControl.route,
            arguments = listOf(navArgument("stationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val stationId = backStackEntry.arguments?.getString("stationId") ?: ""
            StationPlugControlScreen(
                viewModel = chargeMateViewModel,
                stationId = stationId,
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
            ChargingTimeSelectionScreen(
                viewModel = chargeMateViewModel,
                stationId = stationId,
                onNavigateToPreview = { statId, hours ->
                    navController.navigate(ChargeMateRoute.AmountPreview.createRoute(statId, hours))
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // 5. Charging Amount Preview & Confirmation Screen
        composable(
            route = ChargeMateRoute.AmountPreview.route,
            arguments = listOf(
                navArgument("stationId") { type = NavType.StringType },
                navArgument("hours") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val stationId = backStackEntry.arguments?.getString("stationId") ?: ""
            val hoursStr = backStackEntry.arguments?.getString("hours") ?: "1.0"
            val hours = hoursStr.toDoubleOrNull() ?: 1.0
            ChargingAmountPreviewScreen(
                viewModel = chargeMateViewModel,
                stationId = stationId,
                hours = hours,
                onNavigateToSummary = { bookingId ->
                    navController.navigate(ChargeMateRoute.Summary.createRoute(bookingId)) {
                        popUpTo(ChargeMateRoute.DriverHome.route) { this.inclusive = false }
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
        composable(ChargeMateRoute.HostHome.route) {
            HostHomeScreen(
                viewModel = chargeMateViewModel,
                onNavigateToAddStation = {
                    navController.navigate(ChargeMateRoute.AddStation.route)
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
