from copy import deepcopy
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor


SRC = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_BangDenTrang.docx")
OUT = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx")
DIAG1 = Path(r"E:\LTMDITU\bao-cao\diagrams\function_overview_feed.png")
DIAG2 = Path(r"E:\LTMDITU\bao-cao\diagrams\function_overview_chat_call.png")
DIAG25 = Path(r"E:\LTMDITU\bao-cao\diagrams\call_1to1_3200.png")
DIAG26 = Path(r"E:\LTMDITU\bao-cao\diagrams\group_call_3200.png")
DIAG33 = Path(r"E:\LTMDITU\bao-cao\diagrams\audio_frame_flow_3200.png")
DIAG34 = Path(r"E:\LTMDITU\bao-cao\diagrams\group_pcm_mixer_3200.png")


def set_run_font(run, size=13, bold=None, italic=None):
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic


def set_paragraph_text(paragraph, text, *, size=13, bold=None, italic=None,
                       align=WD_ALIGN_PARAGRAPH.JUSTIFY, first_line=True):
    paragraph.clear()
    run = paragraph.add_run(text)
    set_run_font(run, size=size, bold=bold, italic=italic)
    paragraph.alignment = align
    fmt = paragraph.paragraph_format
    fmt.space_after = Pt(3)
    fmt.line_spacing = 1.15
    if first_line:
        fmt.first_line_indent = Cm(1)
    else:
        fmt.first_line_indent = Cm(0)
    return paragraph


def find_paragraph(doc, exact):
    for p in doc.paragraphs:
        if p.text.strip() == exact:
            return p
    raise KeyError(exact)


def replace_exact(doc, old, new, **kwargs):
    p = find_paragraph(doc, old)
    set_paragraph_text(p, new, **kwargs)
    return p


def replace_caption_suffix(doc, prefix, new_suffix):
    paragraph = next(p for p in doc.paragraphs if p.text.strip().startswith(prefix))
    runs = list(paragraph.runs)
    boundary = None
    for i, run in enumerate(runs):
        if run.text == ". ":
            boundary = i
            break
    if boundary is None:
        raise RuntimeError(f"Cannot find caption boundary: {paragraph.text}")
    for run in runs[boundary + 1:]:
        paragraph._p.remove(run._r)
    r = paragraph.add_run(new_suffix)
    set_run_font(r, size=13, bold=True, italic=True)
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.keep_with_next = False
    paragraph.paragraph_format.space_before = Pt(3)
    paragraph.paragraph_format.space_after = Pt(6)
    return paragraph


def replace_image_before_caption(doc, caption_prefix, image_path, width_cm=15.8):
    caption = next(p for p in doc.paragraphs if p.text.strip().startswith(caption_prefix))
    previous = caption._p.getprevious()
    if previous is None or previous.tag != qn("w:p"):
        raise RuntimeError(f"No image paragraph before {caption_prefix}")
    for child in list(previous):
        if child.tag != qn("w:pPr"):
            previous.remove(child)
    from docx.text.paragraph import Paragraph
    image_p = Paragraph(previous, caption._parent)
    image_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    image_p.paragraph_format.keep_with_next = True
    image_p.paragraph_format.space_before = Pt(3)
    image_p.paragraph_format.space_after = Pt(0)
    image_p.add_run().add_picture(str(image_path), width=Cm(width_cm))


