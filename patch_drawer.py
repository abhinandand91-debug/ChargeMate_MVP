import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """                    Spacer(modifier = Modifier.weight(1f))
                    
                    // Logo Removed
                }"""
                
    replacement = """                    Spacer(modifier = Modifier.weight(1f))
                    
                    com.example.ui.components.PlugsPointLogo(modifier = Modifier.padding(bottom = 24.dp).height(80.dp))
                }"""
                
    content = content.replace(target, replacement)

    with open(filename, 'w') as f:
        f.write(content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
