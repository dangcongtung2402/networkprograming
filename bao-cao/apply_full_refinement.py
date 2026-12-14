import sys
import os
import re
import shutil
import docx
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import parse_xml, OxmlElement
from docx.oxml.ns import nsdecls, qn

sys.stdout.reconfigure(encoding='utf-8')

DOCX_SRC = r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx'
doc = docx.Document(DOCX_SRC)
print(f"Loaded {DOCX_SRC} with {len(doc.paragraphs)} paragraphs, {len(doc.tables)} tables.")

def style_table(table):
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

def create_table_before(doc, before_p, data, widths=[1.8, 4.4]):
    tbl = doc.add_table(rows=len(data), cols=len(data[0]))
    style_table(tbl)
    for row_idx, row in enumerate(data):
        for col_idx, val in enumerate(row):
            c = tbl.cell(row_idx, col_idx)
            c.text = val
            c.paragraphs[0].style = 'VKU Cell'
            if row_idx == 0:
                c.paragraphs[0].runs[0].bold = True
            elif col_idx == 0:
                c.paragraphs[0].runs[0].bold = True
            c.width = Inches(widths[col_idx])
    before_p._p.addprevious(tbl._tbl)
    return tbl

def find_p(doc, text_prefix, start_idx=0):
    for i in range(start_idx, len(doc.paragraphs)):
        if doc.paragraphs[i].text.strip().startswith(text_prefix):
            return i, doc.paragraphs[i]
    return -1, None

# -------------------------------------------------------------
# 1. Update Front Matter
# -------------------------------------------------------------
print("1. Updating Cover & Front Matter...")
# P2 and P10
p2_idx, p2 = find_p(doc, "Sinh viên thực hiện", 0)
if p2:
    p2.text = (
        "Sinh viên thực hiện\tĐặng Công Tùng – 24IT300 – 24JIT\n"
        "\tHuỳnh Diệp – 24IT039 – 24SE1\n"
        "Giảng viên hướng dẫn\tThS. Nguyễn Thanh Cẩm"
    )

p10_idx, p10 = find_p(doc, "Sinh viên thực hiện", p2_idx + 1)
if p10:
    p10.text = (
        "Sinh viên thực hiện\tĐặng Công Tùng – 24IT300 – 24JIT\n"
        "\tHuỳnh Diệp – 24IT039 – 24SE1\n"
        "Giảng viên hướng dẫn\tThS. Nguyễn Thanh Cẩm"
    )

# Lời cảm ơn
p_loi_cam_on_idx, p_loi_cam_on = find_p(doc, "LỜI CẢM ƠN", 15)
if p_loi_cam_on:
    doc.paragraphs[p_loi_cam_on_idx + 1].text = (
        "Để hoàn thành tốt đồ án môn học Lập trình mạng này, chúng em xin bày tỏ lòng biết ơn sâu sắc và chân thành nhất tới ThS. Nguyễn Thanh Cẩm – giảng viên trực tiếp giảng dạy và hướng dẫn bộ môn. Thầy đã tận tình truyền đạt kiến thức nền tảng vững chắc về kiến trúc mạng, giao thức truyền thông TCP/IP, kỹ thuật lập trình Socket và hướng dẫn chúng em giải quyết các bài toán kỹ thuật phức tạp trong quá trình triển khai mô hình Client-Server đa luồng."
    )
    doc.paragraphs[p_loi_cam_on_idx + 2].text = (
        "Chúng em cũng xin gửi lời cảm ơn chân thành đến các thầy cô giáo thuộc Khoa Khoa học máy tính, Ban Giám hiệu Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn (VKU) – Đại học Đà Nẵng đã tạo mọi điều kiện thuận lợi về môi trường học tập, cơ sở vật chất và tài liệu chuyên môn giúp chúng em hoàn thiện đề tài nghiên cứu này."
    )
    doc.paragraphs[p_loi_cam_on_idx + 3].text = (
        "Mặc dù chúng em đã nỗ lực hết mình để nghiên cứu lý thuyết, thiết kế hệ thống và kiểm thử từng chức năng theo đúng tiêu chuẩn kỹ thuật mạng, song do giới hạn về thời gian và kinh nghiệm thực tiễn nên đồ án khó tránh khỏi những thiếu sót nhất định. Chúng em rất mong nhận được những ý kiến đóng góp, chỉ dẫn quý báu từ thầy hướng dẫn và hội đồng đánh giá để sản phẩm ngày càng được hoàn thiện hơn nữa."
    )
    doc.paragraphs[p_loi_cam_on_idx + 4].text = (
        "Sinh viên thực hiện\n"
        "Đặng Công Tùng – Huỳnh Diệp"
    )

