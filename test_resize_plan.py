import docx
import xml.etree.ElementTree as ET

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

resized = 0
for i, p in enumerate(doc.paragraphs):
    if 'graphic' in p._p.xml:
        # let's check
        for r in p.runs:
            for elem in r._r.iter():
                if elem.tag.endswith('extent'):
                    cx = int(elem.attrib.get('cx', 0))
                    cy = int(elem.attrib.get('cy', 0))
                    max_cx = int(5.0 * 914400)
                    max_cy = int(4.0 * 914400)
                    ratio = 1.0
                    if cy > max_cy:
                        ratio = min(ratio, max_cy / cy)
                    if cx * ratio > max_cx:
                        ratio = min(ratio, max_cx / cx)
                    if ratio < 1.0:
                        resized += 1
                        print(f"P{i:3d}: was ({cx/914400:.2f}, {cy/914400:.2f}) -> now ({cx*ratio/914400:.2f}, {cy*ratio/914400:.2f})")

print(f"Total drawings to be resized: {resized}")