def set_cell_text(cell, text, bold=False, align=WD_ALIGN_PARAGRAPH.LEFT):
    cell.text = ""
    p = cell.paragraphs[0]
    p.alignment = align
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    r = p.add_run(text)
    set_run_font(r, size=13, bold=bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def set_cell_margins(cell, top=80, start=90, bottom=80, end=90):
    tc = cell._tc
    tcPr = tc.get_or_add_tcPr()
    tcMar = tcPr.first_child_found_in("w:tcMar")
    if tcMar is None:
        tcMar = OxmlElement("w:tcMar")
        tcPr.append(tcMar)
    for m, v in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tcMar.find(qn(f"w:{m}"))
        if node is None:
            node = OxmlElement(f"w:{m}")
            tcMar.append(node)
        node.set(qn("w:w"), str(v))
        node.set(qn("w:type"), "dxa")


def set_table_borders_black(table, size="4"):
    tblPr = table._tbl.tblPr
    borders = tblPr.first_child_found_in("w:tblBorders")
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tblPr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = qn(f"w:{edge}")
        el = borders.find(tag)
        if el is None:
            el = OxmlElement(f"w:{edge}")
            borders.append(el)
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), size)
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "000000")
    for row in table.rows:
        for cell in row.cells:
            tcPr = cell._tc.get_or_add_tcPr()
            shd = tcPr.find(qn("w:shd"))
            if shd is None:
                shd = OxmlElement("w:shd")
                tcPr.append(shd)
            shd.set(qn("w:fill"), "FFFFFF")
            set_cell_margins(cell)


def keep_table_together(table):
    """Giữ các bảng ngắn trên cùng một trang và không tách một hàng qua trang."""
    total = len(table.rows)
    for ri, row in enumerate(table.rows):
        trPr = row._tr.get_or_add_trPr()
        cant_split = trPr.find(qn("w:cantSplit"))
        if cant_split is None:
            trPr.append(OxmlElement("w:cantSplit"))
        for cell in row.cells:
            for p in cell.paragraphs:
                p.paragraph_format.keep_together = True
                p.paragraph_format.keep_with_next = ri < total - 1


def remove_body_range(doc, start_text, end_text):
    start_p = find_paragraph(doc, start_text)
    end_p = find_paragraph(doc, end_text)
    body = doc._element.body
    children = list(body)
    start_i = children.index(start_p._p)
    end_i = children.index(end_p._p)
    for el in children[start_i:end_i]:
        body.remove(el)


doc = Document(SRC)

# Bổ sung phạm vi triển khai, tránh tạo cảm giác UDP đã được cài đặt.
opening = find_paragraph(doc, "Đề tài “Sử dụng giao thức TCP/UDP và mô hình Client–Server để xây dựng ứng dụng mạng xã hội chia sẻ hình ảnh, nhắn tin và gọi thoại trực tuyến DiTuVippro” xây dựng một hệ thống mạng xã hội thu nhỏ, lấy cảm hứng từ giao diện của Instagram và Facebook Messenger. Hệ thống gồm một máy chủ Java TCP Server và nhiều máy trạm JavaFX. Toàn bộ liên lạc giữa các máy được xây dựng trực tiếp trên Socket của Java, không dùng framework web hay thư viện nhắn tin có sẵn, nhằm làm rõ các nguyên lý của lập trình mạng đã học.")
set_paragraph_text(opening,
    "Đề tài “Sử dụng giao thức TCP/UDP và mô hình Client–Server để xây dựng ứng dụng mạng xã hội chia sẻ hình ảnh, nhắn tin và gọi thoại trực tuyến DiTuVippro” xây dựng một hệ thống mạng xã hội thu nhỏ, lấy cảm hứng từ giao diện của Instagram và Facebook Messenger. Hệ thống gồm một máy chủ Java TCP Server và nhiều máy trạm JavaFX. Toàn bộ liên lạc giữa các máy được xây dựng trực tiếp trên Socket của Java, không dùng framework web hay thư viện nhắn tin có sẵn, nhằm làm rõ các nguyên lý của lập trình mạng đã học. Trong phiên bản hiện tại, TCP là giao thức được triển khai; UDP được phân tích về mặt lý thuyết và đề xuất cho hướng nâng cấp truyền thoại thời gian thực.")

