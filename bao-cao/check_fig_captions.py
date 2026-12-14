import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

print("=== EXISTING FIGURE CAPTIONS IN BODY ===")
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('Hình '):
        print(f"P{i} [{p.style.name}]: {p.text.strip()}")
