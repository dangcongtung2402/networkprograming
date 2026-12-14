import sys
import re
import os
import docx
from docx.shared import Inches, Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH

sys.stdout.reconfigure(encoding='utf-8')

DOCX_PATH = 'bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx'
doc = docx.Document(DOCX_PATH)
print(f"Loaded {DOCX_PATH} with {len(doc.paragraphs)} paragraphs.")

def replace_image(p, img_path, width_inches=5.8):
    p.text = ''
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture(img_path, width=Inches(width_inches))

# Helper to find paragraph by exact start text
def find_p_idx(start_text, min_idx=0):
    for i in range(min_idx, len(doc.paragraphs)):
        if doc.paragraphs[i].text.strip().startswith(start_text):
            return i
    return -1

# ----------------------------------------------------------------------
# 1. Update Chapter 1: Topologies (Star vs Ring)
# ----------------------------------------------------------------------
print("\n--- Inserting Section 1.1.2 Topologies ---")
idx_112_old = find_p_idx('1.1.2. Địa chỉ IP, cổng và socket', min_idx=150)
print(f"Found '1.1.2. Địa chỉ IP, cổng và socket' at P{idx_112_old}")
target_p = doc.paragraphs[idx_112_old]

# Insert 1.1.2 Topologies section before target_p
h_topo = target_p.insert_paragraph_before('1.1.2. Các mô hình tô pô mạng trong lập trình mạng (Star, Ring, Bus, Mesh)', style='Heading 3')

p_topo1 = target_p.insert_paragraph_before(
    'Tô pô mạng (Network Topology) biểu diễn cấu trúc hình học và phương thức kết nối giữa các nút mạng (máy trạm, máy chủ và thiết bị chuyển mạch) tạo nên một hệ thống truyền thông [2]. Trong kỹ thuật lập trình mạng ứng dụng, việc phân tích tô pô giúp người phát triển xác định đúng kiến trúc socket, mô hình điều phối luồng và tối ưu hóa hiệu năng trao đổi thông điệp. Hai mô hình tô pô kinh điển trong mạng cục bộ gồm:\n'
    '• Mô hình hình vòng (Ring Topology): Các nút mạng được liên kết khép kín thành một vòng truyền thông, mỗi nút kết nối trực tiếp với đúng hai nút liền kề [2]. Dữ liệu truyền tuần tự theo một chiều duy nhất (hoặc hai chiều trong vòng kép) qua cơ chế thẻ bài (Token Ring). Mỗi nút vừa đóng vai trò trạm đầu cuối (host) vừa làm trạm tiếp sức (relay). Hạn chế lớn nhất của mô hình vòng là tính tổn thương trước sự cố (Single Point of Failure): một nút hoặc liên kết bị đứt sẽ làm tê liệt toàn bộ vòng mạng. Đồng thời độ trễ truyền thông tăng tích lũy theo số nút O(N), không thích hợp cho các ứng dụng socket thời gian thực.\n'
    '• Mô hình hình sao (Star Topology): Mọi máy trạm (Client) đều thiết lập liên kết truyền thông độc lập đến một thiết bị chuyển mạch trung tâm (Switch/Hub) hoặc máy chủ tập trung (Central Server) [2]. Ưu điểm vượt trội của mô hình hình sao là tính cách ly sự cố hoàn hảo (Fault Isolation): một máy trạm bị ngắt kết nối hoặc gặp sự cố socket hoàn toàn không làm gián đoạn các nút khác. Hệ thống dễ dàng mở rộng quy mô, kiểm soát phiên tập trung và đạt độ trễ truyền thông tối ưu O(1).',
    style='Normal'
)

p_topo2 = target_p.insert_paragraph_before(
    'Lựa chọn mô hình cho DiTuVippro: Ứng dụng DiTuVippro hoạt động trên mạng cục bộ (LAN) áp dụng hoàn toàn mô hình mạng hình sao (Star Topology). Trong mô hình này, máy chủ Java TCP Server đóng vai trò nút mạng trung tâm, lắng nghe và tiếp nhận các kết nối Socket độc lập từ các máy trạm Client qua Switch mạng LAN. Mô hình hình sao đảm bảo mỗi phiên làm việc sở hữu một kênh truyền full-duplex riêng biệt, giúp máy chủ quản lý phiên, định tuyến tin nhắn tức thì và đồng bộ tệp ảnh an toàn, tin cậy.',
    style='Normal'
)

