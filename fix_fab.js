const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', 'utf8');

code = code.replace(/targetValue = if \(selectedStation != null\) 530\.dp else 160\.dp,/, 'targetValue = if (selectedStation != null) 530.dp else 220.dp,');

fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', code);
