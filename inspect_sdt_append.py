import docx
import xml.etree.ElementTree as ET

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')
elem = doc._body._body[73]

sdt_content = None
for child in elem:
    if child.tag.endswith('sdtContent'):
        sdt_content = child
        break

print("sdtContent found:", sdt_content is not None)
if sdt_content is not None:
    paras = list(sdt_content)
    print("Number of children in sdtContent:", len(paras))
    for p in paras[-3:]:
        texts = [t.text for t in p.iter() if t.tag.endswith('}t') and t.text]
        print("Last entries:", "".join(texts))
