const fs = require('fs');
let code = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', 'utf8');

let searchStr = `            // Overlay: Header with back button and quick actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {`;
            
let replacement = `            // Overlay: Header with back button and quick actions
            if (false) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {`;

code = code.replace(searchStr, replacement);
fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt', code);
