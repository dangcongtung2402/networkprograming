import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
body = doc._body._body
for idx in range(65, min(85, len(body))):
    child = body[idx]
    tag = child.tag.split('}')[-1]
    text = ""
    if tag == 'p':
        p = docx.text.paragraph.Paragraph(child, doc)
        text = p.text.strip()
    elif tag == 'tbl':
        tbl = docx.table.Table(child, doc)
        text = f"Table with {len(tbl.rows)} rows"
    print(f"{idx:2d}: [{tag}] {text}")