# -------------------------------------------------------------
# 2. Update PHẦN MỞ ĐẦU
# -------------------------------------------------------------
print("2. Updating PHẦN MỞ ĐẦU...")
p_modau_idx, p_modau = find_p(doc, "PHẦN MỞ ĐẦU", 150)
if p_modau:
    # We update P181 to P190
    doc.paragraphs[p_modau_idx + 1].text = "1. Giới thiệu"
    doc.paragraphs[p_modau_idx + 1].style = "Heading 2"
    doc.paragraphs[p_modau_idx + 2].text = (
        "Trong kỷ nguyên số hóa và phát triển mạnh mẽ của các công nghệ truyền thông thời gian thực, nhu cầu kết nối, tương tác và chia sẻ tài nguyên dữ liệu giữa người dùng trong cùng một tổ chức, cơ quan hay trường học ngày càng trở nên cấp thiết. Đặc biệt trong môi trường học thuật, tại các phòng thực hành máy tính và mạng cục bộ (LAN) của nhà trường, sinh viên và giảng viên thường xuyên có nhu cầu trao đổi thảo luận học tập, chia sẻ sơ đồ, hình ảnh đồ họa và tệp tin mã nguồn dung lượng lớn.\n\n"
        "Các nền tảng mạng xã hội thương mại trên Internet hiện nay (như Facebook, Zalo hay Discord) tuy rất phổ biến nhưng lại bộc lộ nhiều điểm hạn chế khi ứng dụng trong mạng nội bộ: hoàn toàn phụ thuộc vào đường truyền Internet bên ngoài, tiềm ẩn nguy cơ mất an toàn thông tin hoặc rò rỉ dữ liệu nội bộ, không tối ưu hóa được băng thông cực cao của mạng LAN cục bộ và không thể tùy biến sâu hạ tầng giao thức theo yêu cầu riêng.\n\n"
        "Nhằm giải quyết những bất cập trên, đồng thời vận dụng trực tiếp các kiến thức nền tảng của học phần Lập trình mạng vào thực tiễn, nhóm chúng em đã lựa chọn đề tài: 'Sử dụng giao thức TCP/UDP và mô hình Client–Server để xây dựng ứng dụng mạng xã hội chia sẻ hình ảnh, nhắn tin và gọi thoại trực tuyến DiTuVippro'. Hệ thống được xây dựng nhằm cung cấp một giải pháp truyền thông nội bộ độc lập, an toàn, tốc độ cao, hỗ trợ bảng tin chia sẻ hình ảnh, nhắn tin tức thời cá nhân/nhóm và đàm thoại thời gian thực giữa các máy tính trong cùng mạng nội bộ LAN."
    )
    doc.paragraphs[p_modau_idx + 2].style = "Normal"

    doc.paragraphs[p_modau_idx + 3].text = "2. Mục tiêu, nhiệm vụ của đề tài"
    doc.paragraphs[p_modau_idx + 3].style = "Heading 2"
    doc.paragraphs[p_modau_idx + 4].text = (
        "Mục tiêu của đề tài:\n"
        "Nghiên cứu và làm chủ kiến thức nền tảng về lập trình mạng: kiến trúc phân tầng OSI, mô hình TCP/IP, cơ chế hoạt động của Socket TCP/UDP trong Java, mô hình Client-Server kết hợp xử lý đồng thời đa luồng (Multi-threaded ServerSocket Concurrency); từ đó thiết kế và xây dựng thành công ứng dụng mạng xã hội desktop hoàn chỉnh, ổn định và hiệu năng cao trong môi trường mạng nội bộ LAN.\n\n"
        "Nhiệm vụ của đề tài nhằm đáp ứng:\n"
        "● Nghiên cứu và phân tích sâu các giao thức mạng tầng giao vận TCP (RFC 793, RFC 9293) và UDP (RFC 768), cơ chế luồng byte liên tục (byte stream), xử lý triệt để hiện tượng dính gói (sticky packets) và phân mảnh gói tin thông qua kỹ thuật Framing phân tách dòng ('\\n').\n"
        "● Thiết kế giao thức tầng ứng dụng chuẩn hóa dưới định dạng JSON Packet (chứa type, requestId, token, data, error) giúp đồng bộ hóa mọi thông điệp điều khiển và dữ liệu nghiệp vụ giữa Client và Server.\n"
        "● Xây dựng máy chủ ServerSocket đa luồng (Multi-threaded Server) kết hợp Connection Pool (ExecutorService/Thread Pool) và quản lý phiên trực tuyến tập trung bằng cấu trúc bảng băm đồng bộ (ConcurrentHashMap).\n"
        "● Thiết kế và cài đặt cơ sở dữ liệu quan hệ MySQL chuẩn hóa (10 bảng thực thể), tối ưu hóa truy xuất với connection pooling HikariCP và xử lý lưu trữ tệp đa phương tiện nhị phân trên đĩa cứng máy chủ kết hợp mã hóa Base64 khi đóng gói tin.\n"
        "● Phát triển ứng dụng khách giao diện đồ họa JavaFX trực quan, hiện đại, áp dụng mô hình điều khiển đa luồng tránh nghẽn luồng đồ họa JavaFX Application Thread qua Platform.runLater().\n"
        "● Kiểm thử toàn diện ứng dụng trong môi trường mạng LAN thực tế giữa nhiều máy tính vật lý khác nhau, đánh giá độ ổn định của Socket, tốc độ truyền tải tệp/ảnh và chất lượng cuộc gọi thoại."
    )
    doc.paragraphs[p_modau_idx + 4].style = "Normal"

    doc.paragraphs[p_modau_idx + 5].text = "3. Đối tượng, phạm vi và phương pháp tiếp cận"
    doc.paragraphs[p_modau_idx + 5].style = "Heading 2"
    doc.paragraphs[p_modau_idx + 6].text = (
        "Đối tượng nghiên cứu:\n"
        "Bộ giao thức TCP/IP, cơ chế giao tiếp Socket, lập trình đa luồng (Java Multithreading / Concurrency), hệ quản trị cơ sở dữ liệu quan hệ MySQL, framework đồ họa JavaFX, định dạng dữ liệu JSON (Google Gson) và chuẩn mã hóa dữ liệu nhị phân Base64 (RFC 4648).\n\n"
        "Phạm vi nghiên cứu:\n"
        "Hệ thống mạng xã hội desktop hoạt động trong môi trường mạng cục bộ (LAN) hoặc Intranet phòng máy, hỗ trợ nhiều client kết nối đồng thời tới một server trung tâm. Hệ thống tập trung giải quyết các bài toán lập trình mạng cốt lõi: xác thực phiên, chia sẻ ảnh bảng tin, nhắn tin tức thời thời gian thực, truyền tệp tin đính kèm và đàm thoại VoIP.\n\n"
        "Phương pháp tiếp cận:\n"
        "Kết hợp phương pháp nghiên cứu lý thuyết (dựa trên giáo trình Lập trình mạng VKU của ThS. Huỳnh Công Pháp, giáo trình Advanced Network Programming của Ciubotaru & Muntean) và phương pháp thực nghiệm kỹ nghệ phần mềm (phân tích yêu cầu, thiết kế kiến trúc Socket, lập trình thử nghiệm, đo lường độ trễ và kiểm thử tự động với Maven Surefire trên hệ thống đa máy trạm)."
    )
    doc.paragraphs[p_modau_idx + 6].style = "Normal"

    doc.paragraphs[p_modau_idx + 7].text = "4. Bố cục của đề tài"
    doc.paragraphs[p_modau_idx + 7].style = "Heading 2"
    doc.paragraphs[p_modau_idx + 8].text = (
        "Sau phần Mở đầu, báo cáo được trình bày trong bốn chương chính:\n"
        "Chương 1. Cơ sở lý thuyết và công nghệ: Trình bày tổng quan về lập trình mạng, mô hình phân tầng OSI và TCP/IP, mô hình Client-Server, các tô pô mạng (Star và Ring), giao thức TCP, UDP, kỹ thuật phân ranh giới bản tin (Framing) và ngăn xếp công nghệ được sử dụng.\n"
        "Chương 2. Phân tích thiết kế hệ thống: Phân tích chi tiết yêu cầu bài toán, nguyên lý lập trình Socket với thuật toán Server và Client, thiết kế kiến trúc đa luồng, các biểu đồ UML (Use Case, đặc tả Use Case, Activity, Sequence, State), thiết kế cơ sở dữ liệu quan hệ và giao thức gói tin Packet JSON.\n"
        "Chương 3. Cài đặt và mô tả ứng dụng: Trình bày chi tiết môi trường triển khai, các bước cấu hình, các module mã nguồn cốt lõi về mạng và hướng dẫn vận hành hệ thống qua các giao diện thực tế.\n"
        "Chương 4. Kiểm thử, đánh giá và kết luận: Trình bày kịch bản kiểm thử trên môi trường mạng LAN đa máy, kết quả kiểm thử tự động với Maven Surefire, đánh giá ưu điểm, hạn chế và đề xuất hướng phát triển tiếp theo của đề tài.\n"
        "Cuối cùng là Tài liệu tham khảo."
    )
    doc.paragraphs[p_modau_idx + 8].style = "Normal"
    doc.paragraphs[p_modau_idx + 9].text = ""
    doc.paragraphs[p_modau_idx + 10].text = ""

