import docx
import xml.etree.ElementTree as ET

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

print(f"Total paragraphs: {len(doc.paragraphs)}")

for i, p in enumerate(doc.paragraphs):
    if 'graphic' in p._p.xml:
        # find drawing info
        tree = ET.fromstring(p._p.xml)
        for elem in tree.iter():
            if elem.tag.endswith('extent'):
                cx = int(elem.attrib.get('cx', 0)) / 914400.0
                cy = int(elem.attrib.get('cy', 0)) / 914400.0
                caption = ""
                if i+1 < len(doc.paragraphs):
                    caption = doc.paragraphs[i+1].text.strip()
                print(f"P{i:3d}: width={cx:.2f} in, height={cy:.2f} in | Caption: {caption}")
