import docx
import re

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
for i, p in enumerate(doc.paragraphs):
    # search for page citation like tr. 15, trang 20, etc.
    matches = re.findall(r'\b(tr\.\s*\d+|trang\s+\d+)\b', p.text, re.IGNORECASE)
    if matches:
        print(f"P{i:3d}: {matches} in: {p.text[:100]}")
