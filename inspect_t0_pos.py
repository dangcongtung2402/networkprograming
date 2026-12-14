import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
t0 = doc.tables[0]
for r in t0.rows:
    print([c.text.strip().replace('\n', ' ') for c in r.cells])

# check where table 0 is located relative to paragraphs
# In docx, body contains elements in order (paragraphs and tables)
body = doc._body._body
for idx, child in enumerate(body):
    tag = child.tag.split('}')[-1]
    if tag == 'tbl':
        print(f"Body element {idx} is a TABLE")
        break
    elif tag == 'p':
        txt = child.text
        if any(w in (txt or '') for w in ['TỪ VIẾT TẮT', 'DANH MỤC', 'MỞ ĐẦU']):
            print(f"Body element {idx} is a paragraph: {txt}")
