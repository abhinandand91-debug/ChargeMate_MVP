import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """fun DriverProfileTab(viewModel: ChargeMateViewModel, onLogout: () -> Unit, onManageVehicles: () -> Unit) {"""
    replacement = """fun DriverProfileTab(viewModel: ChargeMateViewModel, onLogout: () -> Unit, onManageVehicles: () -> Unit, onNavigateToFavorites: () -> Unit, onNavigateToWallet: () -> Unit) {"""

    if target in content:
        content = content.replace(target, replacement)
        
    target2 = """DriverTab.Profile -> DriverProfileTab(viewModel, onLogout, onManageVehicles = { showProfilesManagerGlobal = true })"""
    replacement2 = """DriverTab.Profile -> DriverProfileTab(viewModel, onLogout, onManageVehicles = { showProfilesManagerGlobal = true }, onNavigateToFavorites = onNavigateToFavorites, onNavigateToWallet = onNavigateToWallet)"""
    
    if target2 in content:
        content = content.replace(target2, replacement2)

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
