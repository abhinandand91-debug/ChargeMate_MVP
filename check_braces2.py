import sys
depth = 0
for i, line in enumerate(open(sys.argv[1])):
    for char in line:
        if char == '{':
            depth += 1
        elif char == '}':
            depth -= 1
    if line.strip().startswith('override') or line.strip().startswith('fun '):
        print(f"Line {i+1} starts function at depth {depth}: {line.strip()[:40]}")
print(f"Final depth: {depth}")