# -------------------------------------------------------------
# 3. Update CHƯƠNG 1
# -------------------------------------------------------------
print("3. Updating CHƯƠNG 1...")
# 1.1.1 Khái niệm
p_111_idx, p_111 = find_p(doc, "1.1.1. Khái niệm", p_modau_idx)
if p_111:
    doc.paragraphs[p_111_idx + 1].text = (
        "Lập trình mạng (Network Programming) là quá trình thiết kế và xây dựng các chương trình phần mềm có khả năng trao đổi dữ liệu, phối hợp xử lý thông qua hạ tầng mạng truyền thông [1] [2]. Về bản chất, đây là một hình thức truyền thông liên tiến trình (Inter-Process Communication - IPC) đặc biệt, trong đó các tiến trình không chạy trên cùng một máy tính và không thể chia sẻ không gian bộ nhớ vật lý. Chúng chỉ có thể phối hợp với nhau bằng cách gửi và nhận các thông điệp (messages) qua mạng theo những giao thức đã được thống nhất trước.\n\n"
        "Theo Giáo trình Lập trình mạng VKU của ThS. Huỳnh Công Pháp [1], bản chất của việc xây dựng một ứng dụng mạng phân tán thành công được đúc kết qua công thức nền tảng:\n"
        "LTM = KTM + MH + NN\n"
        "Trong đó:\n"
        "• KTM (Kiến thức mạng): Nắm vững kiến trúc mạng máy tính, mô hình phân tầng OSI, bộ giao thức TCP/IP, địa chỉ IP, cổng logic (Port) và cơ chế phân ranh giới gói tin.\n"
        "• MH (Mô hình phân tán): Nắm vững các mô hình kiến trúc phân tán như Khách - Chủ (Client-Server), Mạng ngang hàng (Peer-to-Peer), và các cấu trúc tô pô mạng nội bộ (Star, Ring, Bus, Mesh).\n"
        "• NN (Ngôn ngữ lập trình): Sử dụng thành thạo ngôn ngữ lập trình (Java) và bộ thư viện hỗ trợ giao tiếp mạng (Java Network API, Socket, ServerSocket, Multithreading I/O) [1].\n\n"
        "Ứng dụng DiTuVippro trong đồ án này được phát triển hoàn toàn dựa trên nền tảng công thức trên, kết hợp kiến thức giao thức mạng với mô hình Client-Server đa luồng bằng ngôn ngữ Java."
    )

