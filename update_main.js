const fs = require('fs');

let code = fs.readFileSync('app/src/main/java/com/example/MainActivity.kt', 'utf8');

// We also need to import DriverDashboardScreen if it's not imported.
// But it's in the same package (com.example.ui.screens.chargemate) as StationMapScreen.

let searchStr = `        composable(ChargeMateRoute.DriverHome.route) {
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
        }`;

let replacement = `        composable(ChargeMateRoute.DriverHome.route) {
            DriverDashboardScreen(
                viewModel = chargeMateViewModel,
                onNavigateToScanner = {
                    navController.navigate(ChargeMateRoute.QRScanner.route)
                },
                onNavigateToStationDetails = { stationId ->
                    navController.navigate(ChargeMateRoute.TimeSelection.createRoute(stationId))
                },
                onLogout = {
                    chargeMateViewModel.logout()
                    navController.navigate(ChargeMateRoute.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }`;

code = code.replace(searchStr, replacement);
fs.writeFileSync('app/src/main/java/com/example/MainActivity.kt', code);