# Sửa thông số âm thanh theo đúng AudioCallEngine/GroupAudioCallEngine trong mã nguồn.
audio_replacements = {
    "Cuộc gọi thoại dùng Java Sound API: TargetDataLine thu âm từ micro, SourceDataLine phát ra loa. Định dạng âm thanh thống nhất là Linear PCM 16-bit, 16 kHz, mono, có dấu, little-endian; mỗi khung 640 byte tương ứng 20 ms tiếng nói.":
        "Cuộc gọi thoại dùng Java Sound API: TargetDataLine thu âm từ micro, SourceDataLine phát ra loa. Định dạng âm thanh thống nhất là Linear PCM 16-bit, 16 kHz, mono, có dấu, little-endian; mỗi khung 3.200 byte tương ứng khoảng 100 ms tiếng nói.",
    "Server chỉ làm nhiệm vụ báo hiệu và chuyển tiếp: mọi khung CALL_AUDIO_FRAME nhận từ một máy được chuyển ngay sang máy còn lại, mỗi khung ứng với 20 ms tiếng nói.":
        "Server thực hiện báo hiệu và chuyển tiếp: mỗi khung CALL_AUDIO_FRAME nhận từ một máy được định tuyến ngay sang máy còn lại; theo cấu hình hiện tại, một khung 3.200 byte tương ứng khoảng 100 ms âm thanh PCM.",
    "byte[] mix(List<byte[]> frames) {              // mỗi khung 640 byte = 320 mẫu":
        "byte[] mix(List<byte[]> frames) {              // mỗi khung 3.200 byte = 1.600 mẫu",
}
for old, new in audio_replacements.items():
    replace_exact(doc, old, new)

# Thay phần Use Case bằng phân tích luồng chức năng mạng.
replace_exact(doc, "2.5. Phân tích chức năng bằng UML", "2.5. Phân tích luồng chức năng mạng", size=14, bold=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)
replace_exact(doc, "2.5.1. Biểu đồ use case", "2.5.1. Mô hình chức năng tổng quát", size=13, bold=True, italic=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)
replace_exact(doc,
    "Tác nhân chính là Người dùng; Chủ nhóm (OWNER) kế thừa Người dùng và có thêm quyền xóa thành viên. Các use case được chia thành hai biểu đồ.",
    "Hai mô hình dưới đây mô tả các nhóm chức năng dưới góc nhìn lập trình mạng: nhiều Client duy trì kết nối TCP tới Server, gửi gói yêu cầu có requestId, nhận phản hồi tương ứng và tiếp nhận các sự kiện do Server chủ động đẩy. Mô hình thứ nhất tập trung vào tài khoản, bạn bè và bảng tin; mô hình thứ hai thể hiện nhắn tin và gọi thoại giữa nhiều Client.")
replace_caption_suffix(doc, "Hình 12.", "Mô hình chức năng mạng: tài khoản, bạn bè và bảng tin")
replace_caption_suffix(doc, "Hình 13.", "Mô hình chức năng mạng: nhắn tin và gọi thoại")
replace_image_before_caption(doc, "Hình 12.", DIAG1)
replace_image_before_caption(doc, "Hình 13.", DIAG2)
replace_image_before_caption(doc, "Hình 25.", DIAG25, width_cm=15.2)
replace_image_before_caption(doc, "Hình 26.", DIAG26, width_cm=15.2)
replace_image_before_caption(doc, "Hình 33.", DIAG33, width_cm=15.2)
replace_image_before_caption(doc, "Hình 34.", DIAG34, width_cm=5.8)
replace_exact(doc, "2.5.2. Đặc tả use case", "2.5.2. Đặc tả luồng xử lý Client–Server", size=13, bold=True, italic=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)

caption_map = {
    "Bảng 11.": "Đặc tả luồng đăng nhập",
    "Bảng 12.": "Đặc tả luồng đăng bài kèm ảnh",
    "Bảng 13.": "Đặc tả luồng nhắn tin",
    "Bảng 14.": "Đặc tả luồng gọi thoại 1-1",
    "Bảng 15.": "Đặc tả luồng quản lý nhóm (xóa thành viên)",
}
for prefix, suffix in caption_map.items():
    replace_caption_suffix(doc, prefix, suffix)