# Insert Picture for Star vs Ring Topology
p_pic_topo = target_p.insert_paragraph_before('', style='Normal')
replace_image(p_pic_topo, 'bao-cao/so-do/topologies-star-ring.png', width_inches=5.8)

# Insert Caption
p_cap_topo = target_p.insert_paragraph_before('Hình 1.1. So sánh mô hình mạng hình sao (Star Topology) và hình vòng (Ring Topology)', style='VKU Figure')

p_exp_topo = target_p.insert_paragraph_before(
    'Hình 1.1 thể hiện sự tương phản giữa mô hình mạng hình sao (bên trái) và mô hình mạng hình vòng (bên phải). DiTuVippro tận dụng cấu trúc hình sao để duy trì các kênh Socket độc lập đến từng máy trạm.',
    style='Normal'
)

# Rename old 1.1.2 to 1.1.3
target_p.text = '1.1.3. Địa chỉ IP, cổng và socket'
print("Renamed 1.1.2 to 1.1.3.")

# ----------------------------------------------------------------------
# 2. Update TCP Handshake Diagram (Old Fig 1.1 -> Fig 1.2)
# ----------------------------------------------------------------------
print("\n--- Updating TCP Handshake (Fig 1.1 -> Fig 1.2) ---")
idx_cap_tcp = find_p_idx('Hình 1.1. Bắt tay TCP và trao đổi PING/PONG', min_idx=160)
print(f"Found TCP Handshake caption at P{idx_cap_tcp}")
doc.paragraphs[idx_cap_tcp].text = 'Hình 1.2. Bắt tay TCP và trao đổi PING/PONG'
replace_image(doc.paragraphs[idx_cap_tcp - 1], 'bao-cao/so-do/01-ket-noi.png', width_inches=5.2)

# ----------------------------------------------------------------------
# 3. Insert TCP Stream Framing Section in 1.3.1 (Fig 1.3)
# ----------------------------------------------------------------------
print("\n--- Inserting TCP Stream Framing (Fig 1.3) ---")
idx_132 = find_p_idx('1.3.2. Ghép yêu cầu với phản hồi', min_idx=idx_cap_tcp)
print(f"Found '1.3.2. Ghép yêu cầu với phản hồi' at P{idx_132}")
target_132 = doc.paragraphs[idx_132]

p_frame1 = target_132.insert_paragraph_before(
    'Đặc tính luồng byte và bài toán phân ranh giới gói tin (Framing):\n'
    'Tầng giao vận TCP cung cấp một luồng byte liên tục (Continuous Byte Stream), không bảo toàn ranh giới thông điệp của tầng ứng dụng [2], [4], [5]. Dữ liệu gửi qua socket là một chuỗi byte vô định hình; các lần gọi write() liên tiếp của ứng dụng có thể bị TCP gom lại trong cùng một phân đoạn mạng (hiện tượng dính gói - Sticky Packets do thuật toán Nagle), hoặc một bản tin JSON lớn (chứa chuỗi ảnh Base64) có thể bị phân mảnh thành nhiều gói tin nhỏ qua giao diện mạng Ethernet (hiện tượng xé gói - Packet Fragmentation).\n'
    'Để giải quyết triệt để vấn đề này, DiTuVippro áp dụng cơ chế phân định ranh giới khung bản tin bằng ký tự phân cách dòng (Delimiter-based Framing Protocol). Mỗi bản tin JSON sau khi được tuần tự hóa bằng thư viện Gson sẽ được bên gửi kết thúc bằng đúng một ký tự ngắt dòng \'\\n\' (mã ASCII 0x0A) thông qua phương thức PrintWriter.println() kết hợp flush(). Phía nhận sử dụng BufferedReader.readLine() để tích lũy dữ liệu trên bộ đệm socket cho đến khi phát hiện ký tự \'\\n\', đảm bảo trích xuất nguyên vẹn từng gói tin JSON độc lập trước khi chuyển giao cho bộ giải mã.',
    style='Normal'
)

p_pic_frame = target_132.insert_paragraph_before('', style='Normal')
replace_image(p_pic_frame, 'bao-cao/so-do/tcp-stream-framing.png', width_inches=5.8)

p_cap_frame = target_132.insert_paragraph_before('Hình 1.3. Cơ chế phân ranh giới gói tin (Framing) trên luồng byte TCP', style='VKU Figure')

