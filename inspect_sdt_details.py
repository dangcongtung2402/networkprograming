import docx
import xml.etree.ElementTree as ET

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
body = doc._body._body

for i in range(70, 77):
    elem = body[i]
    tag = elem.tag.split('}')[-1]
    xml_str = ET.tostring(elem, encoding='utf-8').decode('utf-8')
    print(f"Element {i} [{tag}]: length {len(xml_str)} chars")
    # print text inside
    texts = [t.text for t in elem.iter() if t.tag.endswith('}t') and t.text]
    print(f"   Texts: {texts[:5]} ... total texts: {len(texts)}")
