import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

figs = []
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('Hình '):
        figs.append((i, p.text.strip(), p.alignment, p._p.get_or_add_pPr().find('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}jc').attrib.get('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}val')))

print(f"Total figures found: {len(figs)}")
for idx, text, align, jc in figs:
    print(f"P{idx:3d} [{align}, jc={jc}]: {text}")