p_exp_frame = target_132.insert_paragraph_before(
    'Hình 1.3 mô tả cơ chế tuần tự hóa bản tin JSON, đính kèm ký tự phân cách \'\\n\' tại bên gửi và giải thuật đọc từng dòng BufferedReader.readLine() tại bên nhận để khắc phục hiện tượng dính gói và xé gói.',
    style='Normal'
)

# ----------------------------------------------------------------------
# 4. Update Request ID Dispatching Diagram (Old Fig 1.2 -> Fig 1.4)
# ----------------------------------------------------------------------
print("\n--- Updating RequestId Dispatching (Fig 1.2 -> Fig 1.4) ---")
idx_cap_req = find_p_idx('Hình 1.2. Ghép phản hồi theo requestId trên một kết nối', min_idx=idx_132)
print(f"Found RequestId caption at P{idx_cap_req}")
doc.paragraphs[idx_cap_req].text = 'Hình 1.4. Ghép phản hồi theo requestId trên một kết nối'
replace_image(doc.paragraphs[idx_cap_req - 1], 'bao-cao/so-do/02-dieu-phoi.png', width_inches=5.2)

# ----------------------------------------------------------------------
# 5. Update Chapter 2 Deployment Diagram (Fig 2.1) & Insert Multi-threaded ServerSocket (Fig 2.2)
# ----------------------------------------------------------------------
print("\n--- Updating Deployment Diagram (Fig 2.1) & Inserting Multi-thread Socket (Fig 2.2) ---")
idx_cap_dep = find_p_idx('Hình 2.1. Kiến trúc triển khai ứng dụng trên ba máy', min_idx=idx_cap_req)
print(f"Found Fig 2.1 at P{idx_cap_dep}")
doc.paragraphs[idx_cap_dep].text = 'Hình 2.1. Kiến trúc triển khai ứng dụng trên ba máy trong mạng LAN'
replace_image(doc.paragraphs[idx_cap_dep - 1], 'bao-cao/so-do/03-kien-truc.png', width_inches=5.5)

# Insert Multi-threaded ServerSocket Section right after Fig 2.1 explanatory text
idx_222 = find_p_idx('2.2.2. Dữ liệu của phiên và dữ liệu lưu trữ', min_idx=idx_cap_dep)
target_222 = doc.paragraphs[idx_222]

p_mt1 = target_222.insert_paragraph_before(
    'Kiến trúc xử lý đa luồng ServerSocket và điều phối phiên thời gian thực:\n'
    'Để phục vụ đồng thời nhiều máy trạm trong mạng LAN mà không gây nghẽn kết nối, máy chủ DiTuVippro áp dụng mô hình kiến trúc ServerSocket đa luồng (Multi-threaded ServerSocket Architecture) [1], [2]. Quy trình vận hành bao gồm:\n'
    '• Luồng lắng nghe (Main Acceptor Thread): Khởi tạo ServerSocket(8080) và duy trì vòng lặp vô hạn while(running) với phương thức serverSocket.accept() bị chặn chờ kết nối. Khi bắt tay 3 bước TCP thành công, accept() trả về một đối tượng Socket độc lập đại diện cho kênh truyền riêng với client đó.\n'
    '• Luồng phục vụ riêng biệt (Worker Thread - ClientHandler): Máy chủ lập tức bọc Socket vào một đối tượng ClientHandler và ủy thác cho ThreadPoolExecutor thực thi trên một tuyến đoạn (Thread) độc lập. Luồng chính ngay lập tức quay lại đón nhận kết nối tiếp theo.\n'
    '• Điều phối phiên và chuyển tiếp tin tức thời: Sau khi xác thực, ClientHandler đăng ký định danh người dùng vào ConcurrentHashMap<String, ClientHandler> do OnlineUserManager quản lý. Khi Client A gửi tin nhắn cho Client B, ClientHandler của A tra cứu handler của B trong bảng phiên và ghi trực tiếp chuỗi JSON xuống OutputStream của B một cách an toàn đa luồng (Thread-safe), không yêu cầu client phải thăm dò (polling).',
    style='Normal'
)

p_pic_mt = target_222.insert_paragraph_before('', style='Normal')
replace_image(p_pic_mt, 'bao-cao/so-do/kien-truc-multithread-socket.png', width_inches=5.8)

