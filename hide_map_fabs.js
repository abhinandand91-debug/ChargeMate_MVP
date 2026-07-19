const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', 'utf8');

// The FAB section starts around:
//         // Overlay: Floating Action Buttons (Right side)
let searchStr = `        // Overlay: Floating Action Buttons (Right side)`;
let replacement = `        // Overlay: Floating Action Buttons (Right side)\n        if (false) `;

code = code.replace(searchStr, replacement);
fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', code);
