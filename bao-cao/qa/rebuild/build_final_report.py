from pathlib import Path
import json
import re

from docx import Document
from docx.enum.style import WD_STYLE_TYPE
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH as ALIGN
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor
from PIL import Image

ROOT = Path(r"E:\LTMDITU")
REPORT_DIR = ROOT / "bao-cao"
DIAGRAM_DIR = REPORT_DIR / "so-do"
ASSET_DIR = REPORT_DIR / "assets"
QA = Path(r"C:\Users\ADMIN\.codex\visualizations\2026\11\03\01a19f03-9f23-7662-a1c1-551a251ea1c2\qa")
REV = QA / "revision"
OUT = REPORT_DIR / "Báo cáo Lập trình mạng - Bản hoàn thiện.docx"
WORK = Path(__file__).resolve().parent
MANIFEST = WORK / "final-manifest.json"
TEMPLATE = REPORT_DIR / "Báo cáo Lập trình mạng - Đặng Công Tùng - 24IT300.docx"


def oxml(tag, **attrs):
    node = OxmlElement(tag)
    for key, value in attrs.items():
        node.set(qn(key), str(value))
    return node


def set_font(target, size=13, bold=False, italic=False, color="000000"):
    target.font.name = "Times New Roman"
    target.font.size = Pt(size)
    target.font.bold = bold
    target.font.italic = italic
    target.font.color.rgb = RGBColor.from_string(color)
    rpr = target.element.get_or_add_rPr()
    fonts = rpr.find(qn("w:rFonts"))
    if fonts is None:
        fonts = oxml("w:rFonts")
        rpr.append(fonts)
    for key in list(fonts.attrib):
        if "theme" in key.lower():
            del fonts.attrib[key]
    for key in ("ascii", "hAnsi", "eastAsia", "cs"):
        fonts.set(qn("w:" + key), "Times New Roman")
    lang = rpr.find(qn("w:lang"))
    if lang is None:
        lang = oxml("w:lang")
        rpr.append(lang)
    lang.set(qn("w:val"), "vi-VN")


def ensure_style(doc, name, size=13, bold=False, italic=False, alignment=None,
                 first_indent=0, left_indent=0, before=0, after=6,
                 line_spacing=1.4, keep_with_next=False):
    if name not in doc.styles:
        doc.styles.add_style(name, WD_STYLE_TYPE.PARAGRAPH)
    style = doc.styles[name]
    set_font(style, size=size, bold=bold, italic=italic)
    fmt = style.paragraph_format
    fmt.first_line_indent = Cm(first_indent)
    fmt.left_indent = Cm(left_indent)
    fmt.right_indent = Cm(0)
    fmt.space_before = Pt(before)
    fmt.space_after = Pt(after)
    fmt.line_spacing = line_spacing
    fmt.keep_together = True
    fmt.keep_with_next = keep_with_next
    fmt.widow_control = True
    if alignment is not None:
        fmt.alignment = alignment
    return style


def add_no_numbering(paragraph):
    ppr = paragraph._p.get_or_add_pPr()
    numpr = oxml("w:numPr")
    numpr.append(oxml("w:numId", **{"w:val": 0}))
    ppr.append(numpr)


def parse_table_blocks():
    table_map = {}
    for chapter in (1, 2, 3):
        source = (QA / f"c{chapter}.txt").read_text(encoding="utf-8-sig")
        for block in source.split("\n===\n"):
            lines = block.splitlines()
            headings = [line for line in lines if line.startswith("## ")]
            if not headings:
                continue
            key = headings[0].split(" ")[1].rstrip(".")
            for index, line in enumerate(lines):
                if not line.startswith("@"):
                    continue
                rows = []
                for row in lines[index + 1:]:
                    if row == "|":
                        break
                    rows.append(row.split("|"))
                table_map[key] = (line[1:], rows)
    table_map["new-post"] = (
        "Đặc tả ca sử dụng chia sẻ ảnh",
        [
            ["Thành phần", "Nội dung"],
            ["Tác nhân", "Người đăng và người xem có quyền truy cập."],
            ["Điều kiện đầu", "Người đăng đã đăng nhập; tệp ảnh đọc được tại máy gửi."],
            ["Luồng chính", "Chọn ảnh; gửi CREATE_POST; lưu tệp và bài; tải bảng tin; lấy ảnh theo postId."],
            ["Nhánh lỗi", "Tệp vượt giới hạn, ảnh không tồn tại hoặc người xem không có quyền thì server trả lỗi."],
            ["Kết quả", "Bản ghi bài trỏ tới tệp trên server; client có quyền nhận lại đúng dữ liệu ảnh."],
        ],
    )
    table_map["new-chat"] = (
        "Đặc tả ca sử dụng gửi tin nhắn",
        [
            ["Thành phần", "Nội dung"],
            ["Tác nhân", "Người gửi và các thành viên khác trong hội thoại."],
            ["Điều kiện đầu", "Phiên gửi đã xác thực và người gửi thuộc hội thoại hợp lệ."],
            ["Luồng chính", "Gửi SEND_MESSAGE; kiểm tra thành viên; ghi tin; trả bản ghi cho bên gửi."],
            ["Người nhận trực tuyến", "Server phát NEW_MESSAGE tới socket của các thành viên đang online."],
            ["Người nhận ngoại tuyến", "Tin được lưu và xuất hiện khi client gọi GET_MESSAGES trong phiên sau."],
            ["Nhánh lỗi", "Người gửi không thuộc hội thoại hoặc dữ liệu tệp không hợp lệ thì server trả lỗi."],
        ],
    )
    table_map["2.1"] = (
        "Chức năng và cơ chế lập trình mạng được sử dụng",
        [
            ["Chức năng", "Cơ chế lập trình mạng", "Thành phần chính"],
            ["Đăng ký, đăng nhập", "Yêu cầu - phản hồi trên TCP; requestId ghép đúng kết quả.", "NetworkClient, ClientHandler, AuthService"],
            ["Bảng tin và ảnh", "Packet JSON; ảnh mã hóa Base64; server lưu tệp và trả theo postId.", "FeedController, PostService, FileService"],
            ["Bạn bè và trạng thái online", "Server định tuyến sự kiện đẩy theo userId đang trực tuyến.", "FriendService, OnlineUserManager"],
            ["Nhắn tin trực tiếp và nhóm", "TCP hai chiều; server lưu tin rồi phát NEW_MESSAGE tới các socket đích.", "ChatService, MessageDAO"],
            ["Gọi thoại", "Báo hiệu và khung PCM Base64 truyền qua TCP trong phiên hiện tại.", "AudioCallEngine, GroupCallPacketRouter"],
            ["Kiểm tra kết nối", "PING/PONG xác nhận server đã đọc và xử lý bản tin tầng ứng dụng.", "NetworkClient, ClientHandler"],
        ],
    )
    table_map["network-commands-core"] = (
        "Nhóm lệnh yêu cầu-phản hồi chính",
        [
            ["Mã lệnh", "Chiều truyền", "Dữ liệu chính", "Phản hồi hoặc sự kiện"],
            ["PING", "Client → Server", "requestId", "PONG cùng requestId"],
            ["REGISTER / LOGIN", "Client → Server", "Tên đăng nhập, mật khẩu, họ tên", "REGISTER hoặc LOGIN_SUCCESS / LOGIN_FAILED"],
            ["CREATE_POST", "Client → Server", "Nội dung, ảnh Base64", "CREATE_POST; dữ liệu bài viết"],
            ["GET_FEED / GET_POST_IMAGE", "Client → Server", "Tham số bảng tin hoặc postId", "Danh sách bài viết hoặc ảnh Base64"],
        ],
    )
    table_map["network-commands-realtime"] = (
        "Nhóm lệnh tương tác thời gian thực và đa phương tiện",
        [
            ["Mã lệnh", "Chiều truyền", "Dữ liệu chính", "Phản hồi hoặc sự kiện"],
            ["LIKE_POST", "Client → Server", "postId", "LIKE_POST; trạng thái và số lượt thích"],
            ["SEND_MESSAGE / MESSAGE_SEEN", "Client → Server", "Hội thoại, nội dung, tệp hoặc conversationId", "NEW_MESSAGE hoặc MESSAGE_SEEN tới thành viên"],
            ["CALL_REQUEST / CALL_AUDIO_FRAME", "Hai chiều qua Server", "Người nhận, callId, PCM Base64", "CALL_INCOMING hoặc khung âm thanh được chuyển tiếp"],
        ],
    )
    return table_map


