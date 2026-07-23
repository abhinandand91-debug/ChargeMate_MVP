import sys

def patch_file(filename):
    with open(filename, 'r') as f:
        content = f.read()

    new_content = content.replace(
        """.padding(horizontal = 20.dp, top = 20.dp, bottom = 20.dp)""",
        """.padding(20.dp)"""
    )
    
    with open(filename, 'w') as f:
        f.write(new_content)
    print("Done")

patch_file('app/src/main/java/com/example/ui/screens/chargemate/ChargeMateScreens.kt')
