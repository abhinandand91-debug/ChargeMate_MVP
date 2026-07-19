const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

const dialogsCode = `
    var showFavorites by remember { mutableStateOf(false) }
    var showAboutUs by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showRefund by remember { mutableStateOf(false) }
    var showCancellation by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = Color.White,
            title = { Text("Charging History", fontWeight = FontWeight.Bold) },
            text = { Text("Your charging history will appear here.") },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Close") } }
        )
    }

    if (showFavorites) {
        val favoriteIds by viewModel.favoriteStationIds.collectAsState()
        val allStations by viewModel.stations.collectAsState()
        val favStations = allStations.filter { favoriteIds.contains(it.id) }
        
        AlertDialog(
            onDismissRequest = { showFavorites = false },
            containerColor = Color.White,
            title = { Text("Favorite Stations", fontWeight = FontWeight.Bold) },
            text = {
                if (favStations.isEmpty()) {
                    Text("No favorite stations yet.")
                } else {
                    androidx.compose.foundation.lazy.LazyColumn {
                        items(favStations) { station ->
                            Text(station.stationName, modifier = Modifier.padding(vertical = 8.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFavorites = false }) { Text("Close") } }
        )
    }
    
    if (showAboutUs) {
        AlertDialog(onDismissRequest = { showAboutUs = false }, containerColor = Color.White, title = { Text("About Us", fontWeight = FontWeight.Bold) }, text = { Text("ChargeMate is your reliable companion for EV charging. We connect EV owners with a vast network of charging stations.") }, confirmButton = { TextButton(onClick = { showAboutUs = false }) { Text("Close") } })
    }
    if (showPrivacy) {
        AlertDialog(onDismissRequest = { showPrivacy = false }, containerColor = Color.White, title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) }, text = { Text("We value your privacy. Your data is encrypted and never shared without your explicit consent.") }, confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("Close") } })
    }
    if (showTerms) {
        AlertDialog(onDismissRequest = { showTerms = false }, containerColor = Color.White, title = { Text("Terms of Use", fontWeight = FontWeight.Bold) }, text = { Text("By using ChargeMate, you agree to our terms of service, promoting safe and responsible charging.") }, confirmButton = { TextButton(onClick = { showTerms = false }) { Text("Close") } })
    }
    if (showRefund) {
        AlertDialog(onDismissRequest = { showRefund = false }, containerColor = Color.White, title = { Text("Refund Policy", fontWeight = FontWeight.Bold) }, text = { Text("Refunds for failed charging sessions are processed automatically within 24-48 hours.") }, confirmButton = { TextButton(onClick = { showRefund = false }) { Text("Close") } })
    }
    if (showCancellation) {
        AlertDialog(onDismissRequest = { showCancellation = false }, containerColor = Color.White, title = { Text("Cancellation Policy", fontWeight = FontWeight.Bold) }, text = { Text("You can cancel a booked session up to 15 minutes before the scheduled time without any penalty.") }, confirmButton = { TextButton(onClick = { showCancellation = false }) { Text("Close") } })
    }

    Column(
`;

code = code.replace(/fun DriverProfileTab\(viewModel: ChargeMateViewModel, onLogout: \(\) -> Unit, onManageVehicles: \(\) -> Unit\) \{\n\s*val context = LocalContext.current\n\s*Column\(/, 
`fun DriverProfileTab(viewModel: ChargeMateViewModel, onLogout: () -> Unit, onManageVehicles: () -> Unit) {
    val context = LocalContext.current
${dialogsCode}`);

// Now replace the actions
code = code.replace(/ProfileItem\("My Charging History", [^)]+\)(?!,)/, `ProfileItem("My Charging History", Icons.Default.History, action = { showHistory = true })`);
code = code.replace(/ProfileItem\("Favorites", [^)]+\)(?!,)/, `ProfileItem("Favorites", Icons.Default.FavoriteBorder, action = { showFavorites = true })`);
code = code.replace(/ProfileItem\("About Us", [^)]+\)(?!,)/, `ProfileItem("About Us", Icons.Default.Info, action = { showAboutUs = true })`);
code = code.replace(/ProfileItem\("Privacy Policy", [^)]+\)(?!,)/, `ProfileItem("Privacy Policy", Icons.Default.Security, action = { showPrivacy = true })`);
code = code.replace(/ProfileItem\("Terms of use", [^)]+\)(?!,)/, `ProfileItem("Terms of use", Icons.Default.Description, action = { showTerms = true })`);
code = code.replace(/ProfileItem\("Refund Policy", [^)]+\)(?!,)/, `ProfileItem("Refund Policy", Icons.Default.Receipt, action = { showRefund = true })`);
code = code.replace(/ProfileItem\("Cancellation Policy", [^)]+\)(?!,)/, `ProfileItem("Cancellation Policy", Icons.Default.Cancel, action = { showCancellation = true })`);


fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', code);