def remove_inline_citations(text):
    """Bỏ ký hiệu [1], [1, tr. 2-3] trong thân bài; danh mục tài liệu giữ số."""
    text = text.replace("trích từ giáo trình [1]", "trích từ Giáo trình Lập trình mạng")
    return re.sub(r"(?:\s*\[\s*\d+(?:\s*[,;:-]\s*[^\]]*)?\s*\])+", "", text)


def build_sources():
    intro = (REV / "intro.txt").read_text(encoding="utf-8-sig")
    intro = intro.replace("# PHẦN MỞ ĐẦU", "# MỞ ĐẦU")
    intro = intro.replace("^Bối cảnh", "## 1. Giới thiệu")
    intro = intro.replace("^Mục tiêu", "## 2. Mục tiêu và nhiệm vụ")
    intro = intro.replace("^Phạm vi", "## 3. Đối tượng và phạm vi")
    intro = intro.replace("^Tiêu chí đánh giá", "## 4. Phương pháp kiểm tra")
    intro += (
        "\n## 5. Bố cục báo cáo\n"
        "Báo cáo gồm ba chương và phần kết luận. Chương 1 trình bày lập trình mạng, mô hình ngang hàng, Client-Server, TCP, UDP và công nghệ. "
        "Chương 2 phân tích bài toán theo thứ tự kiến trúc mạng tổng quát, vòng đời TCP Client-Server, giao thức ứng dụng, luồng hoạt động, trình tự tương tác, trạng thái và cơ sở dữ liệu. "
        "Chương 3 mô tả cài đặt, cách sử dụng, kiểm thử và kết quả. Phần cuối tổng hợp kết luận, hạn chế và hướng phát triển.\n"
    )

    ch1 = """# CHƯƠNG I. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ
## 1.1. Giới thiệu về lập trình mạng
### 1.1.1. Khái niệm
Lập trình mạng là quá trình xây dựng các chương trình có thể trao đổi dữ liệu qua hạ tầng mạng. Các tiến trình chạy trên những máy khác nhau không dùng chung bộ nhớ; chúng phối hợp bằng cách gửi và nhận thông điệp theo một giao thức đã thống nhất. Ứng dụng DiTuVippro thuộc nhóm ứng dụng mạng phân tán vì giao diện người dùng, xử lý nghiệp vụ và dữ liệu được đặt ở các tiến trình khác nhau. [1] [2]
### 1.1.2. Socket và điểm cuối truyền thông
Socket là giao diện giữa chương trình tầng ứng dụng với giao thức tầng vận chuyển. Chương trình ghi dữ liệu vào socket để gửi và đọc dữ liệu từ socket để nhận. Một điểm cuối được xác định bằng địa chỉ IP và số cổng; một kết nối TCP được phân biệt bởi địa chỉ và cổng ở cả hai đầu. [1] [9]
!mo-hinh-socket-tcp-ip|Vị trí của Socket trong mô hình TCP/IP, trích từ giáo trình [1]
Hình minh họa cho thấy chương trình không thao tác trực tiếp với Ethernet hay IP. Mã Java làm việc với Socket; hệ điều hành và bộ giao thức TCP/IP đảm nhiệm các tầng truyền thông phía dưới.
## 1.2. Các mô hình trong lập trình mạng
### 1.2.1. Mô hình ngang hàng
^Giới thiệu
Trong mô hình ngang hàng, mỗi nút có thể vừa yêu cầu vừa cung cấp tài nguyên. Dữ liệu và trách nhiệm phục vụ được phân tán giữa các nút thay vì đặt hoàn toàn tại một máy chủ trung tâm.
^Nguyên lý hoạt động
Một nút phải tìm được nút đang giữ tài nguyên, thiết lập kênh trao đổi và xử lý trường hợp nút đó rời mạng. Mô hình tận dụng tài nguyên phân tán nhưng làm tăng độ phức tạp của định danh, đồng bộ, phân quyền và khôi phục lỗi.
^Ứng dụng và giới hạn
Mô hình ngang hàng phù hợp với các hệ thống chia sẻ tài nguyên phân tán. Với DiTuVippro, yêu cầu lưu bài viết, tin nhắn và quan hệ người dùng một cách nhất quán khiến mô hình này không phù hợp làm kiến trúc chính.
### 1.2.2. Mô hình Client-Server
^Giới thiệu
Client chủ động kết nối và gửi yêu cầu; server lắng nghe tại một cổng xác định, kiểm tra yêu cầu, truy cập tài nguyên và trả kết quả. Nhiều client có thể dùng chung một dịch vụ nhưng mỗi client vẫn có socket riêng tại server. [1]
!mo-hinh-client-server-socket|Kênh kết nối giữa Client và Server qua hai Socket, trích từ giáo trình [1]
^Nguyên lý hoạt động
Server được khởi chạy trước, tạo ServerSocket và chờ tại thao tác accept. Client biết địa chỉ IP và cổng của server để mở kết nối. Khi kết nối thành công, hai đầu trao đổi dữ liệu hai chiều cho đến khi một bên đóng socket hoặc kết nối gặp lỗi.
^Ứng dụng trong đồ án
DiTuVippro chọn Client-Server để tập trung xác thực, phân quyền, lưu cơ sở dữ liệu, lưu tệp và điều phối sự kiện thời gian thực. Client không kết nối trực tiếp MySQL và không đọc thư mục server-data; mọi thao tác đều đi qua server.
## 1.3. Các giao thức mạng sử dụng trong đồ án
### 1.3.1. Khái niệm giao thức
Giao thức quy định cách hai đầu biểu diễn, gửi, nhận và diễn giải dữ liệu. Ở tầng vận chuyển, đồ án xem xét TCP và UDP. Ở tầng ứng dụng, đồ án định nghĩa cấu trúc Packet JSON cùng quy tắc ghép yêu cầu, phản hồi và sự kiện.
### 1.3.2. Giao thức TCP
TCP là giao thức có kết nối, cung cấp luồng byte có thứ tự và cơ chế truyền lại khi dữ liệu bị mất. Trước khi trao đổi dữ liệu, hai đầu thiết lập kết nối; sau đó chương trình làm việc với luồng vào và luồng ra của Socket. [1] [4] [5]
!01-ket-noi|Bắt tay TCP và trao đổi PING/PONG trong DiTuVippro
Ba bản tin đầu thuộc cơ chế thiết lập kết nối của TCP. PING và PONG là bản tin tầng ứng dụng, dùng để xác nhận tiến trình server đã nhận và xử lý yêu cầu chứ không chỉ xác nhận cổng có thể truy cập.
### 1.3.3. Giao thức UDP
UDP gửi từng datagram độc lập, không duy trì kết nối và không bảo đảm thứ tự hay truyền lại. Đặc điểm này giảm chi phí chờ nhưng buộc ứng dụng tự xử lý mất gói, trùng gói và gói đến muộn. [6]
### 1.3.4. Lựa chọn giao thức cho DiTuVippro
Đăng nhập, quan hệ bạn bè, bài viết, tin nhắn và tệp yêu cầu dữ liệu đến đủ và đúng thứ tự, vì vậy đồ án dùng TCP cho toàn bộ kênh hiện tại. Âm thanh cũng đang đi qua TCP để thống nhất kiến trúc. Khi phát triển tiếp, âm thanh có thể tách sang UDP nếu kết quả đo trên nhiều máy cho thấy truyền lại của TCP làm tăng độ trễ.
## 1.4. Tổ chức thông điệp trên kết nối TCP
### 1.4.1. Phân tách bản tin JSON
TCP không giữ ranh giới của từng lần ghi. DiTuVippro quy ước mỗi bản tin là một đối tượng JSON mã hóa UTF-8 và kết thúc bằng dấu xuống dòng. Hai đầu dùng readLine để lấy đúng một bản tin hoàn chỉnh.
!tcp-stream-framing|Phân ranh giới bản tin JSON trên luồng byte TCP
Dấu xuống dòng trong nội dung do Gson chuyển thành ký tự thoát; dấu xuống dòng mà writer.newLine ghi sau đối tượng mới là ranh giới bản tin. Cả client và server phải tuân thủ cùng một quy ước.
### 1.4.2. Ghép yêu cầu với phản hồi
Một socket đồng thời mang phản hồi cho thao tác đang chờ và sự kiện do server chủ động đẩy tới. NetworkClient gắn requestId với mỗi yêu cầu. Gói phản hồi có cùng requestId hoàn tất đúng CompletableFuture; gói sự kiện được chuyển tới ClientEventDispatcher.
!02-dieu-phoi|Ghép phản hồi theo requestId trên một kết nối
Thiết kế này ngăn phản hồi của thao tác đăng bài bị nhầm với thông báo tin nhắn đến trong cùng thời điểm.
### 1.4.3. Biểu diễn dữ liệu nhị phân
JSON là văn bản nên ảnh, tệp và khung âm thanh được mã hóa Base64 trước khi đặt vào Packet. Base64 chỉ là phép biểu diễn dữ liệu, không phải mã hóa bảo mật. Kích thước dữ liệu tăng khoảng một phần ba, vì vậy server cần giới hạn kích thước và kiểm tra lại mảng byte sau giải mã. [10]
## 1.5. Công nghệ thực hiện
### 1.5.1. Java và JavaFX
Java cung cấp ServerSocket, Socket, luồng vào ra và cơ chế đa luồng. JavaFX xây dựng giao diện từ FXML; controller chuyển thao tác người dùng thành yêu cầu mạng và cập nhật điều khiển trên JavaFX Application Thread.
### 1.5.2. MySQL, JDBC và HikariCP
MySQL lưu tài khoản, quan hệ bạn bè, bài viết, hội thoại, tin nhắn và trạng thái đọc. JDBC cung cấp giao diện truy cập dữ liệu; HikariCP quản lý nhóm kết nối để các ClientHandler không phải mở kết nối cơ sở dữ liệu mới cho từng câu lệnh.
### 1.5.3. Gson, Maven và BCrypt
Gson chuyển Packet giữa đối tượng Java và JSON. Maven quản lý thư viện và chạy kiểm thử. BCrypt băm mật khẩu trước khi lưu; server so sánh mật khẩu nhập vào với giá trị băm thay vì lưu mật khẩu rõ. [12]
## 1.6. Kết chương 1
Chương 1 đã xác định nền tảng trực tiếp của đồ án: mô hình Client-Server, TCP Socket, quy tắc phân tách Packet JSON, requestId và các công nghệ Java. Các nội dung này là cơ sở để chương tiếp theo phân tích kiến trúc và các luồng nghiệp vụ đúng theo mã nguồn DiTuVippro.
"""

    ch2 = (REV / "chapter2.txt").read_text(encoding="utf-8-sig")
    ch2 = ch2.replace(
        "!03-kien-truc|Kiến trúc triển khai ứng dụng trên ba máy",
        "!03-kien-truc|Mô hình Client-Server dạng hình sao và tương tác giữa ba máy",
    )
    ch2 = ch2.replace(
        "### 2.2.2. Dữ liệu của phiên và dữ liệu lưu trữ",
        "### 2.2.2. Xử lý đa luồng và điều phối phiên\n"
        "Giáo trình mô tả mỗi luồng server giữ một kết nối với một client. Đây là cơ sở để server phục vụ nhiều máy trạm đồng thời. [1]\n"
        "!mo-hinh-server-da-luong|Mô hình server đa luồng, trích từ giáo trình [1]\n"
        "ServerManager dùng nhóm luồng cố định. Vòng accept chỉ tiếp nhận kết nối và giao ClientHandler cho ExecutorService; mỗi handler đọc các gói của một socket. OnlineUserManager dùng ConcurrentHashMap để định tuyến sự kiện tới userId đang trực tuyến.\n"
        "Phản hồi cho người gửi đi trên handler của chính phiên đó. Sự kiện NEW_MESSAGE hoặc USER_ONLINE được chuyển sang handler khác thông qua ánh xạ userId. Thiết kế này tách luồng lắng nghe khỏi luồng xử lý phiên.\n"
        "### 2.2.3. Dữ liệu của phiên và dữ liệu lưu trữ",
    )
    ch2 = ch2.replace(
        "## 2.3. Biểu đồ ca sử dụng",
        "### 2.2.4. Biểu đồ lớp xử lý mạng\n"
        "Các lớp mạng phía client và server cùng sử dụng Packet nhưng có trách nhiệm khác nhau. NetworkClient ghép requestId với CompletableFuture; ClientHandler xác thực phiên và phân phối Packet cho lớp dịch vụ; OnlineUserManager định tuyến sự kiện đẩy.\n"
        "!17-lop-xu-ly-mang|Biểu đồ lớp các thành phần xử lý mạng chính\n"
        "Các service không mở socket trực tiếp. Chúng thực hiện kiểm tra nghiệp vụ và gọi DAO hoặc FileService. Nhờ vậy, mã giao thức, nghiệp vụ và lưu trữ có thể kiểm thử theo từng lớp.\n"
        "## 2.3. Biểu đồ ca sử dụng",
    )
    ch2 = ch2.replace(
        "### 2.3.2. Đặc tả ca sử dụng chia sẻ ảnh",
        "Biểu đồ tổng quát gom các chức năng theo ba tác nhân: khách, người dùng đã xác thực và chủ nhóm. Các luồng chi tiết được trình bày bằng bảng đặc tả, Activity và Sequence ở các mục tiếp theo thay vì tách thêm nhiều biểu đồ Use Case.\n"
        "### 2.3.2. Đặc tả ca sử dụng chia sẻ ảnh",
    )
    ch2 = ch2.replace(
        "## 2.6. Biểu đồ trạng thái",
        "### 2.5.6. Cuộc gọi thoại nhóm\n"
        "GROUP_CALL_START chỉ hợp lệ khi người khởi tạo thuộc hội thoại nhóm. GroupCallRegistry giữ phiên gọi trong bộ nhớ, còn GroupCallPacketRouter tạo các gói mời, trạng thái, âm thanh và kết thúc cho tập người nhận.\n"
        "!18-goi-nhom|Biểu đồ trình tự cuộc gọi thoại nhóm\n"
        "Khung âm thanh nhóm chỉ được chuyển tới các thành viên đã tham gia phiên gọi. Khi người dùng rời nhóm hoặc mất kết nối, registry loại thành viên và phát trạng thái mới; nếu không còn người tham gia, server phát GROUP_CALL_ENDED.\n"
        "## 2.6. Biểu đồ trạng thái",
    )
    ch2 = ch2.replace(
        "# CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG",
        "# CHƯƠNG II. PHÂN TÍCH THIẾT KẾ HỆ THỐNG",
    )
    ch2 = ch2.replace(
        "## 2.1. Yêu cầu hệ thống",
        "## 2.1. Giới thiệu bài toán và yêu cầu hệ thống\n"
        "DiTuVippro là ứng dụng mạng xã hội desktop cho phép nhiều người dùng trên các máy khác nhau đăng nhập vào một server chung, chia sẻ bài viết có ảnh, quản lý bạn bè, nhắn tin, gửi tệp và gọi thoại. Phân tích dưới đây chỉ mô tả chức năng có trong mã nguồn hiện tại.\n",
    )
    ch2 = ch2.replace("## 2.2. Kiến trúc Client–Server", "## 2.2. Xây dựng hệ thống Client-Server với TCP")

    # Đưa các nhóm sơ đồ về đúng thứ tự như báo cáo mẫu:
    # Use Case -> đặc tả Use Case -> Activity -> Sequence -> State.
    for old, new in (
        ("## 2.9.", "## 2.10."), ("### 2.9.", "### 2.10."),
        ("## 2.8.", "## 2.9."), ("### 2.8.", "### 2.9."),
        ("## 2.7.", "## 2.8."), ("### 2.7.", "### 2.8."),
        ("## 2.6.", "## 2.7."), ("### 2.6.", "### 2.7."),
        ("## 2.5.", "## 2.6."), ("### 2.5.", "### 2.6."),
        ("## 2.4.", "## 2.5."), ("### 2.4.", "### 2.5."),
    ):
        ch2 = ch2.replace(old, new)
    ch2 = ch2.replace("## 2.3. Biểu đồ ca sử dụng", "## 2.3. Biểu đồ Use Case tổng quát")
    ch2 = ch2.replace("### 2.3.1. Tác nhân và phạm vi quyền", "### 2.3.1. Mô hình Use Case tổng quát")
    ch2 = ch2.replace(
        "### 2.3.2. Đặc tả ca sử dụng chia sẻ ảnh",
        "## 2.4. Đặc tả ca sử dụng\n"
        "### 2.4.1. Ca sử dụng chia sẻ ảnh",
    )
    ch2 = ch2.replace(
        "### 2.3.3. Đặc tả ca sử dụng gửi tin nhắn",
        "### 2.4.2. Ca sử dụng gửi tin nhắn",
    )

    # Tổ chức Chương 2 theo đúng mạch PTTKHT của báo cáo mẫu. Phần giao diện
    # đã được trình bày bằng ảnh ở Chương 3 nên không lặp lại tại đây.
    if "## 2.10. Thiết kế giao diện" in ch2:
        ch2 = ch2.split("## 2.10. Thiết kế giao diện", 1)[0].rstrip() + "\n"
    state_friend = "### 2.7.2. Trạng thái lời mời kết bạn"
    database_heading = "## 2.8. Thiết kế cơ sở dữ liệu"
    if state_friend in ch2 and database_heading in ch2:
        before, tail = ch2.split(state_friend, 1)
        _, after = tail.split(database_heading, 1)
        ch2 = before.rstrip() + "\n" + database_heading + after

    # Dành mục 2.2 để giới thiệu rõ từng chức năng dùng cơ chế mạng nào;
    # các mục phân tích thiết kế hiện có được dịch xuống một bậc.
    for old, new in (
        ("## 2.9.", "## 2.10."), ("### 2.9.", "### 2.10."),
        ("## 2.8.", "## 2.9."), ("### 2.8.", "### 2.9."),
        ("## 2.7.", "## 2.8."), ("### 2.7.", "### 2.8."),
        ("## 2.6.", "## 2.7."), ("### 2.6.", "### 2.7."),
        ("## 2.5.", "## 2.6."), ("### 2.5.", "### 2.6."),
        ("## 2.4.", "## 2.5."), ("### 2.4.", "### 2.5."),
        ("## 2.3.", "## 2.4."), ("### 2.3.", "### 2.4."),
        ("## 2.2.", "## 2.3."), ("### 2.2.", "### 2.3."),
    ):
        ch2 = ch2.replace(old, new)
    ch2 = ch2.replace(
        "## 2.1. Giới thiệu bài toán và yêu cầu hệ thống",
        "## 2.1. Giới thiệu sơ lược về bài toán cần giải quyết",
    )
    ch2 = ch2.replace(
        "### 2.1.1. Yêu cầu chức năng",
        "## 2.2. Các chức năng có trong đồ án\n"
        "Các chức năng không chỉ được mô tả theo giao diện mà còn được đối chiếu với cơ chế lập trình mạng trực tiếp thực hiện chúng.\n"
        "### 2.2.1. Chức năng và cơ chế mạng sử dụng",
    )
    ch2 = ch2.replace(
        "### 2.1.2. Yêu cầu phi chức năng",
        "### 2.2.2. Yêu cầu về đồng thời, tính nhất quán và khôi phục",
    )
    ch2 = ch2.replace(
        "## 2.3. Xây dựng hệ thống Client-Server với TCP",
        "## 2.3. Phân tích thiết kế hệ thống",
    )
    ch2 = ch2.replace(
        "### 2.3.1. Thành phần và kết nối",
        "### 2.3.1. Mô hình Client-Server, hình sao và tương tác giữa các máy",
    )
    ch2 = ch2.replace(
        "Hai ứng dụng JavaFX mở hai kết nối riêng đến máy A.",
        "Ở tầng ứng dụng, các máy trạm tạo những nhánh kết nối độc lập tới server trung tâm nên hệ thống có dạng hình sao. Mô hình vòng không được sử dụng vì client không chuyển tiếp dữ liệu cho client kế tiếp. Hai ứng dụng JavaFX mở hai kết nối riêng đến máy A.",
    )
    ch2 = ch2.replace(
        "### 2.3.2. Xử lý đa luồng và điều phối phiên",
        "### 2.3.2. TCP Socket, xử lý đa luồng và điều phối phiên",
    )
    ch2 = ch2.replace(
        "## 2.4. Biểu đồ Use Case tổng quát",
        "## 2.4. Mô hình Use Case tổng quát",
    )
    class_heading = "### 2.3.4. Biểu đồ lớp xử lý mạng"
    usecase_heading = "## 2.4. Mô hình Use Case tổng quát"
    if class_heading in ch2 and usecase_heading in ch2:
        before, tail = ch2.split(class_heading, 1)
        _, after = tail.split(usecase_heading, 1)
        ch2 = before.rstrip() + "\n" + usecase_heading + after
    group_call_heading = "### 2.7.6. Cuộc gọi thoại nhóm"
    state_heading = "## 2.8. Biểu đồ trạng thái"
    if group_call_heading in ch2 and state_heading in ch2:
        before, tail = ch2.split(group_call_heading, 1)
        _, after = tail.split(state_heading, 1)
        ch2 = before.rstrip() + "\n" + state_heading + after

    # Báo cáo Lập trình mạng dùng mô hình kiến trúc và giao tiếp mạng tổng quát,
    # không dùng Use Case/đặc tả Use Case của môn Công nghệ phần mềm.
    protocol_heading = "## 2.10. Thiết kế giao thức truyền thông"
    if protocol_heading in ch2:
        ch2 = ch2.split(protocol_heading, 1)[0].rstrip() + "\n"
    usecase_heading = "## 2.4. Mô hình Use Case tổng quát"
    activity_heading = "## 2.6. Biểu đồ hoạt động"
    if usecase_heading in ch2 and activity_heading in ch2:
        before, tail = ch2.split(usecase_heading, 1)
        _, after = tail.split(activity_heading, 1)
        network_model = (
            "## 2.4. Mô hình giao tiếp Client-Server tổng quát qua TCP Socket\n"
            "### 2.4.1. Kiến trúc mạng tổng quát của hệ thống\n"
            "Mỗi máy trạm chạy JavaFX và duy trì một TCP Socket riêng tới máy chủ. Controller chuyển thao tác giao diện thành Packet; Gson tuần tự hóa Packet thành JSON UTF-8; BufferedWriter ghi JSON và ký tự xuống dòng vào socket. Ở chiều nhận, BufferedReader đọc từng dòng rồi Gson giải tuần tự hóa về Packet.\n"
            "!19-kien-truc-mang-tong-quat|Mô hình kiến trúc mạng tổng quát của DiTuVippro\n"
            "ServerSocket lắng nghe mặc định tại cổng 5000. Sau accept, ServerManager giao socket cho một ClientHandler trong ExecutorService; handler xác thực phiên, phân phối mã lệnh tới lớp dịch vụ và truy cập MySQL hoặc thư mục server-data. Các client không kết nối trực tiếp với nhau và không truy cập trực tiếp cơ sở dữ liệu.\n"
            "### 2.4.2. Thuật toán hoạt động của Client và Server\n"
            "Mô hình sau đặt hai tiến trình song song để làm rõ vòng đời kết nối. Client tạo socket và connect tới địa chỉ IP của server; server tạo ServerSocket, bind cổng, listen và accept. Bắt tay ba bước SYN, SYN-ACK, ACK do TCP của hệ điều hành thực hiện trước khi Java nhận được kết nối đã thiết lập.\n"
            "!20-vong-doi-tcp-client-server|Mô hình hoạt động tổng quát của Client và Server qua TCP Socket\n"
            "Sau khi kết nối, hai phía lặp thao tác đọc và ghi trên cùng một kênh hai chiều. Server không tạo một ServerSocket cho từng client; nó giữ một ServerSocket lắng nghe và tạo một socket đã kết nối cho mỗi lần accept. Khi readLine trả về null, xảy ra lỗi hoặc người dùng đăng xuất, hai bên giải phóng luồng và đóng socket.\n"
            "### 2.4.3. Yêu cầu-phản hồi và sự kiện chủ động\n"
            "Một kết nối đồng thời mang hai loại luồng logic. Với yêu cầu-phản hồi, requestId giúp NetworkClient hoàn tất đúng CompletableFuture đang chờ. Với sự kiện chủ động như NEW_MESSAGE, FRIEND_REQUEST_RECEIVED hoặc CALL_INCOMING, server tìm ClientHandler theo userId và ghi Packet xuống socket của người nhận.\n"
            "!02-dieu-phoi|Điều phối phản hồi và sự kiện chủ động trên một kết nối TCP\n"
            "Cách điều phối này cho phép server phát dữ liệu thời gian thực mà client không phải liên tục hỏi lại, đồng thời vẫn giữ được quan hệ giữa từng yêu cầu và kết quả của nó.\n"
            "## 2.5. Thiết kế giao thức truyền tin tầng ứng dụng\n"
            "### 2.5.1. Cấu trúc Packet\n"
            "Mọi bản tin dùng cùng cấu trúc gồm type, requestId, success, message, data và timestamp. type xác định thao tác; requestId ghép phản hồi với yêu cầu; success và message mô tả kết quả; data chứa dữ liệu nghiệp vụ; timestamp ghi thời điểm tạo gói. Server không tin userId do client tự khai báo mà gắn quyền với authenticatedUserId của chính ClientHandler.\n"
            "### 2.5.2. Nhóm lệnh yêu cầu-phản hồi\n"
            "@network-commands-core\n"
            "Các mã lệnh trong bảng được lấy trực tiếp từ PacketType và nhánh xử lý của ClientHandler. Phản hồi giữ nguyên requestId để NetworkClient hoàn tất đúng yêu cầu đang chờ.\n"
            "### 2.5.3. Nhóm lệnh thời gian thực và đa phương tiện\n"
            "@network-commands-realtime\n"
            "Nhóm lệnh này có thể tạo thêm sự kiện do server chủ động gửi xuống socket khác. Gói sự kiện không khớp requestId đang chờ được chuyển tới ClientEventDispatcher.\n"
            "### 2.5.4. Phân ranh giới bản tin trên luồng TCP\n"
            "TCP cung cấp luồng byte liên tục, không giữ ranh giới của từng lần ghi. DiTuVippro quy ước mỗi Packet là một đối tượng JSON trên một dòng: writer.write(json), writer.newLine và writer.flush ở bên gửi; reader.readLine ở bên nhận.\n"
            "!tcp-stream-framing|Phân ranh giới Packet JSON trên luồng TCP\n"
            "Quy ước xuống dòng phải được áp dụng nhất quán ở cả hai phía. Nội dung văn bản có xuống dòng được Gson chuyển thành ký tự thoát nên không làm tách nhầm Packet.\n"
            "### 2.5.5. Truyền ảnh, tệp và âm thanh\n"
            "Dữ liệu nhị phân được mã hóa Base64 và đặt trong trường data của Packet JSON. CREATE_POST mang ảnh khi tạo bài; GET_POST_IMAGE tải lại ảnh theo postId; SEND_MESSAGE có thể mang tệp; CALL_AUDIO_FRAME mang khung PCM. Server giải mã, kiểm tra kích thước và quyền phiên trước khi lưu hoặc chuyển tiếp.\n"
        )
        ch2 = before.rstrip() + "\n" + network_model + activity_heading + after
    ch2 = ch2.replace("## 2.6. Biểu đồ hoạt động", "## 2.6. Luồng xử lý chức năng")
    ch2 = ch2.replace("## 2.7. Biểu đồ trình tự", "## 2.7. Tương tác giữa các máy theo trình tự")

    original_ch3 = (REV / "chapter3.txt").read_text(encoding="utf-8-sig")
    install_part, test_part = original_ch3.split("## 3.4. Kiểm thử hệ thống", 1)
    ch3 = install_part.replace(
        "# CHƯƠNG 3. CÀI ĐẶT, KIỂM THỬ VÀ KẾT QUẢ",
        "# CHƯƠNG III. CÀI ĐẶT, KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC",
    )
    ch3 = ch3.replace(
        "### 3.1.3. Khởi chạy server và client",
        "### 3.1.3. Khởi chạy máy chủ và máy khách",
    )
    ch3 += (
        "\n## 3.4. Các chức năng đa phương tiện và thời gian thực\n"
        "### 3.4.1. Tệp đính kèm và tin nhắn thoại\n"
        "ChatController đọc tệp, kiểm tra chính sách đính kèm, mã hóa Base64 rồi tạo SEND_MESSAGE. Server lưu byte trong server-data/chat, tạo bản ghi files và gắn file_id vào messages. Tin nhắn thoại sử dụng tệp WAV để có thể phát lại bằng JavaFX Media.\n"
        "### 3.4.2. Gọi thoại trực tiếp và gọi nhóm\n"
        "AudioCallEngine và GroupAudioCallEngine thu PCM 16 kHz, mono, 16 bit. Client mã hóa từng khung thành Base64; server kiểm tra người tham gia rồi chuyển tiếp qua PacketType tương ứng. Các nút tắt micro, loa, tham gia, từ chối và rời cuộc gọi chỉ thay đổi trạng thái sau khi nhận phản hồi hoặc sự kiện mạng.\n"
        "### 3.4.3. Thông báo và bộ đếm chưa đọc\n"
        "MainController đăng ký listener cho NEW_NOTIFICATION, NEW_MESSAGE, USER_ONLINE, USER_OFFLINE và các sự kiện cuộc gọi. GET_UNREAD_COUNTS lấy số tin và thông báo chưa đọc từ server; MESSAGE_SEEN cập nhật conversation_reads thay vì chỉ đổi giao diện cục bộ.\n"
    )
    test_part = test_part.replace("## 3.5. Đánh giá kết quả", "## 3.6. Đánh giá kết quả")
    test_part = test_part.replace("### 3.5.1.", "### 3.6.1.")
    test_part = test_part.replace("### 3.5.2.", "### 3.6.2.")
    test_part = test_part.replace("### 3.4.1.", "### 3.5.1.")
    test_part = test_part.replace("### 3.4.2.", "### 3.5.2.")
    test_part = test_part.replace("### 3.4.3.", "### 3.5.3.")
    test_part = test_part.replace("### 3.4.4.", "### 3.5.4.")
    ch3 += "\n## 3.5. Kiểm thử hệ thống" + test_part

    conclusion = (
        "# KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN\n"
        "## 1. Kiến thức và kỹ năng đạt được qua học phần\n"
        "Qua học phần Lập trình mạng, sinh viên hiểu rõ vai trò của mô hình Client-Server, địa chỉ IP, cổng, TCP Socket và sự khác nhau giữa TCP với UDP. Việc triển khai đồ án giúp chuyển các khái niệm này thành một hệ thống có server lắng nghe, nhiều client kết nối đồng thời và các thông điệp được định tuyến đến đúng phiên.\n"
        "Sinh viên thực hành thiết kế giao thức tầng ứng dụng bằng Packet JSON, phân tách bản tin trên luồng TCP, ghép yêu cầu với phản hồi bằng requestId và xử lý sự kiện do máy chủ chủ động đẩy. Quá trình xây dựng biểu đồ hoạt động và biểu đồ trình tự giúp làm rõ thứ tự tương tác giữa máy khách, máy chủ, lớp dịch vụ và cơ sở dữ liệu.\n"
        "Học phần cũng rèn luyện kỹ năng lập trình đa luồng, quản lý trạng thái trực tuyến, kiểm tra quyền theo phiên, truyền dữ liệu nhị phân bằng Base64 và kiểm thử nhiều socket độc lập. Qua đó, sinh viên có khả năng phân tích một yêu cầu nghiệp vụ thành luồng truyền thông, lựa chọn giao thức phù hợp và đánh giá giới hạn của giải pháp mạng.\n"
        "## 2. Hướng phát triển\n"
        "Từ kiến thức của học phần, hệ thống có thể tiếp tục được hoàn thiện bằng TLS, kiểm tra quyền tải từng fileId và cơ chế chia tệp lớn thành nhiều khối có số thứ tự. Việc này giúp vận dụng sâu hơn các nội dung về bảo mật kênh truyền, kiểm soát lỗi và thiết kế giao thức ứng dụng.\n"
        "Đối với âm thanh, hướng phát triển phù hợp là giữ TCP cho xác thực và báo hiệu, đồng thời thử nghiệm một kênh UDP riêng có số thứ tự, dấu thời gian và bộ đệm chống dao động trễ. Kết quả cần được đo trên nhiều máy thật để so sánh độ trễ, mất gói và chất lượng nghe giữa hai phương án.\n"
    )

    references = """# TÀI LIỆU THAM KHẢO
[1] Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn. Huỳnh Công Pháp. Giáo trình Lập trình mạng. Tài liệu lưu hành nội bộ, 2021.
[2] Bogdan Ciubotaru và Gabriel-Miro Muntean. Advanced Network Programming Principles and Techniques. Springer, 2013.
[3] Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn. Đề cương chi tiết học phần Lập trình mạng. Tài liệu lưu hành nội bộ, 2022.
[4] Information Sciences Institute. Transmission Control Protocol. RFC 793. https://www.rfc-editor.org/info/rfc793/
[5] W. Eddy. Transmission Control Protocol TCP. RFC 9293. https://www.rfc-editor.org/info/rfc9293/
[6] J. Postel. User Datagram Protocol. RFC 768. https://www.rfc-editor.org/info/rfc768/
[7] J. Postel và J. Reynolds. File Transfer Protocol. RFC 959. https://www.rfc-editor.org/info/rfc959/
[8] R. Fielding và cộng sự. Hypertext Transfer Protocol HTTP 1.1. RFC 2616. https://www.rfc-editor.org/info/rfc2616/
[9] Oracle. ServerSocket Java Platform Standard Edition 17 API Specification. https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/net/ServerSocket.html
[10] S. Josefsson. The Base16 Base32 and Base64 Data Encodings. RFC 4648. https://www.rfc-editor.org/info/rfc4648/
[11] Shiow-yang Wu. Distributed Systems Lecture 07b Remote Invocation RMI. Bài giảng điện tử.
[12] LTM-MXH-DiTuVippro phiên bản 1.0.0. README, pom.xml, server.properties, mã Java, lược đồ dituvippro.sql và kết quả Maven Surefire của đồ án.
"""
    body_sources = [remove_inline_citations(text) for text in (intro, ch1, ch2, ch3, conclusion)]
    return body_sources + [references]


