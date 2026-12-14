import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
import re
import shutil

DOC_PATH = "e:/LTMDITU/bao-cao/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx"
doc = docx.Document(DOC_PATH)

def set_center(p):
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    pPr = p._p.get_or_add_pPr()
    jc = pPr.find(qn('w:jc'))
    if jc is None:
        jc = OxmlElement('w:jc')
        pPr.append(jc)
    jc.set(qn('w:val'), 'center')

def set_justify(p):
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    pPr = p._p.get_or_add_pPr()
    jc = pPr.find(qn('w:jc'))
    if jc is not None:
        jc.set(qn('w:val'), 'both')

# Polish paragraphs
for p in doc.paragraphs:
    txt = p.text.strip()
    # Check if real caption
    if re.match(r'^Hình\s+\d+\.', txt) or re.match(r'^Bảng\s+\d+\.', txt):
        set_center(p)
    elif txt.startswith("Bảng tin") or txt.startswith("Bảng dưới"):
        set_justify(p)

doc.save(DOC_PATH)
print("Polished and saved to:", DOC_PATH)

# Copy to Downloads
DOWNLOADS_PATH = "C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx"
shutil.copy2(DOC_PATH, DOWNLOADS_PATH)
print("Copied to Downloads:", DOWNLOADS_PATH)
