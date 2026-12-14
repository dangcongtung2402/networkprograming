import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document(r'C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

print(f"Total paragraphs: {len(doc.paragraphs)}")

fig_captions = []
for i, p in enumerate(doc.paragraphs):
    t = p.text.strip()
    if t.startswith('Hình ') or t.startswith('HÌNH '):
        fig_captions.append((i, p))

print(f"Found {len(fig_captions)} figure captions:")
for i, p in fig_captions:
    print(f"  P{i} [style={p.style.name}, align={p.alignment}]: {p.text}")
