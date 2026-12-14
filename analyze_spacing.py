import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

print(f'Total paragraphs: {len(doc.paragraphs)}')
print(f'Total tables: {len(doc.tables)}')

# Check paragraph spacing
spacings = set()
for p in doc.paragraphs:
    pf = p.paragraph_format
    spacings.add((pf.space_before, pf.space_after, pf.line_spacing))
print('Paragraph spacing samples:', list(spacings)[:10])

# Check images in doc
images = []
for p in doc.paragraphs:
    for run in p.runs:
        if 'graphic' in run._r.xml:
            images.append(p.text[:40])
print(f'Found {len(images)} inline image drawings in paragraphs.')

