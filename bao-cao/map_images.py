import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

for i, p in enumerate(doc.paragraphs):
    has_image = any('graphic' in r._element.xml for r in p.runs)
    if has_image:
        prev_text = doc.paragraphs[i-1].text.strip() if i > 0 else ""
        next_text = doc.paragraphs[i+1].text.strip() if i+1 < len(doc.paragraphs) else ""
        print(f"P{i} [IMAGE]:\n  Prev: {prev_text}\n  Next: {next_text}\n")
