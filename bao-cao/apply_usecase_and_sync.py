import sys
import os
import docx
from docx.shared import Inches
from docx.oxml import parse_xml
from docx.oxml.ns import nsdecls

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

# Find Section 2.4
p_24_idx, p_24 = find_p(doc, "2.4. Đặc tả ca sử dụng", 250)
p_25_idx, p_25 = find_p(doc, "2.5. Biểu đồ hoạt động", p_24_idx)

print(f"Section 2.4 found at P{p_24_idx}, Section 2.5 found at P{p_25_idx}")

# Data for 5 Use Cases
uc1_data = [
    ["Thành phần", "Nội dung chi tiết"],
    ["Tên Use Case", "UC-01 / UC-02: Đăng ký tài khoản và Đăng nhập hệ thống"],
    ["Tác nhân chính", "Người dùng khách (Guest / Unauthenticated Client)"],
    ["Mô tả tóm tắt", "Cho phép người dùng tạo tài khoản mới với mật khẩu mã hóa an toàn bằng BCrypt, hoặc xác thực thông tin đăng nhập để thiết lập phiên làm việc (Session) với máy chủ qua kết nối TCP Socket."],
    ["Tiền điều kiện", "Client đã kết nối Socket TCP thành công tới IP và cổng ServerSocket (port 5000); chưa xác thực phiên."],
    ["Luồng sự kiện chính", "1. Client gửi bản tin Packet JSON loại REGISTER hoặc LOGIN kèm thông tin credentials.\n2. Server tiếp nhận bản tin, AuthService kiểm tra tính hợp lệ của dữ liệu.\n3. Server truy vấn CSDL MySQL, kiểm tra trùng lặp hoặc so khớp mã băm mật khẩu BCrypt.\n4. Server sinh token phiên, gắn kết socket của client vào OnlineUserManager (ConcurrentHashMap).\n5. Server phản hồi bản tin SUCCESS kèm thông tin người dùng và token phiên.\n6. Client lưu token, chuyển sang giao diện chính (MainView)."],
    ["Luồng ngoại lệ", "• Tên đăng nhập đã tồn tại: Server trả lỗi USERNAME_EXISTS.\n• Sai tài khoản hoặc mật khẩu: Server trả lỗi INVALID_CREDENTIALS.\n• Mất kết nối Socket: Client hiển thị thông báo lỗi mạng và yêu cầu kết nối lại."],
    ["Hậu điều kiện", "Người dùng được xác thực danh tính, phiên TCP được ghi nhận ở trạng thái trực tuyến (USER_ONLINE) và sẵn sàng thực hiện các chức năng tiếp theo."]
]

uc2_data = [
    ["Thành phần", "Nội dung chi tiết"],
    ["Tên Use Case", "UC-03 / UC-04: Quản lý bạn bè (Tìm kiếm, Gửi lời mời và Kết bạn)"],
    ["Tác nhân chính", "Người dùng đã đăng nhập (Authenticated User)"],
    ["Mô tả tóm tắt", "Cho phép người dùng tìm kiếm bạn bè theo tên/username, gửi yêu cầu kết bạn, chấp nhận hoặc từ chối lời mời kết bạn từ người khác để tạo quan hệ hai chiều."],
    ["Tiền điều kiện", "Cả hai người dùng đều đã có tài khoản trên hệ thống; người thao tác đã đăng nhập và có token phiên hợp lệ."],
    ["Luồng sự kiện chính", "1. Người dùng A tìm kiếm người dùng B và nhấn 'Kết bạn' (gửi Packet SEARCH_USERS, SEND_FRIEND_REQUEST).\n2. Server tiếp nhận, kiểm tra quan hệ trong bảng friendships của MySQL.\n3. Server lưu bản ghi quan hệ bạn bè với trạng thái PENDING.\n4. Nếu người dùng B đang trực tuyến (Online), Server chủ động đẩy sự kiện NEW_FRIEND_REQUEST tới Socket của B.\n5. Người dùng B nhận thông báo, chọn 'Chấp nhận' (gửi ACCEPT_FRIEND_REQUEST).\n6. Server cập nhật trạng thái ACCEPTED trong CSDL và phát thông báo FRIEND_ACCEPTED tới cả hai Socket A và B.\n7. Cả hai Client cập nhật danh sách bạn bè hiển thị trên giao diện."],
    ["Luồng ngoại lệ", "• Đã gửi lời mời trước đó hoặc đã là bạn bè: Server trả lỗi ALREADY_FRIENDS.\n• Người nhận từ chối lời mời: Server cập nhật trạng thái REJECTED trong CSDL."],
    ["Hậu điều kiện", "Quan hệ bạn bè hai chiều được xác lập; hai người dùng có thể xem bài đăng bảng tin của nhau và khởi tạo hội thoại chat riêng."]
]

