import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    # Add state variable
    target_state = """                        var showThumbsUp by remember { mutableStateOf(false) }"""
    replacement_state = """                        var showThumbsUp by remember { mutableStateOf(false) }
                        var showSmartQueueInfoDialog by remember { mutableStateOf(false) }"""
    content = content.replace(target_state, replacement_state)

    # Add dialog code
    target_dialog = """                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),"""
    replacement_dialog = """                        if (showSmartQueueInfoDialog) {
                            AlertDialog(
                                onDismissRequest = { showSmartQueueInfoDialog = false },
                                title = { Text("Smart Queue", fontWeight = FontWeight.Bold) },
                                text = { Text("The Smart Queue allows you to reserve your spot in line before arriving at the station. This feature is currently in preview, but will soon allow you to lock in your ETA and guarantee your charging spot!") },
                                confirmButton = {
                                    TextButton(onClick = { showSmartQueueInfoDialog = false }) {
                                        Text("Got it")
                                    }
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),"""
    content = content.replace(target_dialog, replacement_dialog)

    # Change button click
    target_click = """                                        onClick = {
                                            viewModel.joinQueue(station.id, System.currentTimeMillis() + 15 * 60000) // 15 min mock ETA
                                        },"""
    replacement_click = """                                        onClick = {
                                            showSmartQueueInfoDialog = true
                                        },"""
    content = content.replace(target_click, replacement_click)

    with open(filename, 'w') as f:
        f.write(content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt')
