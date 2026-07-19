const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');

let braceCount = 0;
for (let i = 0; i < code.length; i++) {
    if (code[i] === '{') braceCount++;
    if (code[i] === '}') braceCount--;
}
console.log("Brace count:", braceCount);
