import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
for i in range(450, min(475, len(doc.paragraphs))):
    p = doc.paragraphs[i]
    print(f'{i:3d}: {p.text}')
