import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # We need to ensure driverWalletBalance is accessed correctly. Wait, does it exist?
    # Let's just use currentUser?.name
    
    target_header = """                    // Drawer Header
                    Column(modifier = Modifier.padding(24.dp).padding(top = 24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(56.dp).background(Color(0xFF0F2650), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("AD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("Abhinandan D", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text("₹ 0.00", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        Text("Current Balance", style = MaterialTheme.typography.labelMedium, color = Color.Black)
                    }"""

    replacement_header = """                    val currentUser by viewModel.currentUser.collectAsState()
                    val driverWalletBalance by viewModel.driverWalletBalance.collectAsState()
                    // Drawer Header
                    Column(modifier = Modifier.padding(24.dp).padding(top = 24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(56.dp).background(Color(0xFF0F2650), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val initial = currentUser?.name?.firstOrNull()?.uppercase() ?: "U"
                                Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            val dispName = currentUser?.name ?: "User"
                            Text(dispName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(String.format("₹ %.2f", driverWalletBalance ?: 0.0), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        Text("Current Balance", style = MaterialTheme.typography.labelMedium, color = Color.Black)
                    }"""

    if target_header in content:
        content = content.replace(target_header, replacement_header)
        print("Patched header")
    else:
        print("Target header not found")

    target_synergy = """                    // Logo
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("SYNERGY\\nE MOBILITY SOLUTIONS", color = Color(0xFF1955A5), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }"""

    replacement_synergy = """                    // Logo Removed"""

    if target_synergy in content:
        content = content.replace(target_synergy, replacement_synergy)
        print("Patched synergy logo")
    else:
        print("Target synergy logo not found")

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
