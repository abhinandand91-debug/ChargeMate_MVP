const fs = require('fs');
let content = fs.readFileSync('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'utf8');
content = content.replace(/@Composable\s*@Composable\s*fun LoginScreen/g, "@Composable\nfun LoginScreen");
fs.writeFileSync('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', content);
