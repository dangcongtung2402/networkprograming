import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
try:
    s = doc.styles['Caption']
    print("Caption style alignment:", s.paragraph_format.alignment)
except Exception as e:
    print("Caption style error:", e)