flow_tables = [
    [
        ("Mục", "Nội dung"),
        ("Thành phần tham gia", "Client người dùng, ClientHandler, AuthService, UserDAO và OnlineUserManager"),
        ("Gói tin yêu cầu", "LOGIN: username, mật khẩu và requestId; Client đã cấu hình đúng IP/Port của Server"),
        ("Xử lý tại Server", "Kiểm tra tài khoản và mã băm BCrypt; gắn authenticatedUserId cho socket; cập nhật trạng thái ONLINE và đăng ký phiên trong OnlineUserManager"),
        ("Phản hồi / sự kiện đẩy", "Trả LOGIN_SUCCESS cùng requestId; phát USER_ONLINE tới các Client bạn bè. Nếu thông tin sai, trả LOGIN_FAILED (INVALID_CREDENTIALS)"),
        ("Kết quả", "Phiên đăng nhập được gắn với kết nối TCP; các Client liên quan nhận trạng thái trực tuyến"),
    ],
    [
        ("Mục", "Nội dung"),
        ("Thành phần tham gia", "Client đã đăng nhập, ClientHandler, PostService, PostDAO và File System"),
        ("Gói tin yêu cầu", "CREATE_POST: nội dung, ảnh PNG/JPG mã hóa Base64 và requestId"),
        ("Xử lý tại Server", "Giải mã và kiểm tra ảnh không vượt quá 10 MB; ghi tệp vào server-data/posts/; thêm bản ghi posts"),
        ("Phản hồi / sự kiện đẩy", "Trả kết quả tạo bài theo requestId; khi dữ liệu không hợp lệ, trả mã lỗi để Client hiển thị thông báo"),
        ("Kết quả", "Bài viết được lưu và xuất hiện trong dữ liệu bảng tin của tác giả và bạn bè"),
    ],
    [
        ("Mục", "Nội dung"),
        ("Thành phần tham gia", "Client người gửi, Client người nhận, ClientHandler, MessageService, MessageDAO và OnlineUserManager"),
        ("Gói tin yêu cầu", "SEND_MESSAGE: conversationId, nội dung hoặc tệp/voice, requestId"),
        ("Xử lý tại Server", "Lưu tệp nếu có; thêm messages; cập nhật last_message_id; xác định các thành viên của hội thoại"),
        ("Phản hồi / sự kiện đẩy", "Trả xác nhận cho người gửi; đẩy NEW_MESSAGE tới từng thành viên đang online. Khi nhận MESSAGE_SEEN, cập nhật conversation_reads và báo lại người gửi"),
        ("Kết quả", "Tin nhắn được lưu bền vững; Client offline nhận dữ liệu và số chưa đọc khi kết nối lại"),
    ],
    [
        ("Mục", "Nội dung"),
        ("Thành phần tham gia", "Client người gọi, Client người nhận, ClientHandler, CallService và OnlineUserManager"),
        ("Gói tin yêu cầu", "CALL_REQUEST, CALL_ACCEPT/CALL_REJECT, CALL_AUDIO_FRAME và CALL_END"),
        ("Xử lý tại Server", "Kiểm tra quan hệ bạn bè và trạng thái online; lưu trạng thái cuộc gọi; định tuyến các khung PCM 3.200 byte giữa hai kết nối TCP"),
        ("Phản hồi / sự kiện đẩy", "Đẩy CALL_INCOMING, trạng thái CONNECTED/REJECTED/MISSED và các khung CALL_AUDIO_FRAME tới Client đích"),
        ("Kết quả", "Cuộc gọi kết thúc an toàn; lịch sử, trạng thái và thời lượng được lưu trong bảng calls"),
    ],
    [
        ("Mục", "Nội dung"),
        ("Thành phần tham gia", "Client chủ nhóm, Client thành viên, ClientHandler và MessageService/MessageDAO"),
        ("Gói tin yêu cầu", "REMOVE_GROUP_MEMBER: conversationId, userId thành viên và requestId"),
        ("Xử lý tại Server", "Xác thực người gửi có vai trò OWNER; xóa bản ghi conversation_members khi hợp lệ"),
        ("Phản hồi / sự kiện đẩy", "Trả kết quả cho chủ nhóm; đẩy GROUP_MEMBER_REMOVED tới Client bị xóa và các thành viên liên quan. Nếu không đủ quyền, trả lỗi"),
        ("Kết quả", "Danh sách thành viên được đồng bộ; Client bị xóa ngừng nhận sự kiện của nhóm"),
    ],
]
for table, rows in zip(doc.tables[11:16], flow_tables):
    while len(table.rows) > len(rows):
        table._tbl.remove(table.rows[-1]._tr)
    while len(table.rows) < len(rows):
        table.add_row()
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for ri, row_data in enumerate(rows):
        for ci, text in enumerate(row_data):
            set_cell_text(table.cell(ri, ci), text, bold=(ri == 0), align=WD_ALIGN_PARAGRAPH.CENTER if ri == 0 else WD_ALIGN_PARAGRAPH.LEFT)
    set_table_borders_black(table)
    keep_table_together(table)

