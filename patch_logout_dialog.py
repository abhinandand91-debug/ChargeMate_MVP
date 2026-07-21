import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'r') as f:
    content = f.read()

# Replace Log Out action
old_action = 'ProfileItem("Log Out", Icons.AutoMirrored.Filled.Logout, Color(0xFF0F2650), onLogout)'
new_action = 'ProfileItem("Log Out", Icons.AutoMirrored.Filled.Logout, Color(0xFF0F2650), action = { showLogoutDialog = true })'
content = content.replace(old_action, new_action)

# Add showLogoutDialog var
old_var = 'var showHistory by remember { mutableStateOf(false) }'
new_var = 'var showHistory by remember { mutableStateOf(false) }\n    var showLogoutDialog by remember { mutableStateOf(false) }'
content = content.replace(old_var, new_var)

# Add dialog
old_dialog_insertion = '        Spacer(modifier = Modifier.height(24.dp))\n    }\n}\n\ndata class ProfileItem'
new_dialog_insertion = """        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out of your account?") },
            containerColor = Color.White,
            confirmButton = {
                TextButton(onClick = { 
                    showLogoutDialog = false
                    onLogout() 
                }) {
                    Text("Yes", fontWeight = FontWeight.Bold, color = Color(0xFF1955A5))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("No", fontWeight = FontWeight.Bold, color = Color(0xFF1955A5))
                }
            }
        )
    }
}

data class ProfileItem"""
content = content.replace(old_dialog_insertion, new_dialog_insertion)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'w') as f:
    f.write(content)
print("Added logout dialog")
