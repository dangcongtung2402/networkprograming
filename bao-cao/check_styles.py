import docx
from docx.oxml import parse_xml
from docx.oxml.ns import nsdecls

doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

print("Styles available:")
for s in doc.styles:
    if 'Figure' in s.name or 'Table' in s.name or 'VKU' in s.name or 'Heading' in s.name:
        print(f"  {s.name} (type={s.type})")
