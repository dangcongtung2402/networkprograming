import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document(r'C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

print(f"Total paragraphs: {len(doc.paragraphs)}")

# Check style Caption
if 'Caption' in doc.styles:
    style_caption = doc.styles['Caption']
    print(f"Caption style alignment: {style_caption.paragraph_format.alignment}")

for i, p in enumerate(doc.paragraphs):
    t = p.text.strip()
    if t.lower().startswith('hình ') or t.lower().startswith('hình:') or p.style.name == 'Caption':
        print(f"P{i} [style={p.style.name}, align={p.alignment}]: {t}")
