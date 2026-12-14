from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm


SOURCE = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_BiaLogoVKU.docx")
OUTPUT = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_CanLeBang.docx")


def remove_setting(element, tag_name):
    for child in list(element.findall(qn(tag_name))):
        element.remove(child)


def set_repeat_table_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    for old in list(tr_pr.findall(qn("w:tblHeader"))):
        tr_pr.remove(old)
    header = OxmlElement("w:tblHeader")
    header.set(qn("w:val"), "true")
    tr_pr.append(header)


def prevent_row_split(row):
    tr_pr = row._tr.get_or_add_trPr()
    if tr_pr.find(qn("w:cantSplit")) is None:
        tr_pr.append(OxmlElement("w:cantSplit"))


def main():
    document = Document(SOURCE)

    # Tắt lề đối xứng: trang lẻ và trang chẵn dùng cùng một hệ lề.
    settings = document.settings._element
    remove_setting(settings, "w:mirrorMargins")

    for section in document.sections:
        section.left_margin = Cm(3)
        section.right_margin = Cm(2)
        section.top_margin = Cm(2)
        section.bottom_margin = Cm(2)
        section.gutter = Cm(0)

    # Giữ các bảng nhất quán khi bắt buộc kéo qua trang kế tiếp.
    for table in document.tables:
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        if len(table.rows) > 1:
            set_repeat_table_header(table.rows[0])
        for row in table.rows:
            prevent_row_split(row)

    document.save(OUTPUT)
    print(OUTPUT)


if __name__ == "__main__":
    main()
