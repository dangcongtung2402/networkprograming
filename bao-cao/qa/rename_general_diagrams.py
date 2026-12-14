from pathlib import Path
import os

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.shared import Cm, Pt


DOCX = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx")
TMP = DOCX.with_name(DOCX.stem + "_tmp.docx")


def set_run_font(run, size=13, bold=None, italic=None):
    run.font.name = "Times New Roman"
    rpr = run._element.get_or_add_rPr()
    rpr.rFonts.set(qn("w:ascii"), "Times New Roman")
    rpr.rFonts.set(qn("w:hAnsi"), "Times New Roman")
    rpr.rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic


def find_exact(doc, text):
    for paragraph in doc.paragraphs:
        if paragraph.text.strip() == text:
            return paragraph
    raise KeyError(text)


def set_text(paragraph, text, *, size=13, bold=None, italic=None,
             align=WD_ALIGN_PARAGRAPH.JUSTIFY, first_line=True):
    paragraph.clear()
    run = paragraph.add_run(text)
    set_run_font(run, size=size, bold=bold, italic=italic)
    paragraph.alignment = align
    fmt = paragraph.paragraph_format
    fmt.line_spacing = 1.15
    fmt.space_after = Pt(3)
    fmt.first_line_indent = Cm(1 if first_line else 0)


def replace_caption_suffix(doc, prefix, new_suffix):
    paragraph = next(p for p in doc.paragraphs if p.text.strip().startswith(prefix))
    runs = list(paragraph.runs)
    boundary = next(i for i, run in enumerate(runs) if run.text == ". ")
    for run in runs[boundary + 1:]:
        paragraph._p.remove(run._r)
    run = paragraph.add_run(new_suffix)
    set_run_font(run, size=13, bold=True, italic=True)
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.space_before = Pt(3)
    paragraph.paragraph_format.space_after = Pt(6)


doc = Document(DOCX)

set_text(
    find_exact(doc, "2.5. Phân tích luồng chức năng mạng"),
    "2.5. Sơ đồ tổng quát và phân tích luồng chức năng mạng",
    size=14, bold=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False,
)
set_text(
    find_exact(doc, "2.5.1. Mô hình chức năng tổng quát"),
    "2.5.1. Sơ đồ tổng quát của hệ thống mạng",
    size=13, bold=True, italic=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False,
)
set_text(
    find_exact(doc, "Hai mô hình dưới đây mô tả các nhóm chức năng dưới góc nhìn lập trình mạng: nhiều Client duy trì kết nối TCP tới Server, gửi gói yêu cầu có requestId, nhận phản hồi tương ứng và tiếp nhận các sự kiện do Server chủ động đẩy. Mô hình thứ nhất tập trung vào tài khoản, bạn bè và bảng tin; mô hình thứ hai thể hiện nhắn tin và gọi thoại giữa nhiều Client."),
    "Hai sơ đồ tổng quát dưới đây mô tả hệ thống dưới góc nhìn lập trình mạng. Nhiều Client duy trì kết nối TCP tới Server, gửi gói yêu cầu có requestId, nhận phản hồi tương ứng và tiếp nhận các sự kiện do Server chủ động đẩy. Sơ đồ thứ nhất thể hiện toàn bộ đường truyền từ các Client qua TCP Socket tới Server, MySQL và File System; sơ đồ thứ hai làm rõ luồng nhắn tin và gọi thoại giữa nhiều Client.",
)

replace_caption_suffix(doc, "Hình 12.", "Sơ đồ tổng quát hệ thống mạng: Client, Server và tầng lưu trữ")
replace_caption_suffix(doc, "Hình 13.", "Sơ đồ tổng quát giao tiếp nhắn tin và gọi thoại giữa nhiều Client")

set_text(
    find_exact(doc, "Chương này đã mô hình hóa hệ thống theo kiến trúc Client–Server với tô pô hình sao; thiết kế giao thức tầng ứng dụng bằng gói JSON, ký tự xuống dòng, requestId và sự kiện đẩy; đồng thời trình bày các luồng chức năng, thuật toán Server/Client, biểu đồ hoạt động, tuần tự, trạng thái, lớp, cơ sở dữ liệu và cơ chế truyền thoại. Chương III trình bày quá trình cài đặt và kết quả kiểm thử."),
    "Chương này đã trình bày sơ đồ tổng quát của hệ thống mạng theo kiến trúc Client–Server với tô pô hình sao; thiết kế giao thức tầng ứng dụng bằng gói JSON, ký tự xuống dòng, requestId và sự kiện đẩy; đồng thời mô tả các luồng chức năng, thuật toán Server/Client, biểu đồ hoạt động, tuần tự, trạng thái, lớp, cơ sở dữ liệu và cơ chế truyền thoại. Chương III trình bày quá trình cài đặt và kết quả kiểm thử.",
)

doc.save(TMP)
os.replace(TMP, DOCX)
print(DOCX)
