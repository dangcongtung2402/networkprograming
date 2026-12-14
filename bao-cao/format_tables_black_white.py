from pathlib import Path

from docx import Document
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import RGBColor


SOURCE = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_CanLeBang.docx")
OUTPUT = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_BangDenTrang.docx")


def set_table_borders(table):
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.find(qn("w:tblBorders"))
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)

    for edge_name in ("top", "left", "bottom", "right", "insideH", "insideV"):
        edge = borders.find(qn(f"w:{edge_name}"))
        if edge is None:
            edge = OxmlElement(f"w:{edge_name}")
            borders.append(edge)
        edge.set(qn("w:val"), "single")
        edge.set(qn("w:sz"), "6")  # 0,75 pt, rõ nhưng không làm bảng nặng
        edge.set(qn("w:space"), "0")
        edge.set(qn("w:color"), "000000")


def set_cell_white(cell):
    tc_pr = cell._tc.get_or_add_tcPr()
    for old in list(tc_pr.findall(qn("w:shd"))):
        tc_pr.remove(old)
    shading = OxmlElement("w:shd")
    shading.set(qn("w:val"), "clear")
    shading.set(qn("w:color"), "auto")
    shading.set(qn("w:fill"), "FFFFFF")
    tc_pr.append(shading)

    borders = tc_pr.find(qn("w:tcBorders"))
    if borders is None:
        borders = OxmlElement("w:tcBorders")
        tc_pr.append(borders)
    for edge_name in ("top", "left", "bottom", "right"):
        edge = borders.find(qn(f"w:{edge_name}"))
        if edge is None:
            edge = OxmlElement(f"w:{edge_name}")
            borders.append(edge)
        edge.set(qn("w:val"), "single")
        edge.set(qn("w:sz"), "6")
        edge.set(qn("w:space"), "0")
        edge.set(qn("w:color"), "000000")


def set_run_black(run, bold=None):
    run.font.color.rgb = RGBColor(0, 0, 0)
    r_pr = run._element.get_or_add_rPr()
    color = r_pr.find(qn("w:color"))
    if color is None:
        color = OxmlElement("w:color")
        r_pr.append(color)
    color.set(qn("w:val"), "000000")
    for attribute in ("w:themeColor", "w:themeTint", "w:themeShade"):
        color.attrib.pop(qn(attribute), None)
    if bold is not None:
        run.bold = bold


def main():
    document = Document(SOURCE)

    for table in document.tables:
        set_table_borders(table)
        for row_index, row in enumerate(table.rows):
            for cell in row.cells:
                set_cell_white(cell)
                for paragraph in cell.paragraphs:
                    for run in paragraph.runs:
                        set_run_black(run, bold=True if row_index == 0 else None)

    document.save(OUTPUT)
    print(OUTPUT)


if __name__ == "__main__":
    main()
