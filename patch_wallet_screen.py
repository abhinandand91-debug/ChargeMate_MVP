import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """fun WalletScreen(onNavigateBack: () -> Unit) {"""
    replacement = """fun WalletScreen(viewModel: com.example.ui.viewmodel.ChargeMateViewModel, onNavigateBack: () -> Unit) {
    val driverWalletBalance by viewModel.driverWalletBalance.collectAsState()"""

    if target in content:
        content = content.replace(target, replacement)
        
    target2 = """"Current Balance: ₹ 0.00","""
    replacement2 = """String.format("Current Balance: ₹ %.2f", driverWalletBalance ?: 0.0),"""
    
    if target2 in content:
        content = content.replace(target2, replacement2)

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt')

def patch_main(filename):
    with open(filename, 'r') as f:
        content = f.read()
        
    target = """            com.example.ui.screens.chargemate.WalletScreen(
                onNavigateBack = { navController.popBackStack() }
            )"""
    replacement = """            com.example.ui.screens.chargemate.WalletScreen(
                viewModel = chargeMateViewModel,
                onNavigateBack = { navController.popBackStack() }
            )"""
            
    if target in content:
        content = content.replace(target, replacement)
        
    with open(filename, 'w') as f:
        f.write(content)
        
patch_main('app/src/main/java/com/example/MainActivity.kt')
