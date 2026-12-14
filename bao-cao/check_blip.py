import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document(r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

for i in [198, 212, 223, 233, 238]:
    p = doc.paragraphs[i]
    drawings = p._p.xpath('.//w:drawing')
    for d in drawings:
        blips = d.xpath('.//*[local-name()="blip"]')
        for b in blips:
            for k, v in b.attrib.items():
                if 'embed' in k:
                    rel = doc.part.rels[v]
                    print(f'P{i}: embed={v} -> {rel.target_ref}')
