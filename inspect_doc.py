import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
empty_count = sum(1 for p in doc.paragraphs if not p.text.strip())
print(f'Total paragraphs: {len(doc.paragraphs)}, Empty paragraphs: {empty_count}')

page_breaks = 0
for i, p in enumerate(doc.paragraphs):
    if 'w:br w:type="page"' in p._p.xml or '<w:pageBreakBefore' in p._p.xml:
        page_breaks += 1
        print(f'Page break at P{i}: {p.text[:60]}')

print(f'Total explicit page breaks: {page_breaks}')