def make_table(doc, rows):
    column_count = len(rows[0])
    widths = {
        2: [4.8, 11.2],
        3: [3.5, 5.0, 7.5],
        4: [3.2, 4.4, 6.2, 2.2],
    }.get(column_count, [16 / column_count] * column_count)
    table = doc.add_table(rows=0, cols=column_count)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    props = table._tbl.tblPr
    borders = oxml("w:tblBorders")
    for edge in ("top", "bottom", "left", "right", "insideH", "insideV"):
        borders.append(oxml("w:" + edge, **{"w:val": "single", "w:sz": 6, "w:color": "000000"}))
    props.append(borders)
    margins = oxml("w:tblCellMar")
    for edge, value in (("top", 90), ("bottom", 90), ("left", 110), ("right", 110)):
        margins.append(oxml("w:" + edge, **{"w:w": value, "w:type": "dxa"}))
    props.append(margins)
    for index, width in enumerate(widths):
        table.columns[index].width = Cm(width)
    for row_index, values in enumerate(rows):
        row = table.add_row()
        row._tr.get_or_add_trPr().append(oxml("w:cantSplit"))
        if row_index == 0:
            row._tr.get_or_add_trPr().append(oxml("w:tblHeader"))
        for column_index, cell in enumerate(row.cells):
            cell.width = Cm(widths[column_index])
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            paragraph = cell.paragraphs[0]
            paragraph.style = "VKU Cell"
            paragraph.paragraph_format.keep_with_next = True
            run = paragraph.add_run(values[column_index])
            set_font(run, 13, bold=row_index == 0, color="000000")
            cell._tc.get_or_add_tcPr().append(oxml("w:shd", **{"w:fill": "FFFFFF"}))
    return table


