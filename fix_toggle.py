import re

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'r') as f:
    content = f.read()

old_toggle = """                        onToggleStatus = { isActive -> 
                            viewModel.activeRepository.setStationAvailability(item.id, isActive)
                        },"""

new_toggle = """                        onToggleStatus = { isActive -> 
                            androidx.compose.runtime.rememberCoroutineScope().launch {
                                viewModel.activeRepository.setStationAvailability(item.id, isActive)
                            }
                        },"""
# wait, rememberCoroutineScope must be called directly inside Composable, not inside lambda
# Let's fix this properly.

old_host_list_vars = """    val myStations = remember(stations) {
        stations.filter { 
            it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") 
        }
    }
    
    val context = LocalContext.current"""

new_host_list_vars = """    val myStations = remember(stations) {
        stations.filter { 
            it.hostId.removePrefix("usr_") == viewModel.hostId.value.removePrefix("usr_") 
        }
    }
    
    val context = LocalContext.current
    val coroutineScopeList = androidx.compose.runtime.rememberCoroutineScope()"""

content = content.replace(old_host_list_vars, new_host_list_vars)

old_toggle = """                        onToggleStatus = { isActive -> 
                            viewModel.activeRepository.setStationAvailability(item.id, isActive)
                        },"""

new_toggle = """                        onToggleStatus = { isActive -> 
                            coroutineScopeList.launch {
                                viewModel.activeRepository.setStationAvailability(item.id, isActive)
                            }
                        },"""
content = content.replace(old_toggle, new_toggle)

with open('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt', 'w') as f:
    f.write(content)
print("Fixed toggle coroutine")
