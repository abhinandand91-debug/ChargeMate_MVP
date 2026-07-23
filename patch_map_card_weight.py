import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    new_content = content.replace(
        """                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),""",
        """                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .padding(16.dp),"""
    )
    
    # We must remove weight(1f) from the scrollable Column, and just use weight(1f, fill = false) or just remove it completely 
    # if it's inside wrapContentHeight.
    new_content = new_content.replace(
        """                                // 1. Scrollable Info Area
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),""",
        """                                // 1. Scrollable Info Area
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .verticalScroll(rememberScrollState()),"""
    )
    
    with open(filename, 'w') as f:
        f.write(new_content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
