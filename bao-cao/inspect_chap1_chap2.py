import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

for i in range(150, 240):
    p = doc.paragraphs[i]
    if p.text.strip():
        print(f"P{i} [{p.style.name}]: {p.text[:90]}")
