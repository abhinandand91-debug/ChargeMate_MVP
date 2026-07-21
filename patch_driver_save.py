import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """                            // Save action here
                            android.widget.Toast.makeText(context, "Details Saved", android.widget.Toast.LENGTH_SHORT).show()
                        },"""
    
    replacement = """                            // Save action here
                            viewModel.updateCurrentUser(name, email)
                            android.widget.Toast.makeText(context, "Details Saved", android.widget.Toast.LENGTH_SHORT).show()
                        },"""

    if target in content:
        content = content.replace(target, replacement)
        with open(filename, 'w') as f:
            f.write(content)
        print("Patched DriverDashboardScreen.kt")
    else:
        print("Target not found in DriverDashboardScreen.kt")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
