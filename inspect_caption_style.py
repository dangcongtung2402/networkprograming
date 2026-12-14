import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
for i, p in enumerate(doc.paragraphs):
    if p.text.startswith('Hình '):
        print(f"P{i:3d}: text='{p.text}'")
        print(f"     alignment={p.alignment}")
        for r in p.runs:
            print(f"     run font={r.font.name}, size={r.font.size}, italic={r.italic}, bold={r.bold}")
        break
