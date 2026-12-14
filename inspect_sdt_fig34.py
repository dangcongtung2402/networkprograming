import docx
import xml.etree.ElementTree as ET

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
elem = doc._body._body[73]
# find paragraphs inside sdt
for p in elem.iter('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}p'):
    texts = [t.text for t in p.iter('{http://schemas.openxmlformats.org/wordprocessingml/2006/main}t') if t.text]
    full = "".join(texts)
    if 'Hình 33' in full or 'Hình 34' in full:
        print(ET.tostring(p, encoding='utf-8').decode('utf-8'))
