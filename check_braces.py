import sys
depth = 0
for i, line in enumerate(open(sys.argv[1])):
    for char in line:
        if char == '{':
            depth += 1
        elif char == '}':
            depth -= 1
    if depth < 0:
        print(f"Error at line {i+1}: Negative depth")
        sys.exit(1)
print(f"Final depth: {depth}")