doc = Document(TEMPLATE)
body = doc._element.body
# Báo cáo nộp điện tử dùng lề trái/phải cố định; tắt mirror margins để Word
# không chèn trang chẵn trắng khi Chương 1 khởi động lại số trang từ 1.
settings = doc.settings._element
for mirror in settings.findall(qn("w:mirrorMargins")):
    settings.remove(mirror)
cut = next(p._p for p in doc.paragraphs if p.style.name == "Heading 1" and p.text.strip() == "PHẦN MỞ ĐẦU")
for element in list(body)[body.index(cut):-1]:
    body.remove(element)

for instruction in body.xpath(".//w:instrText"):
    if instruction.text and "TOC " in instruction.text:
        instruction.text = instruction.text.replace('"1-2"', '"1-3"')

ensure_style(doc, "Normal", 13, alignment=ALIGN.JUSTIFY, first_indent=0.8, after=5, line_spacing=1.35)
for level in (1, 2, 3):
    style = ensure_style(
        doc, f"Heading {level}", 18, bold=True,
        alignment=ALIGN.CENTER if level == 1 else ALIGN.LEFT,
        before=3 if level < 3 else 8, after=8, line_spacing=1.12,
        keep_with_next=True,
    )
    style.font.color.rgb = RGBColor(0, 0, 0)
    ensure_style(doc, f"TOC {level}", 13, bold=level < 3, left_indent=(level - 1) * 0.55, after=2, line_spacing=1.08)

