import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document(r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx')
for i, p in enumerate(doc.paragraphs):
    drawings = p._p.xpath('.//w:drawing')
    if drawings:
        nxt = doc.paragraphs[i+1].text[:70] if i+1 < len(doc.paragraphs) else ''
        print(f'P{i} [drawing count: {len(drawings)}] text="{p.text.strip()[:40]}" -> next: "{nxt}"')
