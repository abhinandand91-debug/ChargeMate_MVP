filepath = 'app/src/main/java/com/example/ui/screens/chargemate/StationMapScreen.kt'
with open(filepath, 'r', encoding='utf-8') as f:
    lines = f.readlines()

open_list = []
for idx, line in enumerate(lines[:1115]):
    cleaned = line.split('//')[0]
    for char_idx, char in enumerate(cleaned):
        if char == '{':
            open_list.append((idx+1, line.strip()))
        elif char == '}':
            if open_list:
                open_list.pop()
            else:
                print(f"Extra closing brace at line {idx+1}: {line.strip()}")

print(f"Remaining open blocks at line 1115 (total remaining: {len(open_list)}):")
for line_num, content in open_list:
    print(f"Line {line_num}: {content[:60]}")