ensure_style(doc, "Title", 18, bold=True, alignment=ALIGN.CENTER, after=8, line_spacing=1.15)
ensure_style(doc, "VKU Nhãn", 13, bold=True, before=8, after=3, line_spacing=1.2, keep_with_next=True)
ensure_style(doc, "VKU Figure", 13, bold=True, alignment=ALIGN.CENTER, before=4, after=6, line_spacing=1.12, keep_with_next=True)
ensure_style(doc, "VKU Table", 13, bold=True, alignment=ALIGN.CENTER, before=6, after=5, line_spacing=1.12, keep_with_next=True)
ensure_style(doc, "VKU Cell", 13, alignment=ALIGN.LEFT, after=0, line_spacing=1.1)
ensure_style(doc, "VKU Code", 13, alignment=ALIGN.LEFT, left_indent=0.8, after=2, line_spacing=1.08)
ensure_style(doc, "VKU Front", 18, bold=True, alignment=ALIGN.CENTER, before=0, after=12, line_spacing=1.1)

for paragraph in doc.paragraphs:
    if paragraph.text.startswith("Sinh viên thực hiện"):
        paragraph.clear()
        paragraph.style = "VKU Cover"
        fmt = paragraph.paragraph_format
        fmt.left_indent = Cm(1.0)
        fmt.first_line_indent = Cm(0)
        fmt.tab_stops.clear_all()
        fmt.tab_stops.add_tab_stop(Cm(5.45))
        fmt.line_spacing = 1.55
        lines = [
            ("Sinh viên thực hiện", "Đặng Công Tùng - 24IT300 - 24JIT"),
            ("Giảng viên hướng dẫn", ""),
        ]
        for index, (label, value) in enumerate(lines):
            set_font(paragraph.add_run(label + "\t"), 13)
            value_run = paragraph.add_run(value)
            set_font(value_run, 13, bold=True)
            if index < len(lines) - 1:
                value_run.add_break()
    if paragraph.text.strip().startswith("Đà Nẵng"):
        paragraph.clear()
        paragraph.alignment = ALIGN.CENTER
        paragraph.paragraph_format.first_line_indent = Cm(0)
        set_font(paragraph.add_run("Đà Nẵng, tháng 11 năm 2026"), 13, bold=True, italic=True)

