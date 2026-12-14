import docx

doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

# Check paragraph 171 (which had Hình 1.1 image)
p_img = doc.paragraphs[171]
print("Before:", len(p_img.runs), [len(r._element.findall('.//{http://schemas.openxmlformats.org/wordprocessingml/2006/main}drawing')) for r in p_img.runs])

# Test creating a test doc to see how add_picture works
test_doc = docx.Document()
p = test_doc.add_paragraph()
r = p.add_run()
r.add_picture('bao-cao/so-do/01-ket-noi.png', width=docx.shared.Inches(5.5))
test_doc.save('bao-cao/test_pic.docx')
print("Saved test_pic.docx successfully!")
