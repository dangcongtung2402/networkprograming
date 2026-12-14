import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

print("=== PARAGRAPHS 192 to 251 (CHƯƠNG 1) ===")
for i in range(192, 252):
    p = doc.paragraphs[i]
    print(f"P{i:3d} [{p.style.name}]: {p.text.strip()}")
