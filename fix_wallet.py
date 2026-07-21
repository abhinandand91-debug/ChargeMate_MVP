import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

wallet_route_addition = """    object Wallet : ChargeMateRoute("wallet")"""
if 'object Wallet :' not in content:
    content = content.replace('object ChargingHistory : ChargeMateRoute("charging_history")', 'object ChargingHistory : ChargeMateRoute("charging_history")\n    object Wallet : ChargeMateRoute("wallet")')

wallet_composable = """        composable(ChargeMateRoute.Wallet.route) {
            com.example.ui.screens.chargemate.WalletScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }"""
if 'composable(ChargeMateRoute.Wallet.route)' not in content:
    content = content.replace('composable(ChargeMateRoute.ChargingHistory.route) {', wallet_composable + '\n\n        composable(ChargeMateRoute.ChargingHistory.route) {')

content = content.replace('com.example.ui.screens.chargemate.ChargingHistoryScreen(\n                onNavigateBack = { navController.popBackStack() }\n            )', 'com.example.ui.screens.chargemate.ChargingHistoryScreen(\n                onNavigateBack = { navController.popBackStack() },\n                onNavigateToWallet = { navController.navigate(ChargeMateRoute.Wallet.route) }\n            )')

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

charging_history_replacement = """@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargingHistoryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToWallet: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Charging History", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650)) 
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F2650))
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToWallet, modifier = Modifier.padding(end = 8.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Wallet", tint = Color(0xFF0F2650))
                            Text("Wallet", fontSize = 10.sp, color = Color(0xFF0F2650))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },"""

content = re.sub(r'@OptIn\(ExperimentalMaterial3Api::class\)\n@Composable\nfun ChargingHistoryScreen\(\n    onNavigateBack: \(\) -> Unit\n\) \{\n    Scaffold\(\n        topBar = \{\n            TopAppBar\(\n                title = \{ \n                    Box\(modifier = Modifier\.fillMaxWidth\(\), contentAlignment = Alignment\.Center\) \{\n                        Text\("Charging History", fontWeight = FontWeight\.Bold, color = Color\(0xFF0F2650\)\) \n                    \}\n                \},\n                navigationIcon = \{\n                    IconButton\(onClick = onNavigateBack\) \{\n                        Icon\(Icons\.Default\.ArrowBack, contentDescription = "Back", tint = Color\(0xFF0F2650\)\)\n                    \}\n                \},\n                actions = \{\n                    Column\(\n                        horizontalAlignment = Alignment\.CenterHorizontally,\n                        modifier = Modifier\.padding\(end = 8\.dp\)\n                    \) \{\n                        Icon\(Icons\.Default\.AccountBalanceWallet, contentDescription = "Wallet", tint = Color\(0xFF0F2650\)\)\n                        Text\("Wallet", fontSize = 10\.sp, color = Color\(0xFF0F2650\)\)\n                    \}\n                \},\n                colors = TopAppBarDefaults\.topAppBarColors\(containerColor = Color\.White\)\n            \)\n        \},', charging_history_replacement, content, flags=re.DOTALL)

wallet_screen = """
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(onNavigateBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wallet", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F2650))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = Color(0xFF1955A5),
                modifier = Modifier.size(100.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "Current Balance: ₹ 0.00",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F2650)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { /* Add money */ },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1955A5))
            ) {
                Text("Add Money", fontWeight = FontWeight.Bold)
            }
        }
    }
}
"""

content = content + wallet_screen

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