uc3_data = [
    ["Thành phần", "Nội dung chi tiết"],
    ["Tên Use Case", "UC-05: Đăng bài viết chia sẻ hình ảnh lên Bảng tin"],
    ["Tác nhân chính", "Người dùng đã đăng nhập (Author) và Bạn bè (Friends)"],
    ["Mô tả tóm tắt", "Cho phép tác giả đăng tải bài viết kèm hình ảnh lên bảng tin; hình ảnh được mã hóa Base64 truyền qua Socket, lưu trữ nhị phân trên máy chủ; bạn bè có thể xem bài và tương tác thích/bình luận."],
    ["Tiền điều kiện", "Tác giả đã đăng nhập; tệp ảnh đọc được tại máy client và có định dạng hợp lệ (PNG, JPG)."],
    ["Luồng sự kiện chính", "1. Tác giả chọn ảnh, nhập nội dung mô tả và nhấn 'Đăng bài'.\n2. Client mã hóa ảnh thành chuỗi Base64, đóng gói Packet CREATE_POST gửi qua kết nối TCP.\n3. Server tiếp nhận, giải mã Base64, tạo mã băm tên tệp duy nhất và lưu tệp nhị phân vào thư mục server-data/posts.\n4. Server ghi bản ghi bài viết và liên kết tệp vào bảng posts trong CSDL MySQL.\n5. Server phản hồi bản tin CREATE_POST_SUCCESS kèm chi tiết bài viết cho tác giả.\n6. Khi bạn bè truy cập Bảng tin (gửi GET_FEED), Server lọc các bài viết từ bạn bè, trả về danh sách bài; Client tải ảnh chi tiết qua Packet GET_POST_IMAGE."],
    ["Luồng ngoại lệ", "• Kích thước tệp vượt quá ngưỡng cho phép (10MB): Server từ chối và trả lỗi FILE_TOO_LARGE.\n• Người xem không có quan hệ bạn bè với tác giả: Server từ chối cung cấp dữ liệu ảnh."],
    ["Hậu điều kiện", "Bài viết hiển thị thành công trên bảng tin của tác giả và toàn bộ bạn bè; dữ liệu ảnh được lưu trữ an toàn trên đĩa cứng máy chủ."]
]

