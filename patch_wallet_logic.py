import sys

def patch_vm(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # We can inject the transaction addition into topUpWallet
    target = """    fun topUpWallet(amount: Double) {
        viewModelScope.launch {
            _networkError.value = null"""
    replacement = """    fun topUpWallet(amount: Double) {
        viewModelScope.launch {
            _networkError.value = null
            
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
            val date = sdf.format(java.util.Date())
            val tx = "Added ₹$amount on $date"
            val newTxs = _walletTransactions.value.toMutableList()
            newTxs.add(0, tx)
            _walletTransactions.value = newTxs
            walletPrefs.edit().putStringSet("transactions", newTxs.toSet()).apply()
            """
    
    if target in content:
        content = content.replace(target, replacement)

    with open(filename, 'w') as f:
        f.write(content)

patch_vm('app/src/main/java/com/example/ui/viewmodel/ChargeMateViewModel.kt')

def patch_ui(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """    val balance by viewModel.walletBalance.collectAsState()"""
    replacement = """    val balance by viewModel.driverWalletBalance.collectAsState()"""
    if target in content:
        content = content.replace(target, replacement)
        
    target2 = """                        viewModel.addMoneyToWallet(amt)"""
    replacement2 = """                        viewModel.topUpWallet(amt.toDouble())"""
    if target2 in content:
        content = content.replace(target2, replacement2)
        
    with open(filename, 'w') as f:
        f.write(content)

patch_ui('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
