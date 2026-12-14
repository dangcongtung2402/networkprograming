from pathlib import Path
import re

from docx import Document
from docx.enum.section import WD_SECTION_START, WD_ORIENT
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


SOURCE = Path(r"C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang.docx")
OUTPUT = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_DinhDangHoanThien.docx")


def get_style(doc, name):
    return next((style for style in doc.styles if style.name == name), None)


def set_run_font(run, name="Times New Roman", size=None, bold=None, italic=None):
    run.font.name = name
    if run._element.get_or_add_rPr().rFonts is None:
        run._element.get_or_add_rPr().append(OxmlElement("w:rFonts"))
    fonts = run._element.get_or_add_rPr().rFonts
    for attr in ("ascii", "hAnsi", "eastAsia", "cs"):
        fonts.set(qn(f"w:{attr}"), name)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic
    run.font.color.rgb = RGBColor(0, 0, 0)


def set_style_font(style, name, size, bold=None, italic=None):
    style.font.name = name
    style._element.get_or_add_rPr().rFonts.set(qn("w:ascii"), name)
    style._element.get_or_add_rPr().rFonts.set(qn("w:hAnsi"), name)
    style._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), name)
    style._element.get_or_add_rPr().rFonts.set(qn("w:cs"), name)
    style.font.size = Pt(size)
    style.font.color.rgb = RGBColor(0, 0, 0)
    if bold is not None:
        style.font.bold = bold
    if italic is not None:
        style.font.italic = italic


def paragraph_has_image(paragraph):
    return bool(paragraph._p.xpath(".//w:drawing | .//w:pict"))


def paragraph_is_code(paragraph):
    text = paragraph.text.strip()
    fonts = {run.font.name for run in paragraph.runs if run.font.name}
    if "Courier New" in fonts:
        return True
    if paragraph._p.xpath("./w:pPr/w:shd"):
        return True
    return bool(
        re.match(r"^(//|/\*|\*|public |private |protected |class |import |package |SELECT |INSERT |UPDATE |DELETE |mysql>)", text)
    )


