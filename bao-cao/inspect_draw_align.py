import sys
import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document(r'C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

for i, p in enumerate(doc.paragraphs):
    t = p.text.strip()
    if t.startswith('Hình '):
        prev_p = doc.paragraphs[i-1] if i > 0 else None
        prev_has_draw = any('drawing' in r._r.xml for r in prev_p.runs) if prev_p else False
        p_has_draw = any('drawing' in r._r.xml for r in p.runs)
        print(f"Caption P{i} [align={p.alignment}]: {t[:50]}")
        print(f"  Prev P{i-1} [align={prev_p.alignment}, has_draw={prev_has_draw}, text='{prev_p.text[:30]}']")
