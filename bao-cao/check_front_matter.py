import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

for i in range(32):
    p = doc.paragraphs[i]
    print(f"P{i:2d} [{p.style.name}]: {p.text.strip()}")