for paragraph_node in list(body.xpath(".//w:p")):
    text_value = "".join(paragraph_node.xpath(".//w:t/text()")).strip()
    if (text_value.startswith("Mã sinh viên") or text_value.startswith("Lớp24") or
            text_value.startswith("Giảng viên hướng dẫn…")):
        paragraph_node.getparent().remove(paragraph_node)

toc_heading = next(p for p in doc.paragraphs if p.text.strip() == "MỤC LỤC")
thanks = toc_heading.insert_paragraph_before("LỜI CẢM ƠN", style="VKU Front")
thanks.paragraph_format.page_break_before = True
thanks.paragraph_format.keep_with_next = True
for text_value in [
    "Em xin chân thành cảm ơn giảng viên học phần Lập trình mạng đã hướng dẫn về mô hình Client-Server và cách kiểm tra chương trình trên nhiều máy.",
    "Em cảm ơn Khoa Khoa học máy tính, Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn đã cung cấp môi trường học tập và tài liệu chuyên môn để hoàn thành đồ án.",
    "Trong quá trình xây dựng chương trình, em đã cố gắng kiểm tra từng chức năng theo mã nguồn và kết quả thực thi. Báo cáo khó tránh khỏi thiếu sót; em mong nhận được góp ý để tiếp tục hoàn thiện sản phẩm.",
]:
    paragraph = toc_heading.insert_paragraph_before(text_value, style="Normal")
    paragraph.paragraph_format.first_line_indent = Cm(0.8)
