import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

print("=== CHECKING SECTIONS DETAIL ===")
current_heading = ""
for i, p in enumerate(doc.paragraphs):
    if p.style.name.startswith('Heading'):
        current_heading = f"P{i} [{p.style.name}]: {p.text.strip()}"
        print(current_heading)
    elif p.text.strip().startswith('Bảng '):
        print(f"  Table Caption P{i}: {p.text.strip()}")
