const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

// Fix expandedStationId definition
code = code.replace(/    var isMapView by remember \{ mutableStateOf\(false\) \}/, '    var isMapView by remember { mutableStateOf(false) }\n    var expandedStationId by remember { mutableStateOf<String?>(null) }');

// Add the missing closing brace for LazyColumn and remove the stray `)` if any
code = code.replace(/                    \)\n                \}\n            \)\n        \}/, '                    )\n                }\n            }\n        }');

fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', code);
