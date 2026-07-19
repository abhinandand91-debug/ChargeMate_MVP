const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');
let braceCount = 0;
let lines = code.split('\n');
for (let i = 0; i < lines.length; i++) {
    for (let j = 0; j < lines[i].length; j++) {
        if (lines[i][j] === '{') braceCount++;
        if (lines[i][j] === '}') braceCount--;
    }
    if (braceCount < 0) {
        console.log("Unbalanced brace at line:", i + 1, "Count:", braceCount);
    }
}
console.log("Final brace count:", braceCount);