# 1.1.2 Socket và điểm cuối truyền thông
p_112_idx, p_112 = find_p(doc, "1.1.2. Socket và điểm cuối truyền thông", p_111_idx)
if p_112:
    doc.paragraphs[p_112_idx + 1].text = (
        "Socket là giao diện lập trình ứng dụng (API) trừu tượng do hệ điều hành cung cấp, đóng vai trò cầu nối trung gian giữa tầng ứng dụng (Application Layer) với các giao thức tầng giao vận (Transport Layer) như TCP hoặc UDP [1] [9]. Khi chương trình cần gửi dữ liệu, nó chỉ việc ghi dữ liệu vào Socket; hệ điều hành sẽ tự động đóng gói dữ liệu và chuyển xuống các tầng dưới của ngăn xếp mạng. Ngược lại, khi dữ liệu từ xa gửi tới, hệ điều hành sẽ giải mã và đưa vào bộ đệm nhận của Socket để chương trình đọc ra.\n\n"
        "Điểm cuối truyền thông (End-point hay Socket Address) được xác định duy nhất bởi cặp giá trị:\n"
        "Endpoint = (Địa chỉ IP, Số hiệu cổng Port)\n\n"
        "Một kết nối mạng TCP hoàn chỉnh giữa hai máy tính được phân biệt và định danh duy nhất trong toàn mạng bởi một bộ tứ (4-tuple):\n"
        "TCP Connection = (IP_nguồn, Port_nguồn, IP_đích, Port_đích)\n\n"
        "Trong lập trình Socket, có ba loại socket cơ bản:\n"
        "• Stream Socket (SOCK_STREAM): Hoạt động trên nền giao thức TCP, hướng kết nối, đảm bảo truyền dữ liệu tin cậy, không mất mát và đúng thứ tự byte.\n"
        "• Datagram Socket (SOCK_DGRAM): Hoạt động trên nền giao thức UDP, phi kết nối, truyền tải từng khối dữ liệu độc lập với tốc độ cao và độ trễ tối thiểu nhưng không bảo đảm thứ tự hay khôi phục gói mất.\n"
        "• Raw Socket: Cho phép ứng dụng can thiệp trực tiếp vào tiêu đề gói tin tầng mạng IP (thường dùng trong các công cụ bảo mật hoặc chẩn đoán mạng như ping, traceroute)."
    )

