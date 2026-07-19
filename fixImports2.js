const fs = require('fs');

function addImport(file, importStmt) {
    let content = fs.readFileSync(file, 'utf8');
    if (!content.includes(importStmt)) {
        content = content.replace("import androidx.compose.ui.unit.sp", "import androidx.compose.ui.unit.sp\n" + importStmt);
        fs.writeFileSync(file, content);
        console.log("Added import to " + file);
    }
}

addImport('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', "import com.example.ui.components.PlugsPointLogo");