p_cap_mt = target_222.insert_paragraph_before('Hình 2.2. Kiến trúc xử lý đa luồng ServerSocket và điều phối phiên thời gian thực', style='VKU Figure')

p_exp_mt = target_222.insert_paragraph_before(
    'Hình 2.2 mô tả quy trình tiếp nhận kết nối của ServerSocket trên luồng chính, phân phối sang các luồng công nhân ClientHandler và tra cứu phiên an toàn qua ConcurrentHashMap để phát tán thông điệp trực tiếp.',
    style='Normal'
)

# ----------------------------------------------------------------------
# 6. Update Section 2.3: Overall Use Case (Fig 2.3) & Insert Granular Use Cases (Fig 2.4, Fig 2.5)
# ----------------------------------------------------------------------
print("\n--- Updating Use Cases (Fig 2.3, Fig 2.4, Fig 2.5) ---")
idx_cap_uc_old = find_p_idx('Hình 2.2. Biểu đồ ca sử dụng tổng quát', min_idx=idx_222)
print(f"Found old Fig 2.2 (Overall UC) at P{idx_cap_uc_old}")
doc.paragraphs[idx_cap_uc_old].text = 'Hình 2.3. Biểu đồ ca sử dụng tổng quát của hệ thống DiTuVippro'
replace_image(doc.paragraphs[idx_cap_uc_old - 1], 'bao-cao/so-do/04-use-case.png', width_inches=5.8)

# Expand Section 2.3.1 text before Fig 2.3
p_actor_exp = doc.paragraphs[idx_cap_uc_old - 2]
p_actor_exp.text = (
    'Hệ thống DiTuVippro phân định quyền hạn thông qua 3 nhóm tác nhân chính:\n'
    '• Khách vãng lai (Guest): Người dùng chưa xác thực, chỉ được phép thực hiện các thao tác khởi tạo phiên như Đăng ký tài khoản (UC01), Đăng nhập và mở Socket TCP (UC02), và Kiểm tra kết nối Ping/Pong (UC03).\n'
    '• Người dùng hệ thống (Authenticated User / Bạn bè): Đã xác thực thành công và sở hữu phiên kết nối TCP trực tiếp với máy chủ. Được quyền thực hiện các ca sử dụng cốt lõi: Quản lý hồ sơ và đổi avatar (UC05), Tìm kiếm bạn bè trong mạng LAN (UC06), Gửi và xử lý lời mời kết bạn (UC07), Xem trạng thái trực tuyến (UC08), Đăng bài viết kèm ảnh Base64 (UC09), Xem bảng tin đồng bộ (UC10), Tương tác bình luận và thích bài viết (UC11), Nhắn tin riêng 1-1 (UC12), Trò chuyện nhóm LAN (UC13), Gửi tệp nhị phân đính kèm (UC14), và Thiết lập cuộc gọi thoại VoIP (UC15).\n'
    '• Quản trị viên nhóm (Group Admin): Kế thừa toàn bộ quyền của Người dùng, đồng thời có thêm quyền quản trị trong nhóm do mình khởi tạo: Thêm thành viên mới (UC16) và Xóa thành viên khỏi nhóm chat (UC17).'
)

# Insert Detailed Sub-Use Cases before 2.3.2 (which will become 2.3.4)
idx_232_old = find_p_idx('2.3.2. Đặc tả ca sử dụng chia sẻ ảnh', min_idx=idx_cap_uc_old)
target_232 = doc.paragraphs[idx_232_old]

# Sub-use case 1: Auth & LAN Friends
h_uc_auth = target_232.insert_paragraph_before('2.3.2. Biểu đồ ca sử dụng chi tiết Phân hệ Xác thực và Bạn bè mạng LAN', style='Heading 3')
p_uc_auth_txt = target_232.insert_paragraph_before(
    'Phân hệ Xác thực và Bạn bè mạng LAN bao gồm các ca sử dụng quản lý danh tính và liên kết xã hội giữa các sinh viên trong mạng nội bộ. Sau khi đăng nhập thành công, socket TCP được xác lập định danh cố định, cho phép người dùng tìm kiếm tài khoản theo IP/tên, gửi lời mời kết bạn và nhận các sự kiện đẩy thời gian thực (Push Notifications) khi bạn bè đăng nhập hoặc chấp nhận kết nối.',
    style='Normal'
)
p_pic_uc_auth = target_232.insert_paragraph_before('', style='Normal')
replace_image(p_pic_uc_auth, 'bao-cao/so-do/usecase-auth-friends.png', width_inches=5.8)
p_cap_uc_auth = target_232.insert_paragraph_before('Hình 2.4. Biểu đồ ca sử dụng chi tiết: Phân hệ Xác thực và Quản lý Bạn bè mạng LAN', style='VKU Figure')