# 1.2 Các mô hình trong lập trình mạng
p_12_idx, p_12 = find_p(doc, "1.2. Các mô hình trong lập trình mạng", p_112_idx)
p_121_idx, p_121 = find_p(doc, "1.2.1. Mô hình ngang hàng", p_12_idx)

# Enrich 1.2.1 Mô hình ngang hàng and 1.2.2 Client-Server
if p_121:
    p_121.text = "1.2.1. Mô hình phân tán: Ngang hàng và Client-Server"
    doc.paragraphs[p_121_idx + 1].text = "Mô hình mạng ngang hàng (Peer-to-Peer - P2P)"
    doc.paragraphs[p_121_idx + 1].style = "VKU Nhãn"
    doc.paragraphs[p_121_idx + 2].text = (
        "Trong mô hình ngang hàng (P2P), mọi nút mạng (peer) đều bình đẳng về mặt kiến trúc và chức năng, vừa đóng vai trò máy khách (yêu cầu tài nguyên) vừa làm máy chủ (cung cấp tài nguyên cho các nút khác) [1] [2]. Dữ liệu và tải tính toán được phân tán trên toàn mạng thay vì tập trung tại một máy chủ duy nhất. Ưu điểm của P2P là khả năng mở rộng tự nhiên và tận dụng tốt tài nguyên băng thông phân tán ở biên mạng. Tuy nhiên, P2P bộc lộ hạn chế lớn về mặt bảo mật, kiểm soát truy cập phức tạp, khó đảm bảo tính nhất quán dữ liệu và chi phí duy trì bảng định tuyến phân tán rất cao."
    )
    doc.paragraphs[p_121_idx + 3].text = "Mô hình Khách - Chủ (Client - Server)"
    doc.paragraphs[p_121_idx + 3].style = "VKU Nhãn"
    doc.paragraphs[p_121_idx + 4].text = (
        "Mô hình Client-Server phân định rõ ràng vai trò giữa hai phía tham gia truyền thông [1]:\n"
        "• Server: Là tiến trình khởi động trước, mở một ServerSocket lắng nghe thụ động tại một cổng xác định, sẵn sàng tiếp nhận yêu cầu từ nhiều client khác nhau. Server quản lý cơ sở dữ liệu tập trung, xác thực người dùng và điều phối các sự kiện thời gian thực.\n"
        "• Client: Là tiến trình chủ động mở kết nối Socket tới Server theo địa chỉ IP và số hiệu cổng đã biết, gửi các yêu cầu nghiệp vụ và chờ phản hồi từ Server.\n\n"
        "Lựa chọn mô hình cho DiTuVippro:\n"
        "Hệ thống DiTuVippro lựa chọn mô hình Client-Server làm kiến trúc cốt lõi. Mô hình này đảm bảo tính toàn vẹn và nhất quán tuyệt đối cho dữ liệu tài khoản, quan hệ bạn bè, bảng tin bài đăng và lịch sử tin nhắn trong cơ sở dữ liệu MySQL tập trung. Đồng thời, máy chủ trung tâm cho phép kiểm soát quyền truy cập chặt chẽ và chủ động điều phối thông báo trực tuyến tức thời."
    )

