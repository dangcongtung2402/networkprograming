import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

tables = []
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('Bảng '):
        tables.append((i, p.text.strip(), p.alignment, p._p.get_or_add_pPr().find('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}jc').attrib.get('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}val')))

print(f"Total table captions found: {len(tables)}")
for idx, text, align, jc in tables:
    print(f"P{idx:3d} [{align}, jc={jc}]: {text}")
