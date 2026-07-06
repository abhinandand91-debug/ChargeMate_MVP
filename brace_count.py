filepath = 'app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt'
with open(filepath, 'r', encoding='utf-8') as f:
    lines = f.readlines()

depth = 0
for idx, line in enumerate(lines[:100]):
    cleaned = line.split('//')[0]
    open_c = cleaned.count('{')
    close_c = cleaned.count('}')
    depth += open_c - close_c
    print(f"Line {idx+1:4d}: Depth={depth:2d} | {line.rstrip()}")