# Rename old 1.2.2 Client-Server section to 1.2.2 Tô pô mạng
p_122_idx, p_122 = find_p(doc, "1.2.2. Mô hình Client-Server", p_121_idx)
if p_122:
    p_122.text = "1.2.2. Các mô hình tô pô mạng trong lập trình mạng (Star, Ring, Bus, Mesh)"
    # Update p_122 + 1
    doc.paragraphs[p_122_idx + 1].text = "Khái niệm và đặc điểm các cấu trúc tô pô"
    doc.paragraphs[p_122_idx + 1].style = "VKU Nhãn"
    doc.paragraphs[p_122_idx + 2].text = (
        "Tô pô mạng (Network Topology) biểu diễn cấu trúc hình học và phương thức kết nối giữa các nút mạng (máy trạm, máy chủ và thiết bị chuyển mạch) tạo nên một hệ thống truyền thông [2]. Trong kỹ thuật lập trình mạng ứng dụng, việc phân tích tô pô giúp người phát triển xác định đúng kiến trúc socket, mô hình điều phối luồng và tối ưu hóa hiệu năng trao đổi thông điệp. Hai mô hình tô pô kinh điển trong mạng cục bộ gồm:\n"
        "• Mô hình hình vòng (Ring Topology): Các nút mạng được liên kết khép kín thành một vòng truyền thông, mỗi nút kết nối trực tiếp với đúng hai nút liền kề [2]. Dữ liệu truyền tuần tự theo một chiều duy nhất (hoặc hai chiều trong vòng kép) qua cơ chế thẻ bài (Token Ring). Mỗi nút vừa đóng vai trò trạm đầu cuối (host) vừa làm trạm tiếp sức (relay). Hạn chế lớn nhất của mô hình vòng là tính tổn thương trước sự cố (Single Point of Failure): một nút hoặc liên kết bị đứt sẽ làm tê liệt toàn bộ vòng mạng. Đồng thời độ trễ truyền thông tăng tích lũy theo số nút O(N), không thích hợp cho các ứng dụng socket thời gian thực.\n"
        "• Mô hình hình sao (Star Topology): Mọi máy trạm (Client) đều thiết lập liên kết truyền thông độc lập đến một thiết bị chuyển mạch trung tâm (Switch/Hub) hoặc máy chủ tập trung (Central Server) [2]. Ưu điểm vượt trội của mô hình hình sao là tính cách ly sự cố hoàn hảo (Fault Isolation): một máy trạm bị ngắt kết nối hoặc gặp sự cố socket hoàn toàn không làm gián đoạn các nút khác. Hệ thống dễ dàng mở rộng quy mô, kiểm soát phiên tập trung và đạt độ trễ truyền thông tối ưu O(1)."
    )

# Now check the picture at P212 (which was old Fig 1.2)
# We will insert the Star vs Ring Topology picture BEFORE the old Fig 1.2!
p_pic_old12_idx, p_pic_old12 = find_p(doc, "Hình 1.2. Kênh kết nối", p_122_idx)
if p_pic_old12:
    # Insert Star vs Ring picture before p_pic_old12
    # The drawing paragraph before p_pic_old12 is doc.paragraphs[p_pic_old12_idx - 1]
    p_draw_old = doc.paragraphs[p_pic_old12_idx - 1]
    
    # Insert Star vs Ring Section explanation
    p_topo_app = p_draw_old.insert_paragraph_before(
        "Lựa chọn mô hình cho DiTuVippro: Ứng dụng DiTuVippro hoạt động trên mạng cục bộ (LAN) áp dụng hoàn toàn mô hình mạng hình sao (Star Topology). Trong mô hình này, máy chủ Java TCP Server đóng vai trò nút mạng trung tâm, lắng nghe và tiếp nhận các kết nối Socket độc lập từ các máy trạm Client qua Switch mạng LAN. Mô hình hình sao đảm bảo mỗi phiên làm việc sở hữu một kênh truyền full-duplex riêng biệt, giúp máy chủ quản lý phiên, định tuyến tin nhắn tức thì và đồng bộ tệp ảnh an toàn, tin cậy.",
        style='Normal'
    )
    
    # Insert picture paragraph
    p_pic_topo = p_draw_old.insert_paragraph_before('', style='VKU Cover')
    p_pic_topo.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run_pic = p_pic_topo.add_run()
    run_pic.add_picture(r'e:\LTMDITU\bao-cao\so-do\topologies-star-ring.png', width=Inches(5.8))
    
    # Insert caption
    p_cap_topo = p_draw_old.insert_paragraph_before(
        "Hình 1.2. So sánh mô hình mạng hình sao (Star Topology) và hình vòng (Ring Topology)",
        style='VKU Figure'
    )
    p_exp_topo = p_draw_old.insert_paragraph_before(
        "Hình 1.2 thể hiện sự tương phản giữa mô hình mạng hình sao (bên trái) và mô hình mạng hình vòng (bên phải). DiTuVippro tận dụng cấu trúc hình sao để duy trì các kênh Socket độc lập đến từng máy trạm.",
        style='Normal'
    )
    
    # Update old Fig 1.2 to Fig 1.3
    p_pic_old12.text = "Hình 1.3. Kênh kết nối giữa Client và Server qua hai Socket, trích từ giáo trình [1]"

