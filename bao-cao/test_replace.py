import docx
from docx.shared import Inches

def replace_image_in_paragraph(p, new_image_path, width_inches=5.8):
    # clear all runs and element children
    p.text = ''
    p.alignment = docx.enum.text.WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture(new_image_path, width=Inches(width_inches))

# Test on test_pic.docx
test_doc = docx.Document('bao-cao/test_pic.docx')
p = test_doc.paragraphs[0]
replace_image_in_paragraph(p, 'bao-cao/so-do/01-ket-noi.png')
test_doc.save('bao-cao/test_replace.docx')
print("Successfully replaced image in paragraph!")
