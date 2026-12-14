import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
for i in range(254, 276):
    t = doc.paragraphs[i].text.strip()
    print(f"P{i:3d}: {'[EMPTY]' if not t else t[:80]}")