# Update old Fig 1.3 to Fig 1.4
p_fig13_idx, p_fig13 = find_p(doc, "Hình 1.3. Bắt tay TCP", p_pic_old12_idx)
if p_fig13:
    p_fig13.text = "Hình 1.4. Bắt tay TCP và trao đổi PING/PONG trong DiTuVippro"

# Update old Fig 1.4 to Fig 1.5
p_fig14_idx, p_fig14 = find_p(doc, "Hình 1.4. Phân ranh giới", p_fig13_idx)
if p_fig14:
    p_fig14.text = "Hình 1.5. Phân ranh giới bản tin JSON trên luồng byte TCP"

# Update old Fig 1.5 to Fig 1.6
p_fig15_idx, p_fig15 = find_p(doc, "Hình 1.5. Ghép phản hồi", p_fig14_idx)
if p_fig15:
    p_fig15.text = "Hình 1.6. Ghép phản hồi theo requestId trên một kết nối"

# Enrich 1.3.2 TCP and 1.3.3 UDP
p_132_idx, p_132 = find_p(doc, "1.3.2. Giao thức TCP", p_fig13_idx - 10)
if p_132:
    doc.paragraphs[p_132_idx + 1].text = (
        "Giao thức điều khiển truyền vận (Transmission Control Protocol - TCP, RFC 793, RFC 9293) là giao thức hướng kết nối (Connection-oriented), cung cấp kênh truyền dữ liệu hai chiều tin cậy, bảo đảm đúng thứ tự byte và không thất thoát gói tin giữa hai tiến trình ứng dụng [1] [4] [5].\n\n"
        "Các cơ chế cốt lõi của TCP bao gồm:\n"
        "• Bắt tay ba bước (Three-Way Handshake): Để thiết lập kết nối, Client gửi gói tin SYN; Server tiếp nhận và phản hồi gói tin SYN-ACK; Client xác nhận lại bằng gói tin ACK. Sau khi hoàn tất 3 bước, socket chuyển sang trạng thái ESTABLISHED.\n"
        "• Bắt tay bốn bước giải phóng kết nối (Four-Way Termination): Khi một bên đóng kết nối, nó gửi gói tin FIN và bên kia xác nhận ACK; quá trình lặp lại theo chiều ngược lại để đóng hoàn toàn kênh song công.\n"
        "• Kiểm soát luồng (Flow Control): Sử dụng cơ chế cửa sổ trượt (Sliding Window) để điều tiết lượng dữ liệu bên gửi phát ra phù hợp với dung lượng bộ đệm nhận của bên nhận, ngăn chặn tình trạng tràn bộ đệm.\n"
        "• Kiểm soát tắc nghẽn (Congestion Control): TCP áp dụng các thuật toán như Khởi động chậm (Slow Start), Tránh tắc nghẽn (Congestion Avoidance), Truyền lại nhanh (Fast Retransmit) và Khôi phục nhanh (Fast Recovery) để tự động điều chỉnh tốc độ phát khi mạng bị nghẽn.\n\n"
        "Trong DiTuVippro, TCP đảm bảo tính toàn vẹn cho toàn bộ quá trình xác thực tài khoản, truyền tải bài viết bảng tin, tin nhắn tức thời và tệp tin đính kèm."
    )

p_133_idx, p_133 = find_p(doc, "1.3.3. Giao thức UDP", p_fig13_idx)
if p_133:
    doc.paragraphs[p_133_idx + 1].text = (
        "Giao thức gói tin người dùng (User Datagram Protocol - UDP, RFC 768) là giao thức phi kết nối (Connectionless), truyền các khối dữ liệu (datagram) độc lập mà không cần thiết lập kênh truyền thông trước [6]. UDP không đảm bảo dữ liệu đến đích, không kiểm soát thứ tự và không có cơ chế truyền lại khi mất gói. Bù lại, UDP có tiêu đề rất nhẹ (chỉ 8 bytes so với tối thiểu 20 bytes của TCP), không tốn độ trễ bắt tay 3 bước và không bị trễ do cơ chế truyền lại. Do đó, UDP rất thích hợp cho truyền tải âm thanh/video trực tuyến thời gian thực (VoIP, Video Streaming), nơi độ trễ thấp được ưu tiên hơn tính toàn vẹn tuyệt đối từng gói tin."
    )