uc4_data = [
    ["Thành phần", "Nội dung chi tiết"],
    ["Tên Use Case", "UC-06 / UC-07: Nhắn tin thời gian thực và Truyền tệp đính kèm"],
    ["Tác nhân chính", "Người gửi (Sender) và Các thành viên hội thoại (Receivers)"],
    ["Mô tả tóm tắt", "Hỗ trợ trao đổi tin nhắn văn bản tức thời và tệp đính kèm đa phương tiện trong hội thoại cá nhân (1-1) hoặc hội thoại nhóm (Group Chat)."],
    ["Tiền điều kiện", "Người gửi đã xác thực phiên và là thành viên hợp lệ của cuộc hội thoại."],
    ["Luồng sự kiện chính", "1. Người gửi nhập nội dung tin nhắn (hoặc đính kèm tệp Base64) và nhấn 'Gửi' (Packet SEND_MESSAGE).\n2. Server tiếp nhận, kiểm tra tư cách thành viên trong bảng conversation_members.\n3. Nếu có tệp, Server lưu tệp vào server-data/attachments và tạo bản ghi files.\n4. Server ghi nội dung tin nhắn vào bảng messages trong MySQL và gửi phản hồi xác nhận cho người gửi.\n5. Server duyệt danh sách thành viên hội thoại: với mỗi thành viên đang trực tuyến trong OnlineUserManager, Server đẩy ngay lập tức bản tin NEW_MESSAGE xuống Socket của họ.\n6. Client bên nhận hiển thị tin nhắn mới, phát âm báo và tự động gửi Packet MARK_AS_READ.\n7. Server cập nhật bảng message_receipts và gửi thông báo MESSAGE_SEEN lại cho người gửi."],
    ["Luồng ngoại lệ", "• Người nhận ngoại tuyến: Tin nhắn vẫn lưu an toàn trong MySQL, người nhận sẽ xem lại đầy đủ lịch sử khi đăng nhập lại (GET_MESSAGES).\n• Người gửi không thuộc hội thoại: Server từ chối xử lý và trả lỗi ACCESS_DENIED."],
    ["Hậu điều kiện", "Tin nhắn và tệp đính kèm được lưu trữ bền vững; các bên tham gia cập nhật đúng trạng thái đã gửi/đã xem."]
]

uc5_data = [
    ["Thành phần", "Nội dung chi tiết"],
    ["Tên Use Case", "UC-08: Thực hiện cuộc gọi thoại trực tiếp (VoIP)"],
    ["Tác nhân chính", "Người gọi (Caller) và Người nhận cuộc gọi (Callee)"],
    ["Mô tả tóm tắt", "Cho phép hai người dùng thiết lập phiên đàm thoại âm thanh trực tiếp (VoIP 1-1) qua mạng LAN, truyền tín hiệu báo hiệu (Call Signaling) và các khung dữ liệu âm thanh PCM qua Socket TCP."],
    ["Tiền điều kiện", "Cả hai người dùng đều đang trực tuyến và có quan hệ bạn bè; thiết bị âm thanh (Micro, Loa) sẵn sàng."],
    ["Luồng sự kiện chính", "1. Người gọi nhấn biểu tượng 'Gọi thoại' (gửi Packet CALL_START_DIRECT).\n2. Server kiểm tra trạng thái của người nhận trong OnlineUserManager.\n3. Server chuyển tiếp bản tin INCOMING_CALL kèm mã phòng gọi (callId) tới Socket của người nhận.\n4. Chuông điện thoại đổ ở máy người nhận; người nhận nhấn 'Trả lời' (gửi CALL_ACCEPT).\n5. Server thông báo CALL_CONNECTED cho cả hai máy trạm.\n6. Hai bên kích hoạt luồng thu âm thanh (TargetDataLine) và phát âm thanh (SourceDataLine), đóng gói các khung PCM (Base64) gửi qua Socket (Packet CALL_AUDIO_FRAME); Server tiếp sức (relay) luồng âm thanh hai chiều.\n7. Khi một bên kết thúc cuộc gọi (CALL_END), Server thông báo đóng phiên gọi và giải phóng đường âm thanh."],
    ["Luồng ngoại lệ", "• Người nhận đang trong cuộc gọi khác: Server trả lỗi USER_BUSY.\n• Người nhận từ chối cuộc gọi: Server gửi CALL_REJECTED tới người gọi.\n• Quá thời gian chờ (Timeout 30s): Server tự động hủy cuộc gọi."],
    ["Hậu điều kiện", "Phiên đàm thoại thoại kết thúc sạch sẽ, không rò rỉ luồng xử lý âm thanh hay tài nguyên mạng."]
]

