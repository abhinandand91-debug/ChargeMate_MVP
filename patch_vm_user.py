import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """    fun logout() {
        _isAuthenticating.value = false"""
    
    replacement = """    fun updateCurrentUser(name: String, email: String) {
        val current = _currentUser.value ?: return
        _currentUser.value = current.copy(name = name, email = email)
    }

    fun logout() {
        _isAuthenticating.value = false"""

    if target in content:
        content = content.replace(target, replacement)
        with open(filename, 'w') as f:
            f.write(content)
        print("Patched ChargeMateViewModel.kt")
    else:
        print("Target not found in ChargeMateViewModel.kt")

patch_file('app/src/main/java/com/example/ui/viewmodel/ChargeMateViewModel.kt')
