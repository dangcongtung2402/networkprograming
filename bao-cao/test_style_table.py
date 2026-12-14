import sys
import docx
from docx.oxml import parse_xml
from docx.oxml.ns import nsdecls

sys.stdout.reconfigure(encoding='utf-8')

def style_table(table, col_widths=None):
    tblPr = table._tbl.tblPr
    borders = parse_xml(
        f'<w:tblBorders {nsdecls("w")}>\n'
        f'  <w:top w:val="single" w:sz="6" w:space="0" w:color="333333"/>\n'
        f'  <w:left w:val="none"/>\n'
        f'  <w:bottom w:val="single" w:sz="8" w:space="0" w:color="333333"/>\n'
        f'  <w:right w:val="none"/>\n'
        f'  <w:insideH w:val="single" w:sz="4" w:space="0" w:color="CCCCCC"/>\n'
        f'  <w:insideV w:val="none"/>\n'
        f'</w:tblBorders>'
    )
    tblPr.append(borders)
    
    # header shading
    for c in table.rows[0].cells:
        tcPr = c._tc.get_or_add_tcPr()
        shd = parse_xml(f'<w:shd {nsdecls("w")} w:fill="F0F4F8"/>')
        tcPr.append(shd)

doc = docx.Document()
tbl = doc.add_table(rows=2, cols=2)
tbl.cell(0, 0).text = "Header 1"
tbl.cell(0, 1).text = "Header 2"
tbl.cell(1, 0).text = "Data 1"
tbl.cell(1, 1).text = "Data 2"
style_table(tbl)
doc.save('test_tbl_styled.docx')
print('Table styling test passed!')
