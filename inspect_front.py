import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
for i in range(80):
    p = doc.paragraphs[i]
    t = p.text.strip()
    if t:
        print(f'{i:2d}: {t}')
    else:
        print(f'{i:2d}: [EMPTY]')
