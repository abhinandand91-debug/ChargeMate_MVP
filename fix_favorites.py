import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

content = content.replace('com.example.ui.screens.chargemate.FavoritesScreen(\n                onNavigateBack', 'com.example.ui.screens.chargemate.FavoritesScreen(\n                viewModel = chargeMateViewModel,\n                onNavigateBack')

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

favorites_replacement = """@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: ChargeMateViewModel,
    onNavigateBack: () -> Unit,
    onFindNearest: () -> Unit
) {
    val favoriteStationIds by viewModel.favoriteStationIds.collectAsState()
    val stations by viewModel.stations.collectAsState()
    val favoriteStations = stations.filter { it.id in favoriteStationIds }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favorites", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650)) },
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
        if (favoriteStations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Heart icon with sparkles placeholder
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Color(0xFFF1F5F9), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(64.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "No Favorites!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F2650)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "You can add charging stations to your favorites by clicking \\"Heart Icon\\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = onFindNearest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1955A5))
                ) {
                    Text("Find Nearest Chargers", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(favoriteStations) { station ->
                    // Reuse EVStationCard from DriverDashboardScreen, 
                    // or just a simple row for now
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(station.name, fontWeight = FontWeight.Bold, color = Color(0xFF0F2650))
                                Text(station.address, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                            IconButton(onClick = { viewModel.toggleFavorite(station.id) }) {
                                Icon(Icons.Default.Favorite, contentDescription = "Unfavorite", tint = Color.Red)
                            }
                        }
                    }
                }
            }
        }
    }
}"""

content = re.sub(r'@OptIn\(ExperimentalMaterial3Api::class\)\n@Composable\nfun FavoritesScreen\(\n    onNavigateBack: \(\) -> Unit,\n    onFindNearest: \(\) -> Unit\n\) \{.*?(?=@OptIn\(ExperimentalMaterial3Api::class\)\n@Composable\nfun ChargingHistoryScreen)', favorites_replacement + '\n\n', content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