# Sub-use case 2: Feed & Real-time Chat
h_uc_chat = target_232.insert_paragraph_before('2.3.3. Biểu đồ ca sử dụng chi tiết Phân hệ Bảng tin và Nhắn tin thời gian thực', style='Heading 3')
p_uc_chat_txt = target_232.insert_paragraph_before(
    'Phân hệ Bảng tin và Nhắn tin thời gian thực thể hiện các tính năng trao đổi dữ liệu đa phương tiện cốt lõi. Bài viết chia sẻ ảnh được mã hóa Base64 trước khi đóng gói JSON truyền qua TCP. Các luồng trò chuyện 1-1 và trò chuyện nhóm LAN hỗ trợ gửi tệp đính kèm, cập nhật mốc đã xem (Seen) và thiết lập cuộc gọi thoại trực tiếp với các khung âm thanh PCM truyền liên tục qua socket.',
    style='Normal'
)
p_pic_uc_chat = target_232.insert_paragraph_before('', style='Normal')
replace_image(p_pic_uc_chat, 'bao-cao/so-do/usecase-chat-multimedia.png', width_inches=5.8)
p_cap_uc_chat = target_232.insert_paragraph_before('Hình 2.5. Biểu đồ ca sử dụng chi tiết: Phân hệ Bảng tin và Nhắn tin thời gian thực', style='VKU Figure')

# Rename old 2.3.2 -> 2.3.4 and 2.3.3 -> 2.3.5
target_232.text = '2.3.4. Đặc tả ca sử dụng chia sẻ ảnh'
idx_233_old = find_p_idx('2.3.3. Đặc tả ca sử dụng gửi tin nhắn', min_idx=idx_232_old)
doc.paragraphs[idx_233_old].text = '2.3.5. Đặc tả ca sử dụng gửi tin nhắn'
print("Renamed 2.3.2 to 2.3.4 and 2.3.3 to 2.3.5.")

# ----------------------------------------------------------------------
# 7. Update All Remaining Diagrams in Chapter 2
# ----------------------------------------------------------------------
print("\n--- Updating Remaining Diagrams in Chapter 2 ---")
ch2_diagram_updates = [
    ('Hình 2.3. Biểu đồ hoạt động đăng bài có ảnh', 'Hình 2.6. Biểu đồ hoạt động đăng bài có ảnh', 'bao-cao/so-do/06-dang-anh.png', 5.2),
    ('Hình 2.4. Biểu đồ hoạt động xóa thành viên', 'Hình 2.7. Biểu đồ hoạt động xóa thành viên khỏi nhóm', 'bao-cao/so-do/09-nhom.png', 5.2),
    ('Hình 2.5. Biểu đồ hoạt động khi luồng đọc kết thúc', 'Hình 2.8. Biểu đồ hoạt động khi luồng đọc Socket kết thúc hoặc ngắt kết nối', 'bao-cao/so-do/13-mat-ket-noi.png', 5.2),
    ('Hình 2.6. Biểu đồ trình tự đăng nhập', 'Hình 2.9. Biểu đồ trình tự đăng nhập và xác thực BCrypt qua Socket', 'bao-cao/so-do/05-dang-nhap.png', 5.5),
    ('Hình 2.7. Biểu đồ trình tự kết bạn giữa hai tài khoản', 'Hình 2.10. Biểu đồ trình tự gửi và chấp nhận lời mời kết bạn', 'bao-cao/so-do/14-ban-be.png', 5.5),
    ('Hình 2.8. Biểu đồ trình tự tải ảnh theo mã bài viết', 'Hình 2.11. Biểu đồ trình tự tải ảnh từ bảng tin theo mã bài viết', 'bao-cao/so-do/07-xem-anh.png', 5.5),
    ('Hình 2.9. Biểu đồ trình tự gửi tin và xác nhận đã xem', 'Hình 2.12. Biểu đồ trình tự gửi tin nhắn và thông báo đã xem', 'bao-cao/so-do/08-chat.png', 5.5),
    ('Hình 2.10. Biểu đồ trình tự cuộc gọi thoại trực tiếp', 'Hình 2.13. Biểu đồ trình tự báo hiệu và truyền âm thanh cuộc gọi thoại trực tiếp', 'bao-cao/so-do/12-goi-thoai.png', 5.5),
    ('Hình 2.11. Biểu đồ trạng thái của một phiên TCP ở máy chủ', 'Hình 2.14. Biểu đồ trạng thái của một phiên kết nối TCP ở máy chủ', 'bao-cao/so-do/15-trang-thai-phien.png', 5.5),
    ('Hình 2.12. Biểu đồ trạng thái lời mời kết bạn', 'Hình 2.15. Biểu đồ trạng thái lời mời kết bạn qua mạng LAN', 'bao-cao/so-do/16-trang-thai-loi-moi.png', 5.2),
    ('Hình 2.13. Quan hệ giữa người dùng, bài viết, bình luận và lượt thích', 'Hình 2.16. Quan hệ giữa người dùng, bài viết, bình luận và lượt thích', 'bao-cao/so-do/10-csdl-xa-hoi.png', 5.5),
    ('Hình 2.14. Quan hệ giữa hội thoại, thành viên, tin nhắn và tệp', 'Hình 2.17. Quan hệ giữa hội thoại, thành viên, tin nhắn và tệp', 'bao-cao/so-do/11-csdl-chat.png', 5.5),
    ('Hình 2.15. Thông báo lời mời kết bạn trong tài khoản người nhận', 'Hình 2.18. Thông báo lời mời kết bạn trong tài khoản người nhận', None, None),
]

