import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
body = doc._body._body
for idx, child in enumerate(body):
    tag = child.tag.split('}')[-1]
    text = ""
    if tag == 'p':
        p = docx.text.paragraph.Paragraph(child, doc)
        text = p.text.strip()
    elif tag == 'tbl':
        tbl = docx.table.Table(child, doc)
        text = f"Table with {len(tbl.rows)} rows"
    if '3.3.5' in text or 'Bảng 21' in text or '3.4.' in text:
        print(f"Body element {idx:3d}: [{tag}] {text[:80]}")
