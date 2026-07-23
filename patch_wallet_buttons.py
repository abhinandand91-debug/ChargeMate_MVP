import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target_wallet_buttons = """            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(100, 200, 500, 1000).forEach { amt ->
                    OutlinedButton(
                        onClick = { 
                            val currentAmt = amountText.toIntOrNull() ?: 0
                            amountText = (currentAmt + amt).toString() 
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, Color(0xFF1955A5))
                    ) {
                        Text("+ ₹$amt", color = Color(0xFF1955A5), fontSize = 12.sp)
                    }
                }
            }"""
            
    replacement_wallet_buttons = """            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(100, 200, 500, 1000).forEach { amt ->
                    OutlinedButton(
                        onClick = { 
                            val currentAmt = amountText.toIntOrNull() ?: 0
                            amountText = (currentAmt + amt).toString() 
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, Color(0xFF1955A5))
                    ) {
                        Text("+ ₹$amt", color = Color(0xFF1955A5), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }"""

    if target_wallet_buttons in content:
        content = content.replace(target_wallet_buttons, replacement_wallet_buttons)
        print("Patched Add Money Buttons in DriverDashboardScreen.kt")
        
    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
