import sys
import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH

sys.stdout.reconfigure(encoding='utf-8')

DOCX_PATH = r'C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx'
doc = docx.Document(DOCX_PATH)

# 1. Update style Caption
if 'Caption' in doc.styles:
    doc.styles['Caption'].paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER

fig_count = 0
tbl_count = 0
img_count = 0

for i, p in enumerate(doc.paragraphs):
    text = p.text.strip()
    
    # Check figure caption
    if text.startswith('Hình ') or text.startswith('HÌNH '):
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        fig_count += 1
        print(f"Centered Figure Caption [{fig_count}]: P{i} -> {text[:60]}")
        
        # Check preceding paragraph for image/drawing
        if i > 0:
            prev_p = doc.paragraphs[i-1]
            has_draw = any('drawing' in r._r.xml for r in prev_p.runs) or len(prev_p._p.xpath('.//w:drawing')) > 0
            if has_draw:
                prev_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                img_count += 1
                print(f"  Centered Preceding Image: P{i-1}")
    
    # Check table caption
    elif text.startswith('Bảng ') or text.startswith('BẢNG '):
        # Don't touch if it's not a caption (e.g. if text is very long or mentions Bảng in text)
        if len(text) < 120 and (p.style.name == 'Caption' or 'Bảng ' in text[:10]):
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            tbl_count += 1
            print(f"Centered Table Caption [{tbl_count}]: P{i} -> {text[:60]}")

print(f"\nSummary:")
print(f"- Total figure captions centered: {fig_count}")
print(f"- Total preceding image paragraphs centered: {img_count}")
print(f"- Total table captions centered: {tbl_count}")

doc.save(DOCX_PATH)
print("Saved updated document successfully!")