# Sửa thông số trong bảng thiết kế âm thanh.
for row in doc.tables[17].rows:
    if row.cells[0].text.strip() == "Kích thước khung":
        set_cell_text(row.cells[1], "3.200 byte ≈ 100 ms (1.600 mẫu)")
keep_table_together(doc.tables[17])

# Bỏ toàn bộ phần ảnh giao diện để trống; báo cáo tập trung vào tương tác Client–Server.
remove_body_range(doc, "3.4. Giao diện chương trình", "3.5. Kiểm thử")
replace_exact(doc, "3.5. Kiểm thử", "3.4. Kiểm thử", size=14, bold=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)
replace_exact(doc, "3.5.1. Kiểm thử tích hợp trên mạng LAN (3 máy)", "3.4.1. Kiểm thử tích hợp trên mạng LAN (3 máy)", size=13, bold=True, italic=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)
replace_exact(doc, "3.5.2. Kiểm thử tự động", "3.4.2. Kiểm thử tự động", size=13, bold=True, italic=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)
replace_exact(doc, "3.5.3. Đánh giá kết quả đạt được", "3.4.3. Đánh giá kết quả đạt được", size=13, bold=True, italic=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)
replace_exact(doc, "3.6. Kết chương 3", "3.5. Kết chương 3", size=14, bold=True, align=WD_ALIGN_PARAGRAPH.LEFT, first_line=False)

# Kết chương II theo đúng nội dung đã thay.
replace_exact(doc,
    "Chương này đã mô hình hóa hệ thống theo kiến trúc Client–Server tô pô hình sao, thiết kế giao thức tầng ứng dụng (gói JSON, tách gói bằng ký tự xuống dòng, ghép requestId, gói đẩy), trình bày thuật toán Server/Client theo giáo trình, các biểu đồ use case, hoạt động, tuần tự, trạng thái, lớp, cơ sở dữ liệu và thiết kế truyền thoại. Chương III trình bày cài đặt và kết quả kiểm thử.",
    "Chương này đã mô hình hóa hệ thống theo kiến trúc Client–Server với tô pô hình sao; thiết kế giao thức tầng ứng dụng bằng gói JSON, ký tự xuống dòng, requestId và sự kiện đẩy; đồng thời trình bày các luồng chức năng, thuật toán Server/Client, biểu đồ hoạt động, tuần tự, trạng thái, lớp, cơ sở dữ liệu và cơ chế truyền thoại. Chương III trình bày quá trình cài đặt và kết quả kiểm thử.")

# Hướng dẫn thao tác không phụ thuộc ảnh giao diện.
replace_caption_suffix(doc, "Bảng 21.", "Hướng dẫn thao tác chức năng")
if doc.tables[21].rows:
    set_cell_text(doc.tables[21].cell(0, 0), "Chức năng", bold=True, align=WD_ALIGN_PARAGRAPH.CENTER)

