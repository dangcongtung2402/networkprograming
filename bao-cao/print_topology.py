import sys
sys.stdout.reconfigure(encoding='utf-8')

with open('bao-cao/anp_topology.txt', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

# filter lines mentioning topology, star, ring, bus, mesh
lines = text.splitlines()
for i, line in enumerate(lines):
    if any(k in line.lower() for k in ["2.2", "star", "ring", "bus", "tree", "mesh", "topology"]):
        print("\n".join(lines[max(0, i-1):min(len(lines), i+4)]))
        print("---")
