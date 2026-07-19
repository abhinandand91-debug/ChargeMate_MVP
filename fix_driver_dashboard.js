const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

// fix currentDriverId
code = code.replace(/val currentDriverId = viewModel\.currentDriverId/, 'val currentDriverId by viewModel.driverId.collectAsState()');

// add imports
if (!code.includes('import androidx.compose.ui.platform.testTag')) {
    code = code.replace('import androidx.compose.ui.Modifier', 'import androidx.compose.ui.Modifier\nimport androidx.compose.ui.platform.testTag');
}
if (!code.includes('import androidx.compose.ui.text.style.TextOverflow')) {
    code = code.replace('import androidx.compose.ui.Modifier', 'import androidx.compose.ui.Modifier\nimport androidx.compose.ui.text.style.TextOverflow');
}

fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', code);
