const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

code = code.replace(/    val stations by viewModel\.stations\.collectAsState\(\)/, `    val stations by viewModel.stations.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val stationIntents by viewModel.stationIntents.collectAsState()
    val currentDriverId = viewModel.currentDriverId`);

fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', code);