def set_cell_margins(cell, top=75, start=90, bottom=75, end=90):
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for side, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn(f"w:{side}"))
        if node is None:
            node = OxmlElement(f"w:{side}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


doc = Document(SOURCE)

# Khổ A4 và lề thống nhất theo biểu mẫu báo cáo VKU.
for section in doc.sections:
    section.orientation = WD_ORIENT.PORTRAIT
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.left_margin = Cm(3.0)
    section.right_margin = Cm(2.0)
    section.top_margin = Cm(2.0)
    section.bottom_margin = Cm(2.0)
    section.header_distance = Cm(1.0)
    section.footer_distance = Cm(1.0)
    section.gutter = Cm(0)

# Hệ thống kiểu chữ và phân cấp tiêu đề.
normal = get_style(doc, "Normal")
if normal is not None:
    set_style_font(normal, "Times New Roman", 13)
    normal.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    normal.paragraph_format.line_spacing = 1.2
    normal.paragraph_format.space_before = Pt(0)
    normal.paragraph_format.space_after = Pt(3)
    normal.paragraph_format.widow_control = True

list_style = get_style(doc, "List Paragraph")
if list_style is not None:
    set_style_font(list_style, "Times New Roman", 13)
    list_style.paragraph_format.line_spacing = 1.15
    list_style.paragraph_format.space_after = Pt(2)
    list_style.paragraph_format.widow_control = True

heading_specs = {
    "Heading 1": (18, True, False, WD_ALIGN_PARAGRAPH.CENTER, 0, 12),
    "Heading 2": (15, True, False, WD_ALIGN_PARAGRAPH.LEFT, 10, 4),
    "Heading 3": (13, True, True, WD_ALIGN_PARAGRAPH.LEFT, 7, 3),
}
for name, (size, bold, italic, alignment, before, after) in heading_specs.items():
    style = get_style(doc, name)
    if style is None:
        continue
    set_style_font(style, "Times New Roman", size, bold, italic)
    style.paragraph_format.alignment = alignment
    style.paragraph_format.space_before = Pt(before)
    style.paragraph_format.space_after = Pt(after)
    style.paragraph_format.line_spacing = 1.1
    style.paragraph_format.keep_with_next = True
    style.paragraph_format.keep_together = True
    style.paragraph_format.widow_control = True

caption_style = get_style(doc, "Caption")
if caption_style is not None:
    set_style_font(caption_style, "Times New Roman", 12, False, False)
    caption_style.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    caption_style.paragraph_format.line_spacing = 1.05
    caption_style.paragraph_format.space_before = Pt(3)
    caption_style.paragraph_format.space_after = Pt(6)
    caption_style.paragraph_format.keep_together = True
    caption_style.paragraph_format.widow_control = True

body_start = next(
    (index for index, paragraph in enumerate(doc.paragraphs) if paragraph.text.strip() == "MỞ ĐẦU"),
    0,
)
reference_start = next(
    (index for index, paragraph in enumerate(doc.paragraphs) if paragraph.text.strip() == "TÀI LIỆU THAM KHẢO"),
    len(doc.paragraphs),
)

for index, paragraph in enumerate(doc.paragraphs):
    text = paragraph.text.strip()
    is_image = paragraph_has_image(paragraph)
    is_code = paragraph_is_code(paragraph)

    if paragraph.style.name == "Heading 1":
        paragraph.paragraph_format.page_break_before = True
        for run in paragraph.runs:
            set_run_font(run, size=18, bold=True, italic=False)
    elif paragraph.style.name == "Heading 2":
        for run in paragraph.runs:
            set_run_font(run, size=15, bold=True, italic=False)
    elif paragraph.style.name == "Heading 3":
        for run in paragraph.runs:
            set_run_font(run, size=13, bold=True, italic=True)
    elif paragraph.style.name == "Caption" or text.startswith(("Hình ", "Bảng ")):
        paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        paragraph.paragraph_format.keep_together = True
        paragraph.paragraph_format.widow_control = True
        if text.startswith("Bảng "):
            paragraph.paragraph_format.keep_with_next = True
            paragraph.paragraph_format.space_before = Pt(6)
            paragraph.paragraph_format.space_after = Pt(3)
        else:
            paragraph.paragraph_format.keep_with_next = False
            paragraph.paragraph_format.space_before = Pt(2)
            paragraph.paragraph_format.space_after = Pt(6)
        for run in paragraph.runs:
            set_run_font(run, size=12, bold=False, italic=False)
    elif is_image:
        paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        paragraph.paragraph_format.line_spacing = 1
        paragraph.paragraph_format.space_before = Pt(3)
        paragraph.paragraph_format.space_after = Pt(2)
        paragraph.paragraph_format.keep_with_next = True
        paragraph.paragraph_format.keep_together = True
    elif index >= body_start and paragraph.style.name == "Normal" and text:
        paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT if is_code else WD_ALIGN_PARAGRAPH.JUSTIFY
        paragraph.paragraph_format.first_line_indent = Cm(0) if is_code else Cm(1.0)
        paragraph.paragraph_format.line_spacing = 1.0 if is_code else (1.05 if index > reference_start else 1.2)
        paragraph.paragraph_format.space_before = Pt(0)
        paragraph.paragraph_format.space_after = Pt(2 if is_code else 3)
        paragraph.paragraph_format.widow_control = True
        paragraph.paragraph_format.first_line_indent = Cm(0) if index > reference_start else paragraph.paragraph_format.first_line_indent
        for run in paragraph.runs:
            if is_code or run.font.name == "Courier New":
                set_run_font(run, "Courier New", 9.5)
            else:
                set_run_font(run, "Times New Roman", 12 if index > reference_start else 13)
    elif index >= body_start and paragraph.style.name == "List Paragraph":
        paragraph.paragraph_format.line_spacing = 1.15
        paragraph.paragraph_format.space_after = Pt(2)
        paragraph.paragraph_format.widow_control = True
        for run in paragraph.runs:
            set_run_font(run, "Times New Roman", 13)

# Căn giữa và giới hạn chiều rộng ảnh, giữ nguyên tỉ lệ.
max_width = Cm(15.5)
for shape in doc.inline_shapes:
    shape._inline.graphic.graphicData.pic.spPr.xfrm.ext.cx = shape.width
    shape._inline.graphic.graphicData.pic.spPr.xfrm.ext.cy = shape.height
    if shape.width > max_width:
        ratio = max_width / shape.width
        shape.width = max_width
        shape.height = int(shape.height * ratio)

# Chuẩn hóa bảng: giữ màu hiện có, tăng độ thoáng và tránh tách hàng qua trang.
for table in doc.tables:
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    if table.rows:
        header_pr = table.rows[0]._tr.get_or_add_trPr()
        if header_pr.find(qn("w:tblHeader")) is None:
            header_pr.append(OxmlElement("w:tblHeader"))
    for row_index, row in enumerate(table.rows):
        tr_pr = row._tr.get_or_add_trPr()
        if tr_pr.find(qn("w:cantSplit")) is None:
            tr_pr.append(OxmlElement("w:cantSplit"))
        for cell in row.cells:
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            set_cell_margins(cell)
            for paragraph in cell.paragraphs:
                paragraph.paragraph_format.first_line_indent = Cm(0)
                paragraph.paragraph_format.line_spacing = 1.05
                paragraph.paragraph_format.space_before = Pt(0)
                paragraph.paragraph_format.space_after = Pt(0)
                paragraph.paragraph_format.widow_control = True
                if row_index == 0:
                    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
                for run in paragraph.runs:
                    if run.font.name == "Courier New":
                        set_run_font(run, "Courier New", 9)
                    else:
                        set_run_font(run, "Times New Roman", 10.5, bold=True if row_index == 0 else run.bold)

# Đồng bộ font phần chân trang nhưng giữ nguyên trường số trang và đường kẻ.
for section in doc.sections:
    for paragraph in section.footer.paragraphs:
        paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        for run in paragraph.runs:
            set_run_font(run, "Times New Roman", 10)

doc.core_properties.title = "Báo cáo Lập trình mạng DiTuVippro"
doc.core_properties.author = "Đặng Công Tùng; Huỳnh Diệp"
doc.save(OUTPUT)
print(OUTPUT)
