import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
p = doc.paragraphs[117]
if p._p.pPr is not None:
    print(p._p.pPr.xml)
else:
    print("pPr is None!")
