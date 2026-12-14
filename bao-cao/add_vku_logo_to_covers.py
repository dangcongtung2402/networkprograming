from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.shared import Cm, Pt


SOURCE = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_DinhDangHoanThien.docx")
LOGO = Path(r"E:\LTMDITU\bao-cao\assets\image1.jpg")
OUTPUT = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_BiaLogoVKU.docx")


def clear_paragraph(paragraph):
    """Remove only the content of a known blank placeholder paragraph."""
    p = paragraph._p
    for child in list(p):
        if child.tag != qn("w:pPr"):
            p.remove(child)


def insert_centered_logo(paragraph):
    clear_paragraph(paragraph)
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    fmt = paragraph.paragraph_format
    fmt.space_before = Pt(2)
    fmt.space_after = Pt(10)
    fmt.line_spacing = 1
    run = paragraph.add_run()
    inline = run.add_picture(str(LOGO), width=Cm(3.7))
    doc_pr = inline._inline.docPr
    doc_pr.set("name", "Logo VKU")
    doc_pr.set("descr", "Logo Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn")


def remove_page_borders(document):
    for section in document.sections:
        sect_pr = section._sectPr
        for borders in list(sect_pr.findall(qn("w:pgBorders"))):
            sect_pr.remove(borders)


def main():
    if not SOURCE.exists():
        raise FileNotFoundError(SOURCE)
    if not LOGO.exists():
        raise FileNotFoundError(LOGO)

    document = Document(SOURCE)
    remove_page_borders(document)

    # Hai đoạn trống dành sẵn trên hai trang bìa, ngay dưới tên khoa.
    for paragraph_index in (4, 19):
        insert_centered_logo(document.paragraphs[paragraph_index])

    document.save(OUTPUT)
    print(OUTPUT)


if __name__ == "__main__":
    main()