# We delete existing content between p_24 and p_25, then insert the 5 subsections and tables
# In doc.paragraphs, find paragraphs from p_24_idx + 1 up to p_25_idx - 1
print(f"Replacing paragraphs in Section 2.4 between P{p_24_idx} and P{p_25_idx}...")
# Remove old tables 5 and 6
# Tables in doc.tables: Table 5 and Table 6
# Let's inspect which tables are in section 2.4
tbl_dang_anh = doc.tables[4] # Table 5
tbl_gui_tin = doc.tables[5]   # Table 6

# Remove their XML elements
tbl_dang_anh._tbl.getparent().remove(tbl_dang_anh._tbl)
tbl_gui_tin._tbl.getparent().remove(tbl_gui_tin._tbl)
print("Removed old Table 5 and Table 6 XML elements.")

# Remove paragraphs between p_24_idx and p_25_idx
# Note: Since removing changes indexing, we collect them first
paras_to_remove = []
for i in range(p_24_idx + 1, p_25_idx):
    paras_to_remove.append(doc.paragraphs[i])

for p in paras_to_remove:
    p._p.getparent().remove(p._p)

print(f"Removed {len(paras_to_remove)} old paragraphs in Section 2.4.")

# Now insert the 5 new subsections before p_25 (which is "2.5. Biểu đồ hoạt động")
target_before = p_25

def add_uc_section(sec_title, tbl_caption, uc_data):
    p_h = target_before.insert_paragraph_before(sec_title, style='Heading 3')
    p_tbl = target_before.insert_paragraph_before(tbl_caption, style='VKU Table')
    # create table before target_before
    create_table_before(doc, target_before, uc_data)
    p_sp = target_before.insert_paragraph_before('', style='Normal')

add_uc_section("2.4.1. Đặc tả Use Case Đăng ký và Đăng nhập hệ thống", "Bảng 2.3. Đặc tả Use Case Đăng ký và Đăng nhập hệ thống", uc1_data)
add_uc_section("2.4.2. Đặc tả Use Case Quản lý Bạn bè (Tìm kiếm và Kết bạn)", "Bảng 2.4. Đặc tả Use Case Quản lý Bạn bè (Tìm kiếm và Kết bạn)", uc2_data)
add_uc_section("2.4.3. Đặc tả Use Case Đăng bài viết chia sẻ hình ảnh lên Bảng tin", "Bảng 2.5. Đặc tả Use Case Đăng bài viết chia sẻ hình ảnh lên Bảng tin", uc3_data)
add_uc_section("2.4.4. Đặc tả Use Case Nhắn tin thời gian thực và Truyền tệp đính kèm", "Bảng 2.6. Đặc tả Use Case Nhắn tin thời gian thực và Truyền tệp đính kèm", uc4_data)
add_uc_section("2.4.5. Đặc tả Use Case Thực hiện cuộc gọi thoại trực tiếp (VoIP)", "Bảng 2.7. Đặc tả Use Case Thực hiện cuộc gọi thoại trực tiếp (VoIP)", uc5_data)

print("Inserted 5 new Use Case specification subsections and tables successfully!")

# Update downstream table captions in Chapter 2
for p in doc.paragraphs:
    if p.text.strip() == "Bảng 2.5. Các trường của Packet":
        p.text = "Bảng 2.8. Các trường của Packet"
    elif p.text.strip() == "Bảng 2.6. Giới hạn theo đường xử lý":
        p.text = "Bảng 2.9. Giới hạn theo đường xử lý"
    elif p.text.strip() == "Bảng 2.7. Từ điều khiển trên màn hình đến thông điệp mạng":
        p.text = "Bảng 2.10. Từ điều khiển trên màn hình đến thông điệp mạng"

doc.save(r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx')
print("Saved after Use Case update.")
