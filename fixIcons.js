const fs = require('fs');

function fixIconsInFile(file) {
    let content = fs.readFileSync(file, 'utf8');
    content = content.replace(/Icons\.Filled\.ArrowForward/g, 'Icons.AutoMirrored.Filled.ArrowForward');
    content = content.replace(/Icons\.Filled\.List/g, 'Icons.AutoMirrored.Filled.List');
    content = content.replace(/Icons\.Filled\.EventNote/g, 'Icons.AutoMirrored.Filled.EventNote');
    content = content.replace(/Icons\.Filled\.FormatListBulleted/g, 'Icons.AutoMirrored.Filled.List');
    fs.writeFileSync(file, content);
}

fixIconsInFile('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt');
fixIconsInFile('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt');
console.log("Fixed Icons");
