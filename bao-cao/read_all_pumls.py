import sys
import glob

sys.stdout.reconfigure(encoding='utf-8')

for p in sorted(glob.glob('bao-cao/so-do/*.puml')):
    print(f"\n==================== {p} ====================")
    with open(p, 'r', encoding='utf-8', errors='replace') as f:
        print(f.read())
