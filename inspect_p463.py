import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
for i in range(458, 470):
    p = doc.paragraphs[i]
    print(f'{i}: {p.text}')

print('--- Table 21 content ---')
# Let's find table 21
for idx, table in enumerate(doc.tables):
    for row in table.rows[:2]:
        row_text = [cell.text.strip() for cell in row.cells]
        if any('Chức năng' in t or 'Thao tác' in t for t in row_text):
            print(f'Table index {idx}:', row_text)
            for r in table.rows:
                print('  ', [c.text.strip().replace('\n', ' ') for c in r.cells])
            break