# Tài liệu VKU ghi rõ lưu hành nội bộ; bổ sung hai RFC người dùng đã cung cấp.
ref1 = next(p for p in doc.paragraphs if p.text.strip().startswith("[1]"))
set_paragraph_text(ref1, "[1] H. C. Pháp, Giáo trình Lập trình mạng TCP Socket, Trường Đại học Công nghệ Thông tin và Truyền thông Việt – Hàn, 2021 (tài liệu lưu hành nội bộ).", first_line=False)
ref3 = next(p for p in doc.paragraphs if p.text.strip().startswith("[3]"))
set_paragraph_text(ref3, "[3] Trường Đại học Công nghệ Thông tin và Truyền thông Việt – Hàn, Đề cương chi tiết học phần Lập trình mạng, 2022 (tài liệu lưu hành nội bộ).", first_line=False)
ref14 = next(p for p in doc.paragraphs if p.text.strip().startswith("[14]"))
for text in (
    "[15] J. Postel và J. Reynolds, RFC 959 – File Transfer Protocol, IETF, 1985, https://www.rfc-editor.org/rfc/rfc959, truy cập ngày 13/11/2026.",
    "[16] R. Fielding và cộng sự, RFC 2616 – Hypertext Transfer Protocol — HTTP/1.1, IETF, 1999, https://www.rfc-editor.org/rfc/rfc2616, truy cập ngày 13/11/2026 (tài liệu lịch sử, đã được thay thế).",
):
    new_p = deepcopy(ref14._p)
    ref14._p.addnext(new_p)
    from docx.text.paragraph import Paragraph
    ref14 = Paragraph(new_p, ref14._parent)
    set_paragraph_text(ref14, text, first_line=False)

# Chuẩn hóa toàn bộ bảng: nền trắng, đường viền đen mảnh, không màu xanh.
for table in doc.tables:
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = True
    set_table_borders_black(table, size="4")  # 0,5 pt
    for ri, row in enumerate(table.rows):
        row._tr.get_or_add_trPr()
        for cell in row.cells:
            for p in cell.paragraphs:
                p.paragraph_format.space_before = Pt(0)
                p.paragraph_format.space_after = Pt(0)
                p.paragraph_format.line_spacing = 1.0
                for r in p.runs:
                    set_run_font(r, size=13)
                    r.font.color.rgb = RGBColor(0, 0, 0)

# Bìa 1 và bìa 2 đều không dùng khung trang; giữ logo VKU ở cả hai trang.
for section in doc.sections:
    page_borders = section._sectPr.find(qn("w:pgBorders"))
    if page_borders is not None:
        section._sectPr.remove(page_borders)

# Giữ tiêu đề kết chương cùng đoạn theo sau để tránh trang chỉ có vài dòng.
for text in ("1.7. Kết chương 1", "2.9. Kết chương 2", "3.5. Kết chương 3"):
    try:
        p = find_paragraph(doc, text)
        p.paragraph_format.keep_with_next = True
        nxt = p._p.getnext()
        if nxt is not None and nxt.tag == qn("w:p"):
            nxt_p = __import__("docx.text.paragraph", fromlist=["Paragraph"]).Paragraph(nxt, p._parent)
            nxt_p.paragraph_format.keep_together = True
    except KeyError:
        pass

# Đồng bộ font mặc định và style tiêu đề; giữ cỡ chữ nội dung 13.
for style_name in ("Normal", "Body Text"):
    if style_name in doc.styles:
        st = doc.styles[style_name]
        st.font.name = "Times New Roman"
        st._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
        st.font.size = Pt(13)

doc.core_properties.title = "Báo cáo đồ án Lập trình mạng – DiTuVippro"
doc.core_properties.author = "Đặng Công Tùng"
doc.core_properties.subject = "TCP/IP, Client–Server, Java Socket, JavaFX"
doc.save(OUT)
print(OUT)
