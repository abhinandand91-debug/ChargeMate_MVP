import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'r') as f:
    content = f.read()

replacement = """                            viewModel.saveEVProfile(
                                brand = selectedManufacturer,
                                model = "EV",
                                variant = "Standard",
                                connectors = listOf("Type 2"),
                                maxAC = 7.0,
                                maxDC = 50.0,
                                onResult = {}
                            )"""

content = re.sub(r'                            viewModel\.addEVProfile\(\n.*?EVProfile\(\n.*?\)\n                            \)', replacement, content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDrawerScreens.kt', 'w') as f:
    f.write(content)
