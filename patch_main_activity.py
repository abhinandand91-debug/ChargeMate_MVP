import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

old_earnings = """        composable(ChargeMateRoute.HostEarnings.route) {
            com.example.ui.screens.chargemate.HostEarningsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }"""
new_earnings = """        composable(ChargeMateRoute.HostEarnings.route) {
            com.example.ui.screens.chargemate.HostEarningsScreen(
                viewModel = chargeMateViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }"""

old_live_session = """        composable(ChargeMateRoute.HostLiveSession.route) {
            com.example.ui.screens.chargemate.HostLiveSessionScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }"""
new_live_session = """        composable(ChargeMateRoute.HostLiveSession.route) {
            com.example.ui.screens.chargemate.HostLiveSessionScreen(
                viewModel = chargeMateViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToHistory = { navController.navigate(ChargeMateRoute.HostEarnings.route) }
            )
        }"""

content = content.replace(old_earnings, new_earnings)
content = content.replace(old_live_session, new_live_session)

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)
print("MainActivity Patched")
