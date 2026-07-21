import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # DriverDashboardScreen signature
    target = """    onNavigateToMyVehicles: () -> Unit,
    onNavigateToChargingHistory: () -> Unit,
    onLogout: () -> Unit
) {"""
    replacement = """    onNavigateToMyVehicles: () -> Unit,
    onNavigateToChargingHistory: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onLogout: () -> Unit
) {"""

    if target in content:
        content = content.replace(target, replacement)
        
    target2 = """ProfileItem("Wallet", Icons.Default.AccountBalanceWallet, action = { android.widget.Toast.makeText(context, "Wallet clicked", android.widget.Toast.LENGTH_SHORT).show() }),"""
    replacement2 = """ProfileItem("Wallet", Icons.Default.AccountBalanceWallet, action = { onNavigateToWallet() }),"""
    if target2 in content:
        content = content.replace(target2, replacement2)
        
    target3 = """ProfileItem("Favorites", Icons.Default.FavoriteBorder, action = { showFavorites = true }),"""
    replacement3 = """ProfileItem("Favorites", Icons.Default.FavoriteBorder, action = { onNavigateToFavorites() }),"""
    if target3 in content:
        content = content.replace(target3, replacement3)

    with open(filename, 'w') as f:
        f.write(content)
        
patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')

def patch_main(filename):
    with open(filename, 'r') as f:
        content = f.read()
        
    target = """                onNavigateToChargingHistory = {
                    navController.navigate(ChargeMateRoute.ChargingHistory.route)
                },
                onLogout = {"""
    replacement = """                onNavigateToChargingHistory = {
                    navController.navigate(ChargeMateRoute.ChargingHistory.route)
                },
                onNavigateToWallet = {
                    navController.navigate(ChargeMateRoute.Wallet.route)
                },
                onLogout = {"""
    
    if target in content:
        content = content.replace(target, replacement)
    
    with open(filename, 'w') as f:
        f.write(content)
        
patch_main('app/src/main/java/com/example/MainActivity.kt')
