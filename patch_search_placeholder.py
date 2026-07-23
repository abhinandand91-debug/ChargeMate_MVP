import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    new_content = content.replace(
        """                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search EV Chargers nearby...",
                                    color = Color.Gray,
                                    fontSize = 16.sp
                                )
                            }""",
        """                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search EV Chargers nearby...",
                                    color = Color.Gray,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }"""
    )

    with open(filename, 'w') as f:
        f.write(new_content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt')
