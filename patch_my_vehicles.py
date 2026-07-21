import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

# Fix top bar icons
old_topbar = """                actions = {
                    IconButton(onClick = { showAddVehicle = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color(0xFF0F2650))
                    }
                },"""
new_topbar = """                actions = {
                    IconButton(onClick = { showAddVehicle = true }) {
                        Icon(Icons.Default.AddBox, contentDescription = "Add", tint = Color(0xFF0F2650))
                    }
                },"""
content = content.replace(old_topbar, new_topbar)

# Fix top bar title
old_title = """                title = { 
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("My Vehicles", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650)) 
                    }
                },"""
new_title = """                title = { 
                    Text("My Vehicles", fontWeight = FontWeight.Bold, color = Color(0xFF0F2650), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                },"""
content = content.replace(old_title, new_title)

# Update VehicleCard layout to better match image 2
old_card = """@Composable
fun VehicleCard(profile: EVProfile) {
    Card(
        modifier = Modifier.fillMaxWidth().height(120.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${profile.brand} ${profile.model}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF0F2650)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MH 10 3215", // Mock registration
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
            // Mock vehicle image placeholder
            Box(
                modifier = Modifier
                    .width(100.dp)
                    .fillMaxHeight()
                    .background(Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Color(0xFF1955A5), modifier = Modifier.size(64.dp))
            }
        }
    }
}"""

new_card = """@Composable
fun VehicleCard(profile: EVProfile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE5EBF2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, top = 24.dp, bottom = 24.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${profile.brand} ${profile.model}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color(0xFF001F4E)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MH 10 3215", // Mock registration
                    color = Color(0xFF334B6E),
                    fontSize = 14.sp
                )
            }
            // Mock vehicle image placeholder
            Box(
                modifier = Modifier
                    .size(width = 120.dp, height = 80.dp)
                    .background(Color.Transparent),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Color(0xFF1955A5), modifier = Modifier.size(80.dp))
            }
        }
    }
}"""
content = content.replace(old_card, new_card)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
print("Patched My Vehicles screen")

