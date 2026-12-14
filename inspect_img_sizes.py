import docx
from docx.shared import Inches, Pt, Emu

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

for i, p in enumerate(doc.paragraphs):
    for run in p.runs:
        if 'graphic' in run._r.xml:
            # find extent
            import xml.etree.ElementTree as ET
            tree = ET.fromstring(run._r.xml)
            for elem in tree.iter():
                if elem.tag.endswith('extent'):
                    cx = int(elem.attrib.get('cx', 0))
                    cy = int(elem.attrib.get('cy', 0))
                    print(f'P{i:3d}: cx={cx/914400:.2f} in, cy={cy/914400:.2f} in | next para: {doc.paragraphs[i+1].text[:50] if i+1 < len(doc.paragraphs) else ""}')