for old_caption, new_caption, img_file, w in ch2_diagram_updates:
    idx = find_p_idx(old_caption, min_idx=idx_233_old)
    if idx != -1:
        doc.paragraphs[idx].text = new_caption
        if img_file and os.path.exists(img_file):
            replace_image(doc.paragraphs[idx - 1], img_file, width_inches=w)
        print(f"Updated: {old_caption} -> {new_caption}")
    else:
        print(f"WARNING: Could not find caption {old_caption}")

# ----------------------------------------------------------------------
# 8. Update Table of Figures (DANH MỤC HÌNH ẢNH)
# ----------------------------------------------------------------------
print("\n--- Updating Table of Figures (DANH MỤC HÌNH ẢNH) ---")
idx_lof = find_p_idx('DANH MỤC HÌNH ẢNH')
idx_lot = find_p_idx('DANH MỤC BẢNG BIỂU')
print(f"DANH MỤC HÌNH ẢNH from P{idx_lof} to P{idx_lot}")

new_figures_list = [
    ("Hình 1.1. So sánh mô hình mạng hình sao (Star Topology) và hình vòng (Ring Topology)", "2"),
    ("Hình 1.2. Bắt tay TCP và trao đổi PING/PONG", "3"),
    ("Hình 1.3. Cơ chế phân ranh giới gói tin (Framing) trên luồng byte TCP", "5"),
    ("Hình 1.4. Ghép phản hồi theo requestId trên một kết nối", "6"),
    ("Hình 2.1. Kiến trúc triển khai ứng dụng trên ba máy trong mạng LAN", "11"),
    ("Hình 2.2. Kiến trúc xử lý đa luồng ServerSocket và điều phối phiên thời gian thực", "12"),
    ("Hình 2.3. Biểu đồ ca sử dụng tổng quát của hệ thống DiTuVippro", "13"),
    ("Hình 2.4. Biểu đồ ca sử dụng chi tiết: Phân hệ Xác thực và Quản lý Bạn bè mạng LAN", "14"),
    ("Hình 2.5. Biểu đồ ca sử dụng chi tiết: Phân hệ Bảng tin và Nhắn tin thời gian thực", "15"),
    ("Hình 2.6. Biểu đồ hoạt động đăng bài có ảnh", "16"),
    ("Hình 2.7. Biểu đồ hoạt động xóa thành viên khỏi nhóm", "17"),
    ("Hình 2.8. Biểu đồ hoạt động khi luồng đọc Socket kết thúc hoặc ngắt kết nối", "18"),
    ("Hình 2.9. Biểu đồ trình tự đăng nhập và xác thực BCrypt qua Socket", "19"),
    ("Hình 2.10. Biểu đồ trình tự gửi và chấp nhận lời mời kết bạn", "20"),
    ("Hình 2.11. Biểu đồ trình tự tải ảnh từ bảng tin theo mã bài viết", "21"),
    ("Hình 2.12. Biểu đồ trình tự gửi tin nhắn và thông báo đã xem", "22"),
    ("Hình 2.13. Biểu đồ trình tự báo hiệu và truyền âm thanh cuộc gọi thoại trực tiếp", "23"),
    ("Hình 2.14. Biểu đồ trạng thái của một phiên kết nối TCP ở máy chủ", "24"),
    ("Hình 2.15. Biểu đồ trạng thái lời mời kết bạn qua mạng LAN", "25"),
    ("Hình 2.16. Quan hệ giữa người dùng, bài viết, bình luận và lượt thích", "26"),
    ("Hình 2.17. Quan hệ giữa hội thoại, thành viên, tin nhắn và tệp", "27"),
    ("Hình 2.18. Thông báo lời mời kết bạn trong tài khoản người nhận", "29"),
    ("Hình 3.1. Màn hình cấu hình kết nối và đăng nhập", "34"),
    ("Hình 3.2. Hồ sơ tài khoản B sau khi đăng nhập", "35"),
    ("Hình 3.3. Tài khoản A trong danh sách bạn bè của B", "35"),
    ("Hình 3.4. Bài đăng có ảnh của A trên bảng tin của B", "36"),
    ("Hình 3.5. Lịch sử hội thoại của B sau khi kết nối lại", "37"),
]

