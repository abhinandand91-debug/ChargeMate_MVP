import re

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'r') as f:
    content = f.read()

old_list_view = """        } else {
            // LIST VIEW
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 175.dp, start = 16.dp, end = 16.dp), // offset for top bar
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {"""
new_list_view = """        } else {
            // LIST VIEW
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 220.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {"""
content = content.replace(old_list_view, new_list_view)

with open('app/src/main/java/com/example/ui/screens/chargemate/DriverDashboardScreen.kt', 'w') as f:
    f.write(content)
print("Patched List View")