# -------------------------------------------------------------
# 4. Update CHƯƠNG 2
# -------------------------------------------------------------
print("4. Updating CHƯƠNG 2...")
# 2.2.2 Nguyên lý lập trình Socket & Thuật toán
p_22_idx, p_22 = find_p(doc, "2.2. Xây dựng hệ thống Client-Server với TCP", p_fig15_idx)
p_222_idx, p_222 = find_p(doc, "2.2.2. Xử lý đa luồng và điều phối phiên", p_22_idx)

if p_222:
    # We change 2.2.2 to "2.2.2. Nguyên lý lập trình Socket và Thuật toán xây dựng chương trình"
    p_222.text = "2.2.2. Nguyên lý lập trình Socket và Thuật toán xây dựng chương trình"
    # Insert algorithms before p_222 + 1
    p_target_alg = doc.paragraphs[p_222_idx + 1]
    
    p_alg_srv = p_target_alg.insert_paragraph_before(
        "Thuật toán xây dựng chương trình Server (theo Giáo trình Lập trình mạng VKU [1]):\n"
        "Theo giáo trình Lập trình mạng của ThS. Huỳnh Công Pháp, một chương trình máy chủ TCP chuẩn mực được triển khai theo 6 bước tuần tự:\n"
        "• Bước 1: Khởi tạo đối tượng ServerSocket và gắn kết (bind) với một cổng xác định (port 5000) trên máy chủ: ServerSocket server = new ServerSocket(port);\n"
        "• Bước 2: Chờ và chấp nhận kết nối từ Client bằng phương thức chặn: Socket client = server.accept();\n"
        "• Bước 3: Lấy các luồng nhập/xuất gắn liền với kết nối socket: InputStreamReader/BufferedReader để đọc dữ liệu và OutputStreamWriter/PrintWriter để gửi dữ liệu.\n"
        "• Bước 4: Thực hiện giao tiếp: Lắng nghe yêu cầu từ client, xử lý logic nghiệp vụ, truy vấn CSDL MySQL và gửi gói tin phản hồi hoặc đẩy sự kiện về client.\n"
        "• Bước 5: Trong kiến trúc đa luồng, sau khi accept(), máy chủ chuyển giao đối tượng Socket cho một luồng làm việc riêng (ClientHandler) để xử lý độc lập, còn luồng chính lập tức quay lại Bước 2 để đón nhận client tiếp theo.\n"
        "• Bước 6: Đóng kênh truyền thông và giải phóng tài nguyên mạng: Đóng socket client khi kết thúc phiên; đóng ServerSocket khi dừng máy chủ.",
        style='Normal'
    )
    
    p_alg_cli = p_target_alg.insert_paragraph_before(
        "Thuật toán xây dựng chương trình Client (theo Giáo trình Lập trình mạng VKU [1]):\n"
        "Một chương trình máy trạm TCP được triển khai theo 4 bước chuẩn mực:\n"
        "• Bước 1: Tạo đối tượng Socket và khởi tạo kết nối tới máy chủ thông qua địa chỉ IP và số hiệu cổng đã biết: Socket socket = new Socket(serverIp, port);\n"
        "• Bước 2: Lấy các luồng nhập/xuất từ socket (getInputStream, getOutputStream), thiết lập bộ đệm đọc/ghi theo dòng văn bản UTF-8.\n"
        "• Bước 3: Thực hiện giao tiếp: Gửi gói tin yêu cầu lên server qua luồng xuất (println), đồng thời khởi chạy luồng nền độc lập (Background Worker Thread) để liên tục lắng nghe các gói tin phản hồi và sự kiện đẩy từ luồng nhập (readLine), cập nhật an toàn lên giao diện JavaFX bằng Platform.runLater().\n"
        "• Bước 4: Đóng kết nối: Đóng các luồng I/O và gọi socket.close() khi người dùng đăng xuất hoặc tắt ứng dụng.",
        style='Normal'
    )

print("Helper update step completed successfully.")
doc.save(r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx')
print("Saved temporary stage of docx.")
