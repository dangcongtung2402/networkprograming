import sys
import os
import re
import shutil
import docx

sys.stdout.reconfigure(encoding='utf-8')

DOCX_PATH = r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx'
doc = docx.Document(DOCX_PATH)
print(f"=== VERIFYING FINAL DOCUMENT: {DOCX_PATH} ===")
print(f"Total paragraphs: {len(doc.paragraphs)}, Total tables: {len(doc.tables)}")

# 1. Check for page citations
print("\n--- 1. Check Page Citations ---")
page_cites = []
for i, p in enumerate(doc.paragraphs):
    m = re.findall(r'\[[0-9,\s]+tr\.[^\]]*\]|\[[0-9,\s]+,\s*trang[^\]]*\]|tr\.\s*\d+|trang\s*\d+', p.text, re.IGNORECASE)
    # Ignore "trang" if it means "mạng trang" or "trang web" or "trang cá nhân" or "bảng tin"
    real_cites = [match for match in m if not any(x in match.lower() for x in ['trang web', 'trang cá nhân', 'trang mạng'])]
    if real_cites:
        page_cites.append((i, p.text[:80], real_cites))

if page_cites:
    print(f"WARNING: Found {len(page_cites)} page citations:")
    for idx, txt, c in page_cites:
        print(f"  P{idx}: {c} in: {txt}")
else:
    print("PASS: 0 page citations found in the document!")

# 2. Check front matter
print("\n--- 2. Check Front Matter ---")
print("P2:", repr(doc.paragraphs[2].text))
print("P10:", repr(doc.paragraphs[10].text))
p_camon_idx = -1
for i, p in enumerate(doc.paragraphs[:40]):
    if p.text.strip() == "LỜI CẢM ƠN":
        p_camon_idx = i
        break
print(f"LỜI CẢM ƠN found at P{p_camon_idx}:")
for i in range(p_camon_idx + 1, p_camon_idx + 5):
    print(f"  P{i}: {doc.paragraphs[i].text[:80]}...")

# 3. Check Figure Captions
print("\n--- 3. Check Figures in Body ---")
figs = []
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith("Hình ") and i > 180:
        figs.append((i, p.text.strip()))
print(f"Total figures in body: {len(figs)}")
for idx, f in figs[:6]:
    print(f"  P{idx}: {f}")
print("  ...")
for idx, f in figs[-4:]:
    print(f"  P{idx}: {f}")

# 4. Check Table Captions
print("\n--- 4. Check Tables in Body ---")
tables = []
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith("Bảng ") and i > 180 and not p.text.strip().startswith("Bảng conversation_members"):
        tables.append((i, p.text.strip()))
print(f"Total tables in body: {len(tables)}")
for idx, t in tables:
    print(f"  P{idx}: {t}")

# 5. Copy to Downloads
print("\n--- 5. Sync to Downloads ---")
dest1 = r'C:\Users\ADMIN\Downloads\Báo cáo Lập trình mạng - Bản hoàn thiện 1'
dest2 = r'C:\Users\ADMIN\Downloads\Báo cáo Lập trình mạng - Bản hoàn thiện.docx'
shutil.copy2(DOCX_PATH, dest1)
shutil.copy2(DOCX_PATH, dest2)
print(f"Synced successfully to:\n  {dest1} ({os.path.getsize(dest1)} bytes)\n  {dest2} ({os.path.getsize(dest2)} bytes)")
