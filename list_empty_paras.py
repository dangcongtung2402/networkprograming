import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
empty_indices = [i for i, p in enumerate(doc.paragraphs) if not p.text.strip()]
print(f"Total empty paragraphs: {len(empty_indices)}")
print("Empty indices:", empty_indices)
