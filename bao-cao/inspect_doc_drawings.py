import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document(r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx')
for i, p in enumerate(doc.paragraphs):
    has_draw = any('drawing' in r._r.xml for r in p.runs)
    if has_draw:
        nxt = doc.paragraphs[i+1].text[:60] if i+1 < len(doc.paragraphs) else ''
        print(f'P{i} [drawing] text="{p.text.strip()}" -> next: "{nxt}"')
