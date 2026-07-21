import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'r') as f:
    content = f.read()

start_index = content.find('fun DriverDashboardScreen(')
end_index = content.find('fun DriverMapListTab(')

if start_index != -1 and end_index != -1:
    end_index = content.rfind('}', start_index, end_index) + 1
    
    replacement = """fun DriverDashboardScreen(
    viewModel: ChargeMateViewModel,
    onNavigateToScanner: () -> Unit,
    onNavigateToStationDetails: (String) -> Unit,
    onLogout: () -> Unit
) {
    var currentTab by remember { mutableStateOf(DriverTab.Map) }
    var showProfilesManagerGlobal by remember { mutableStateOf(false) }
    
    if (showProfilesManagerGlobal) {
        EVProfilesManagerDialog(
            viewModel = viewModel,
            onDismiss = { showProfilesManagerGlobal = false }
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = Color.White
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Drawer Header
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
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Drawer Items
                    val items = listOf(
                        "Favorites" to Icons.Default.FavoriteBorder,
                        "My Vehicles" to Icons.Default.DirectionsCar,
                        "Charging History" to Icons.Default.History,
                        "Support" to Icons.Default.ChatBubbleOutline,
                        "Call Us" to Icons.Default.Phone
                    )
                    
                    items.forEach { (title, icon) ->
                        NavigationDrawerItem(
                            icon = { Icon(icon, contentDescription = null, tint = Color.White) },
                            label = { Text(title, color = Color.White) },
                            selected = false,
                            onClick = { coroutineScope.launch { drawerState.close() } },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).height(48.dp),
                            colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color(0xFF1955A5))
                        )
                    }
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    // Logo
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("SYNERGY\\nE MOBILITY SOLUTIONS", color = Color(0xFF1955A5), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    DriverTab.values().forEach { tab ->
                        NavigationBarItem(
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(tab.title, fontWeight = FontWeight.Medium, fontSize = 10.sp) },
                            selected = currentTab == tab,
                            onClick = {
                                if (tab == DriverTab.Scan) {
                                    onNavigateToScanner()
                                } else {
                                    currentTab = tab
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1955A5),
                                selectedTextColor = Color(0xFF1955A5),
                                unselectedIconColor = Color(0xFF6C727F),
                                unselectedTextColor = Color(0xFF6C727F),
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize().background(Color.White)) {
                when (currentTab) {
                    DriverTab.Map -> DriverMapListTab(
                        viewModel, 
                        onNavigateToStationDetails,
                        onOpenDrawer = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )
                    DriverTab.Sessions -> DriverActiveSessionsTab(viewModel)
                    DriverTab.Wallet -> DriverWalletTab(viewModel)
                    DriverTab.Profile -> DriverProfileTab(viewModel, onLogout, onManageVehicles = { showProfilesManagerGlobal = true })
                    else -> {}
                }
            }
        }
    }
}
"""
    new_content = content[:start_index] + replacement + content[end_index:]
    with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'w') as f:
        f.write(new_content)
else:
    print("Could not find bounds")