signature = toc_heading.insert_paragraph_before("Sinh viên thực hiện\nĐặng Công Tùng", style="Normal")
signature.alignment = ALIGN.RIGHT
signature.paragraph_format.first_line_indent = Cm(0)
signature.paragraph_format.space_after = Pt(12)
toc_heading.paragraph_format.page_break_before = True

for section in doc.sections:
    for paragraph in section.footer.paragraphs:
        if "Khoa" in paragraph.text:
            paragraph.clear()
            set_font(paragraph.add_run("Khoa Khoa học máy tính\tĐặng Công Tùng - 24IT300"), 10)

doc.core_properties.author = "Đặng Công Tùng"
doc.core_properties.title = "Báo cáo đồ án Lập trình mạng DiTuVippro"

tables = parse_table_blocks()
sources = build_sources()
manifest = []
chapter = 0
figure_count = 0
table_count = 0


def add_paragraph(text="", style="Normal"):
    paragraph = doc.add_paragraph(text, style=style)
    if paragraph._p.getprevious() is not None and paragraph._p.getprevious().tag == qn("w:tbl"):
        paragraph.paragraph_format.space_before = Pt(8)
    return paragraph


for source in sources:
    lines = source.splitlines()
    for index, line in enumerate(lines):
        if not line.strip():
            continue
        if line.startswith("#"):
            level = len(line) - len(line.lstrip("#"))
            title = line[level:].strip()
            if title.startswith("CHƯƠNG "):
                match = re.match(r"CHƯƠNG\s+([IVX]+|\d+)", title)
                chapter_token = match.group(1)
                chapter = int(chapter_token) if chapter_token.isdigit() else {
                    "I": 1, "II": 2, "III": 3,
                }[chapter_token]
                figure_count = 0
                table_count = 0
            paragraph = add_paragraph(title, f"Heading {level}")
            add_no_numbering(paragraph)
            if level == 1:
                paragraph.paragraph_format.page_break_before = True
            continue
        if line.startswith("!"):
            image_name, title = line[1:].split("|", 1)
            image_path = DIAGRAM_DIR / f"{image_name}.png"
            if not image_path.exists():
                image_path = ASSET_DIR / f"{image_name}.png"
            if not image_path.exists():
                image_path = QA / f"{image_name}.png"
            if not image_path.exists():
                raise FileNotFoundError(image_path)
            with Image.open(image_path) as image:
                width_px, height_px = image.size
            paragraph = add_paragraph("", "VKU Cover")
            paragraph.alignment = ALIGN.CENTER
            paragraph.paragraph_format.first_line_indent = Cm(0)
            paragraph.paragraph_format.keep_with_next = True
            paragraph.paragraph_format.space_before = Pt(6)
            paragraph.paragraph_format.space_after = Pt(2)
            if image_name == "04-use-case":
                max_height = 17.0
            else:
                max_height = 11.8 if image_name.startswith(("live-", "ui-")) else 12.2
            width_cm = min(15.7, max_height * width_px / height_px)
            inline = paragraph.add_run().add_picture(str(image_path), width=Cm(width_cm))
            inline._inline.docPr.set("descr", title)
            figure_count += 1
            caption_text = f"Hình {chapter}.{figure_count}. {title}"
            caption = add_paragraph(caption_text, "VKU Figure")
            caption.paragraph_format.keep_with_next = True
            next_text = lines[index + 1].strip().lstrip("^> ") if index + 1 < len(lines) else ""
            manifest.append({"type": "image", "caption": caption_text, "next": next_text, "path": str(image_path)})
            continue
        if line.startswith("@"):
            key = line[1:]
            if key not in tables:
                raise KeyError(f"Missing table block: {key}")
            title, rows = tables[key]
            table_count += 1
            caption_text = f"Bảng {chapter}.{table_count}. {title}"
            caption = add_paragraph(caption_text, "VKU Table")
            caption.paragraph_format.keep_with_next = True
            make_table(doc, rows)
            next_text = lines[index + 1].strip() if index + 1 < len(lines) else ""
            manifest.append({"type": "table", "caption": caption_text, "next": next_text})
            continue
        if line.startswith("^"):
            add_paragraph(line[1:], "VKU Nhãn")
            continue
        if line.startswith("> "):
            paragraph = add_paragraph(line[2:], "VKU Code")
            paragraph.paragraph_format.keep_with_next = index + 1 < len(lines) and lines[index + 1].startswith("> ")
            continue
        paragraph = add_paragraph(line, "Normal")
        if re.match(r"^[1-9]\)", line):
            paragraph.paragraph_format.left_indent = Cm(0.75)
            paragraph.paragraph_format.first_line_indent = Cm(-0.65)
        if line.startswith("["):
            paragraph.alignment = ALIGN.LEFT
            paragraph.paragraph_format.left_indent = Cm(0.8)
            paragraph.paragraph_format.first_line_indent = Cm(-0.8)
            paragraph.paragraph_format.line_spacing = 1.15
            paragraph.paragraph_format.space_after = Pt(5)

