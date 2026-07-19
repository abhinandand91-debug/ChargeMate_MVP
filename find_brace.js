const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'utf8');
let braceCount = 0;
let lines = code.split('\n');
for (let i = 0; i < lines.length; i++) {
    let line = lines[i];
    for (let j = 0; j < line.length; j++) {
        if (line[j] === '{') braceCount++;
        if (line[j] === '}') braceCount--;
    }
    if (braceCount === 0 && line.startsWith('@Composable')) {
        console.log("Top-level function found at line", i + 1, "with brace count 0");
    } else if (line.startsWith('@Composable')) {
        console.log("Top-level function found at line", i + 1, "but brace count is", braceCount);
    }
}
