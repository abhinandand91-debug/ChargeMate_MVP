const fs = require('fs');
let content = fs.readFileSync('app/src/main/java/com/example/ui/components/PlugsPointLogo.kt', 'utf8');

// Change the left prong color to #5AB946
content = content.replace(/\/\/ left prong \(dark\)\s+drawRoundRect\(\s+color = Color\(0xFF1E2124\),/g, '// left prong (green)\n                drawRoundRect(\n                    color = Color(0xFF5AB946),');

// Change the right prong color to #5AB946
content = content.replace(/\/\/ right prong \(dark\)\s+drawRoundRect\(\s+color = Color\(0xFF1E2124\),/g, '// right prong (green)\n                drawRoundRect(\n                    color = Color(0xFF5AB946),');

fs.writeFileSync('app/src/main/java/com/example/ui/components/PlugsPointLogo.kt', content);
console.log("Updated PlugsPointLogo prongs.");
