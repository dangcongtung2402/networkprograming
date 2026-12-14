import glob

for p in sorted(glob.glob('bao-cao/so-do/*.puml')):
    with open(p, 'r', encoding='utf-8', errors='replace') as f:
        txt = f.read()
    if '' in txt or '?' in txt:
        print(f"Corrupted chars in {p}:")
        for line in txt.splitlines():
            if '' in line or '?' in line:
                print(f"  {line}")