section_break = next(node for node in body if node.tag == qn("w:p") and node.xpath("./w:pPr/w:sectPr"))
opening_paragraph = next(p for p in doc.paragraphs if p.style.name == "Heading 1" and p.text == "MỞ ĐẦU")
opening = opening_paragraph._p
body.remove(section_break)
opening.addprevious(section_break)
# Gắn sectPr vào đoạn cuối của phần đầu tài liệu thay vì để trong một đoạn rỗng.
# Phần bìa và danh mục dùng số La Mã; Mở đầu bắt đầu lại từ trang 1 và
# các chương tiếp tục cùng dãy số Ả Rập như báo cáo mẫu.
front_last = section_break.getprevious()
sect_pr = section_break.xpath("./w:pPr/w:sectPr")[0]
if front_last.tag == qn("w:p"):
    sect_pr.getparent().remove(sect_pr)
    front_last.get_or_add_pPr().append(sect_pr)
    body.remove(section_break)
# Nếu phần tử ngay trước là bảng từ viết tắt, giữ đoạn section break rỗng
# sau bảng. Trang danh mục còn đủ chỗ nên đoạn này không tạo trang trắng.
# Section break đã tự mở trang mới cho Mở đầu; bỏ page-break của Heading 1.
opening_paragraph.paragraph_format.page_break_before = False


def set_page_numbering(section_properties, number_format, start):
    existing = section_properties.find(qn("w:pgNumType"))
    if existing is not None:
        section_properties.remove(existing)
    section_properties.append(
        oxml("w:pgNumType", **{"w:fmt": number_format, "w:start": start})
    )


set_page_numbering(sect_pr, "lowerRoman", 0)
set_page_numbering(body.sectPr, "decimal", 1)

# Đồng bộ toàn bộ bảng dữ liệu theo mẫu Plain Table: nền trắng, chữ đen,
# hàng tiêu đề in đậm và lưới viền đen mảnh.
for table in doc.tables:
    table_text = " ".join(cell.text for row in table.rows for cell in row.cells)
    if "TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN" in table_text:
        # Giữ nguyên khối nhận diện VKU ở bìa.
        continue
    props = table._tbl.tblPr
    old_borders = props.find(qn("w:tblBorders"))
    if old_borders is not None:
        props.remove(old_borders)
    borders = oxml("w:tblBorders")
    for edge in ("top", "bottom", "left", "right", "insideH", "insideV"):
        borders.append(oxml("w:" + edge, **{"w:val": "single", "w:sz": 6, "w:color": "000000"}))
    props.append(borders)
    for row_index, row in enumerate(table.rows):
        for cell in row.cells:
            tcpr = cell._tc.get_or_add_tcPr()
            old_shading = tcpr.find(qn("w:shd"))
            if old_shading is not None:
                tcpr.remove(old_shading)
            tcpr.append(oxml("w:shd", **{"w:fill": "FFFFFF"}))
            for paragraph in cell.paragraphs:
                for run in paragraph.runs:
                    set_font(run, 13, bold=row_index == 0, color="000000")

MANIFEST.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
doc.save(OUT)
print("report-built")
