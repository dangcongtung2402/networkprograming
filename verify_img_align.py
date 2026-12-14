import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

img_paras = []
for i, p in enumerate(doc.paragraphs):
    if 'graphic' in p._p.xml:
        jc_elem = p._p.get_or_add_pPr().find('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}jc')
        jc_val = jc_elem.attrib.get('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}val') if jc_elem is not None else "MISSING"
        img_paras.append((i, p.alignment, jc_val))

print(f"Total image paragraphs: {len(img_paras)}")
for idx, align, jc in img_paras:
    print(f"P{idx:3d} [{align}, jc={jc}]")
