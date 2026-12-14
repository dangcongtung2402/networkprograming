import docx
from docx.shared import Inches, Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
import os

doc_path = 'C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx'
doc = docx.Document(doc_path)

def set_center(p):
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    pPr = p._p.get_or_add_pPr()
    jc = pPr.find(qn('w:jc'))
    if jc is None:
        jc = OxmlElement('w:jc')
        pPr.append(jc)
    jc.set(qn('w:val'), 'center')

# Find 3.4. Kiểm thử
p_target = None
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('3.4. Kiểm thử'):
        p_target = p
        print(f"Found target paragraph at P{i}: {p.text}")
        break

if p_target:
    print("Target found!")
else:
    print("Target not found!")
