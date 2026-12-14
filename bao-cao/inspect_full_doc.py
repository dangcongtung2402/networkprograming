import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

print(f"Total Paragraphs: {len(doc.paragraphs)}, Tables: {len(doc.tables)}")

for i, p in enumerate(doc.paragraphs):
    if p.style.name.startswith(('Heading', 'VKU Front')):
        print(f"P{i:3d} [{p.style.name}]: {p.text.strip()}")
