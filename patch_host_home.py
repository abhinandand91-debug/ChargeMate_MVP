import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    target = """    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        color = Color(0xFF0F2650),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
            ) {
                // Background curve for top section
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = (-60).dp)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {"""
            
    replacement = """    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        color = Color(0xFF0F2650),
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
                    )
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, top = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {"""

    if target in content:
        content = content.replace(target, replacement)
        print("Patched HostHomeScreen offset issue")
    else:
        print("Target not found in HostHomeScreen")

    # The end of the Column that we replaced was closed. Wait, we replaced `Column` with `Box` at the root, 
    # but the inner `Column` still closes at the same place, and the root `Box` will close where the root `Column` closed. 
    # Let's verify closing braces. Yes, it's a 1:1 replacement in structure.

    with open(filename, 'w') as f:
        f.write(content)

patch_file('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt')
