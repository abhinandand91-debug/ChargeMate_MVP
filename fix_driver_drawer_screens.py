import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

content = content.replace('import com.example.data.model.chargemate.EvProfile', 'import com.example.data.model.chargemate.EVProfile')
content = content.replace('EvProfile', 'EVProfile')
content = content.replace('profile.make', 'profile.brand')

save_replacement = """                            viewModel.saveEVProfile(
                                brand = selectedManufacturer,
                                model = "EV",
                                variant = "Standard",
                                connectors = listOf("Type 2"),
                                maxAC = 7.0,
                                maxDC = 50.0,
                                onResult = {}
                            )"""

content = re.sub(r'                            viewModel\.addEvProfile\(\n.*?EvProfile\(\n.*?\)\n                            \)', save_replacement, content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
