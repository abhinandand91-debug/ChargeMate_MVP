import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_host_home_start = """fun HostHomeScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToAddStation: () -> Unit,
    onNavigateToStationList: () -> Unit,
    onNavigateToLiveSession: () -> Unit,
    onNavigateToEarnings: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()"""

new_host_home_start = """fun HostHomeScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToAddStation: () -> Unit,
    onNavigateToStationList: () -> Unit,
    onNavigateToLiveSession: () -> Unit,
    onNavigateToEarnings: () -> Unit,
    onBackToRoleSelection: () -> Unit
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()"""
content = content.replace(old_host_home_start, new_host_home_start)

old_logout_btn = """                    androidx.compose.material3.IconButton(
                        onClick = onBackToRoleSelection,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("host_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }"""
new_logout_btn = """                    androidx.compose.material3.IconButton(
                        onClick = { showLogoutDialog = true },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("host_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }"""
if old_logout_btn not in content:
    # Maybe it uses Icons.Default.ExitToApp because my grep earlier saw that
    old_logout_btn_2 = """                    androidx.compose.material3.IconButton(
                        onClick = onBackToRoleSelection,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("host_logout_button")
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }"""
    new_logout_btn_2 = """                    androidx.compose.material3.IconButton(
                        onClick = { showLogoutDialog = true },
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .testTag("host_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }"""
    content = content.replace(old_logout_btn_2, new_logout_btn_2)
else:
    content = content.replace(old_logout_btn, new_logout_btn)

# Add dialog to bottom of Scaffold
old_scaffold_end = """        }
    }
}

@Composable
fun AddChargingStationScreen("""

new_scaffold_end = """        }
    }
    
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out of your host account?") },
            containerColor = Color.White,
            confirmButton = {
                TextButton(onClick = { 
                    showLogoutDialog = false
                    onBackToRoleSelection() 
                }) {
                    Text("Yes", fontWeight = FontWeight.Bold, color = Color(0xFF1955A5))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("No", fontWeight = FontWeight.Bold, color = Color(0xFF1955A5))
                }
            }
        )
    }
}

@Composable
fun AddChargingStationScreen("""
content = content.replace(old_scaffold_end, new_scaffold_end)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
print("Patched Host Logout Dialog")
