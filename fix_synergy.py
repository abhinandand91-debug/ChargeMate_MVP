import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'r') as f:
    content = f.read()

content = re.sub(r'                                        // Logo\n                    Box\(modifier = Modifier\.fillMaxWidth\(\)\.padding\(32\.dp\), contentAlignment = Alignment\.Center\) \{\n                        Text\("SYNERGY\\nE MOBILITY SOLUTIONS", color = Color\(0xFF1955A5\), fontWeight = FontWeight\.Bold, textAlign = androidx\.compose\.ui\.text\.style\.TextAlign\.Center\)\n                    \}', '', content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'w') as f:
    f.write(content)
