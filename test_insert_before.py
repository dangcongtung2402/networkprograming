import docx
from docx.shared import Inches, Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

doc = docx.Document()
p1 = doc.add_paragraph("Paragraph 1")
p2 = doc.add_paragraph("Paragraph 2")

# insert between p1 and p2
p_new = p2.insert_paragraph_before()
p_new.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = p_new.add_run("Inserted between 1 and 2")
run.font.name = "Times New Roman"

print([p.text for p in doc.paragraphs])
