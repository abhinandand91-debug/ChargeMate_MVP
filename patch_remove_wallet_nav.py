import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """    onNavigateToMyVehicles: () -> Unit,
    onNavigateToChargingHistory: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onLogout: () -> Unit
) {"""
    replacement = """    onNavigateToMyVehicles: () -> Unit,
    onNavigateToChargingHistory: () -> Unit,
    onLogout: () -> Unit
) {"""

    if target in content:
        content = content.replace(target, replacement)
        
    target2 = """                    DriverTab.Profile -> DriverProfileTab(viewModel, onLogout, onManageVehicles = { showProfilesManagerGlobal = true }, onNavigateToFavorites = onNavigateToFavorites, onNavigateToWallet = onNavigateToWallet)"""
    replacement2 = """                    DriverTab.Profile -> DriverProfileTab(viewModel, onLogout, onManageVehicles = { showProfilesManagerGlobal = true }, onNavigateToFavorites = onNavigateToFavorites, onNavigateToWallet = { currentTab = DriverTab.Wallet })"""
    
    if target2 in content:
        content = content.replace(target2, replacement2)

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')

def patch_main(filename):
    with open(filename, 'r') as f:
        content = f.read()
        
    target = """                onNavigateToChargingHistory = {
                    navController.navigate(ChargeMateRoute.ChargingHistory.route)
                },
                onNavigateToWallet = {
                    navController.navigate(ChargeMateRoute.Wallet.route)
                },
                onLogout = {"""
    replacement = """                onNavigateToChargingHistory = {
                    navController.navigate(ChargeMateRoute.ChargingHistory.route)
                },
                onLogout = {"""
    
    if target in content:
        content = content.replace(target, replacement)
    
    with open(filename, 'w') as f:
        f.write(content)
        
patch_main('app/src/main/java/com/example/MainActivity.kt')
