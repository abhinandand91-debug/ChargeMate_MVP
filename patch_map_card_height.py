import sys, re

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    new_content = content.replace(
        """                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(500.dp)
                            .padding(horizontal = 16.dp)
                            .testTag("selected_station_map_sheet"),""",
        """                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 500.dp)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp)
                            .testTag("selected_station_map_sheet"),"""
    )
    
    new_content = new_content.replace(
        """                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {""",
        """                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),
                            contentAlignment = Alignment.Center
                        ) {"""
    )

    with open(filename, 'w') as f:
        f.write(new_content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
