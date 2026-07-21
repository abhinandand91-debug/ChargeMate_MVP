import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_end = """        }
    }
}
// ==========================================
// 8. ADD CHARGING STATION SCREEN"""

new_end = """        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onBackToRoleSelection()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
// ==========================================
// 8. ADD CHARGING STATION SCREEN"""

if old_end in content:
    content = content.replace(old_end, new_end)
    with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
        f.write(content)
    print("Patched logout dialog")
else:
    print("Could not find old_end")
