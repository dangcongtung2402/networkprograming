import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

for p in doc.paragraphs[158:175]:
    if p.text.strip():
        fonts = set()
        sizes = set()
        for r in p.runs:
            fonts.add(r.font.name or (p.style.font.name if p.style and p.style.font else None))
            sizes.add(r.font.size.pt if r.font.size else (p.style.font.size.pt if p.style and p.style.font and p.style.font.size else None))
        print(f"P: style={p.style.name}, fonts={fonts}, sizes={sizes}, text={p.text[:60]}")
