const fs = require('fs');

function fixDividerInFile(file) {
    let content = fs.readFileSync(file, 'utf8');
    content = content.replace(/\bDivider\(/g, 'HorizontalDivider(');
    content = content.replace(/import androidx.compose.material3.Divider/g, 'import androidx.compose.material3.HorizontalDivider');
    fs.writeFileSync(file, content);
}

fixDividerInFile('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt');
fixDividerInFile('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt');
console.log("Fixed Dividers");