# Clear existing entries between idx_lof and idx_lot
# Replace existing paragraphs or insert as needed
existing_fig_ps = idx_lot - idx_lof - 1
print(f"Existing LOF paragraphs: {existing_fig_ps}, New entries: {len(new_figures_list)}")

# We can adjust the paragraphs
for k, (name, pg) in enumerate(new_figures_list):
    target_idx = idx_lof + 1 + k
    line_text = f"{name}\t{pg}"
    if target_idx < idx_lot:
        doc.paragraphs[target_idx].text = line_text
        doc.paragraphs[target_idx].style = 'toc 1'
    else:
        # insert before idx_lot
        p_new = doc.paragraphs[idx_lot].insert_paragraph_before(line_text, style='toc 1')

# ----------------------------------------------------------------------
# 9. Update Table of Contents (MỤC LỤC)
# ----------------------------------------------------------------------
print("\n--- Updating Table of Contents (MỤC LỤC) ---")
idx_toc_112 = find_p_idx('1.1.2. Địa chỉ IP, cổng và socket', min_idx=25)
if idx_toc_112 != -1 and idx_toc_112 < idx_lof:
    print(f"Updating TOC at P{idx_toc_112}")
    # Insert 1.1.2 Topologies before 1.1.3
    p_toc_topo = doc.paragraphs[idx_toc_112].insert_paragraph_before('1.1.2. Các mô hình tô pô mạng trong lập trình mạng\t1', style='toc 2')
    doc.paragraphs[idx_toc_112].text = '1.1.3. Địa chỉ IP, cổng và socket\t2'

idx_toc_232 = find_p_idx('2.3.2. Đặc tả ca sử dụng chia sẻ ảnh', min_idx=25)
if idx_toc_232 != -1 and idx_toc_232 < idx_lof:
    print(f"Updating TOC at P{idx_toc_232}")
    doc.paragraphs[idx_toc_232].insert_paragraph_before('2.3.2. Biểu đồ ca sử dụng chi tiết Phân hệ Xác thực và Bạn bè\t14', style='toc 2')
    doc.paragraphs[idx_toc_232].insert_paragraph_before('2.3.3. Biểu đồ ca sử dụng chi tiết Phân hệ Bảng tin và Nhắn tin\t15', style='toc 2')
    doc.paragraphs[idx_toc_232].text = '2.3.4. Đặc tả ca sử dụng chia sẻ ảnh\t16'

idx_toc_233 = find_p_idx('2.3.3. Đặc tả ca sử dụng gửi tin nhắn', min_idx=25)
if idx_toc_233 != -1 and idx_toc_233 < idx_lof:
    doc.paragraphs[idx_toc_233].text = '2.3.5. Đặc tả ca sử dụng gửi tin nhắn\t16'

doc.save(DOCX_PATH)
print("\n=== FINISHED ALL UPDATES SUCCESSFULLY! ===")
