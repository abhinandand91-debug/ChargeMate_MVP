import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # Find the initialization of _driverWalletBalance
    target = """private val _driverWalletBalance = MutableStateFlow(85.50)"""
    replacement = """private val _driverWalletBalance = MutableStateFlow(0.00)"""

    if target in content:
        content = content.replace(target, replacement)
    
    target2 = """_driverWalletBalance.value = 85.50"""
    replacement2 = """_driverWalletBalance.value = 0.00"""
    
    if target2 in content:
        content = content.replace(target2, replacement2)

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/viewmodel/ChargeMateViewModel.kt')
