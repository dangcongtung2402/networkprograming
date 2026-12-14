import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')

DOCX_SRC = r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx'
doc = docx.Document(DOCX_SRC)
print(f"Loaded {DOCX_SRC} with {len(doc.paragraphs)} paragraphs.")

def find_p(doc, text_prefix, start_idx=0):
    for i in range(start_idx, len(doc.paragraphs)):
        if doc.paragraphs[i].text.strip().startswith(text_prefix):
            return i, doc.paragraphs[i]
    return -1, None

# -------------------------------------------------------------
# 1. Update DANH MỤC HÌNH ẢNH
# -------------------------------------------------------------
p_dm_hinh_idx, _ = find_p(doc, "DANH MỤC HÌNH ẢNH", 100)
p_dm_bang_idx, _ = find_p(doc, "DANH MỤC BẢNG BIỂU", p_dm_hinh_idx)

print(f"DANH MỤC HÌNH ẢNH at P{p_dm_hinh_idx}, DANH MỤC BẢNG BIỂU at P{p_dm_bang_idx}")

# Remove old figure toc entries between p_dm_hinh_idx and p_dm_bang_idx
paras_to_remove = []
for i in range(p_dm_hinh_idx + 1, p_dm_bang_idx):
    if doc.paragraphs[i].text.strip():
        paras_to_remove.append(doc.paragraphs[i])

for p in paras_to_remove:
    p._p.getparent().remove(p._p)

print(f"Removed {len(paras_to_remove)} old figure entries.")

# Re-locate p_dm_bang_idx
p_dm_bang_idx, p_dm_bang = find_p(doc, "DANH MỤC BẢNG BIỂU", p_dm_hinh_idx)

# New figure entries
figures_list = [
    ("Hình 1.1. Vị trí của Socket trong mô hình TCP/IP, trích từ giáo trình [1]", "2"),
    ("Hình 1.2. So sánh mô hình mạng hình sao (Star Topology) và hình vòng (Ring Topology)", "3"),
    ("Hình 1.3. Kênh kết nối giữa Client và Server qua hai Socket, trích từ giáo trình [1]", "3"),
    ("Hình 1.4. Bắt tay TCP và trao đổi PING/PONG trong DiTuVippro", "4"),
    ("Hình 1.5. Phân ranh giới bản tin JSON trên luồng byte TCP", "5"),
    ("Hình 1.6. Ghép phản hồi theo requestId trên một kết nối", "6"),
    ("Hình 2.1. Kiến trúc triển khai ứng dụng trên ba máy", "10"),
    ("Hình 2.2. Mô hình server đa luồng, trích từ giáo trình [1]", "11"),
    ("Hình 2.3. Kiến trúc ServerSocket đa luồng và điều phối phiên", "12"),
    ("Hình 2.4. Biểu đồ lớp các thành phần xử lý mạng chính", "13"),
    ("Hình 2.5. Biểu đồ ca sử dụng tổng quát", "14"),
    ("Hình 2.6. Ca sử dụng xác thực, hồ sơ và quản lý bạn bè", "15"),
    ("Hình 2.7. Ca sử dụng bảng tin, nhắn tin và gọi thoại", "16"),
    ("Hình 2.8. Biểu đồ hoạt động đăng bài có ảnh", "18"),
    ("Hình 2.9. Biểu đồ hoạt động xóa thành viên", "19"),
    ("Hình 2.10. Biểu đồ hoạt động khi luồng đọc kết thúc", "20"),
    ("Hình 2.11. Biểu đồ trình tự đăng nhập", "21"),
    ("Hình 2.12. Biểu đồ trình tự kết bạn giữa hai tài khoản", "22"),
    ("Hình 2.13. Biểu đồ trình tự tải ảnh theo mã bài viết", "23"),
    ("Hình 2.14. Biểu đồ trình tự gửi tin và xác nhận đã xem", "24"),
    ("Hình 2.15. Biểu đồ trình tự cuộc gọi thoại trực tiếp", "25"),
    ("Hình 2.16. Biểu đồ trình tự cuộc gọi thoại nhóm", "26"),
    ("Hình 2.17. Biểu đồ trạng thái của một phiên TCP ở máy chủ", "27"),
    ("Hình 2.18. Biểu đồ trạng thái lời mời kết bạn", "28"),
    ("Hình 2.19. Quan hệ giữa người dùng, bài viết, bình luận và lượt thích", "29"),
    ("Hình 2.20. Quan hệ giữa hội thoại, thành viên, tin nhắn và tệp", "30"),
    ("Hình 2.21. Thông báo lời mời kết bạn trong tài khoản người nhận", "33"),
    ("Hình 3.1. Màn hình cấu hình kết nối và đăng nhập", "38"),
    ("Hình 3.2. Hồ sơ tài khoản B sau khi đăng nhập", "39"),
    ("Hình 3.3. Tài khoản A trong danh sách bạn bè của B", "39"),
    ("Hình 3.4. Bài đăng có ảnh của A trên bảng tin của B", "40"),
    ("Hình 3.5. Lịch sử hội thoại của B sau khi kết nối lại", "41")
]

for title, page in figures_list:
    p_dm_bang.insert_paragraph_before(f"{title}\t{page}", style='toc 1')

print("Inserted new DANH MỤC HÌNH ẢNH entries.")

# -------------------------------------------------------------
# 2. Update DANH MỤC BẢNG BIỂU
# -------------------------------------------------------------
p_dm_bang_idx, p_dm_bang = find_p(doc, "DANH MỤC BẢNG BIỂU", 100)
p_dm_tat_idx, p_dm_tat = find_p(doc, "DANH MỤC TỪ VIẾT TẮT", p_dm_bang_idx)

paras_to_remove = []
for i in range(p_dm_bang_idx + 1, p_dm_tat_idx):
    if doc.paragraphs[i].text.strip():
        paras_to_remove.append(doc.paragraphs[i])

for p in paras_to_remove:
    p._p.getparent().remove(p._p)

print(f"Removed {len(paras_to_remove)} old table entries.")

p_dm_tat_idx, p_dm_tat = find_p(doc, "DANH MỤC TỪ VIẾT TẮT", p_dm_bang_idx)

tables_list = [
    ("Bảng 2.1. Yêu cầu chức năng và dấu hiệu quan sát được", "8"),
    ("Bảng 2.2. Ràng buộc và cách đối chiếu", "9"),
    ("Bảng 2.3. Đặc tả Use Case Đăng ký và Đăng nhập hệ thống", "16"),
    ("Bảng 2.4. Đặc tả Use Case Quản lý Bạn bè (Tìm kiếm và Kết bạn)", "17"),
    ("Bảng 2.5. Đặc tả Use Case Đăng bài viết chia sẻ hình ảnh lên Bảng tin", "18"),
    ("Bảng 2.6. Đặc tả Use Case Nhắn tin thời gian thực và Truyền tệp đính kèm", "19"),
    ("Bảng 2.7. Đặc tả Use Case Thực hiện cuộc gọi thoại trực tiếp (VoIP)", "20"),
    ("Bảng 2.8. Các trường của Packet", "31"),
    ("Bảng 2.9. Giới hạn theo đường xử lý", "32"),
    ("Bảng 2.10. Từ điều khiển trên màn hình đến thông điệp mạng", "33"),
    ("Bảng 3.1. Thành phần triển khai", "34"),
    ("Bảng 3.2. Các tham số trong server.properties", "35"),
    ("Bảng 3.3. Chẩn đoán theo điểm cuối cùng đã thành công", "36"),
    ("Bảng 3.4. Các giới hạn độc lập trong tiến trình server", "36"),
    ("Bảng 4.1. Kết quả quan sát trên hai phiên TCP độc lập", "43"),
    ("Bảng 4.2. Kết quả trao đổi tin nhắn và ảnh", "44"),
    ("Bảng 4.3. Phân bố ca kiểm thử trong kết quả Surefire", "45"),
    ("Bảng 4.4. Phạm vi xác minh và phép thử còn cần thực hiện", "46")
]

for title, page in tables_list:
    p_dm_tat.insert_paragraph_before(f"{title}\t{page}", style='toc 1')

print("Inserted new DANH MỤC BẢNG BIỂU entries.")

# -------------------------------------------------------------
# 3. Update MỤC LỤC
# -------------------------------------------------------------
p_ml_idx, p_ml = find_p(doc, "MỤC LỤC", 20)
p_dm_hinh_idx, p_dm_hinh = find_p(doc, "DANH MỤC HÌNH ẢNH", p_ml_idx)

paras_to_remove = []
for i in range(p_ml_idx + 1, p_dm_hinh_idx):
    if doc.paragraphs[i].text.strip():
        paras_to_remove.append(doc.paragraphs[i])

for p in paras_to_remove:
    p._p.getparent().remove(p._p)

print(f"Removed {len(paras_to_remove)} old TOC entries.")

p_dm_hinh_idx, p_dm_hinh = find_p(doc, "DANH MỤC HÌNH ẢNH", p_ml_idx)

toc_items = [
    ("PHẦN MỞ ĐẦU", "toc 1", "1"),
    ("1. Giới thiệu", "toc 2", "1"),
    ("2. Mục tiêu, nhiệm vụ của đề tài", "toc 2", "1"),
    ("3. Đối tượng, phạm vi và phương pháp tiếp cận", "toc 2", "2"),
    ("4. Bố cục của đề tài", "toc 2", "2"),
    ("CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ", "toc 1", "3"),
    ("1.1. Giới thiệu về lập trình mạng", "toc 2", "3"),
    ("1.1.1. Khái niệm và bản chất truyền thông Socket", "toc 3", "3"),
    ("1.1.2. Socket và điểm cuối truyền thông", "toc 3", "3"),
    ("1.2. Các mô hình trong lập trình mạng", "toc 2", "4"),
    ("1.2.1. Mô hình phân tán: Ngang hàng và Client-Server", "toc 3", "4"),
    ("1.2.2. Các mô hình tô pô mạng trong lập trình mạng (Star, Ring, Bus, Mesh)", "toc 3", "5"),
    ("1.3. Các giao thức mạng sử dụng trong đồ án", "toc 2", "6"),
    ("1.3.1. Khái niệm giao thức truyền thông", "toc 3", "6"),
    ("1.3.2. Giao thức TCP", "toc 3", "6"),
    ("1.3.3. Giao thức UDP", "toc 3", "7"),
    ("1.3.4. Lựa chọn giao thức cho DiTuVippro", "toc 3", "7"),
    ("1.4. Tổ chức thông điệp trên kết nối TCP", "toc 2", "8"),
    ("1.4.1. Phân tách bản tin JSON và hiện tượng dính gói", "toc 3", "8"),
    ("1.4.2. Ghép yêu cầu với phản hồi qua requestId", "toc 3", "8"),
    ("1.4.3. Biểu diễn dữ liệu nhị phân bằng Base64", "toc 3", "9"),
    ("1.5. Công nghệ thực hiện", "toc 2", "9"),
    ("1.5.1. Java và JavaFX", "toc 3", "9"),
    ("1.5.2. MySQL, JDBC và HikariCP", "toc 3", "10"),
    ("1.5.3. Gson, Maven và BCrypt", "toc 3", "10"),
    ("1.6. Kết chương 1", "toc 2", "10"),
    ("CHƯƠNG 2. PHÂN TÍCH THIẾT KẾ HỆ THỐNG", "toc 1", "11"),
    ("2.1. Giới thiệu bài toán và yêu cầu hệ thống", "toc 2", "11"),
    ("2.1.1. Yêu cầu chức năng", "toc 3", "11"),
    ("2.1.2. Yêu cầu phi chức năng", "toc 3", "12"),
    ("2.2. Xây dựng hệ thống Client-Server với TCP", "toc 2", "12"),
    ("2.2.1. Thành phần và kết nối", "toc 3", "12"),
    ("2.2.2. Nguyên lý lập trình Socket và Thuật toán xây dựng chương trình", "toc 3", "13"),
    ("2.2.3. Xử lý đa luồng và điều phối phiên", "toc 3", "14"),
    ("2.2.4. Dữ liệu của phiên và dữ liệu lưu trữ", "toc 3", "15"),
    ("2.2.5. Biểu đồ lớp xử lý mạng", "toc 3", "15"),
    ("2.3. Biểu đồ ca sử dụng", "toc 2", "16"),
    ("2.3.1. Tác nhân và phạm vi quyền", "toc 3", "16"),
    ("2.3.2. Ca sử dụng xác thực và quản lý bạn bè", "toc 3", "17"),
    ("2.3.3. Ca sử dụng bảng tin, nhắn tin và gọi thoại", "toc 3", "18"),
    ("2.4. Đặc tả ca sử dụng", "toc 2", "19"),
    ("2.4.1. Đặc tả Use Case Đăng ký và Đăng nhập hệ thống", "toc 3", "19"),
    ("2.4.2. Đặc tả Use Case Quản lý Bạn bè (Tìm kiếm và Kết bạn)", "toc 3", "20"),
    ("2.4.3. Đặc tả Use Case Đăng bài viết chia sẻ hình ảnh lên Bảng tin", "toc 3", "21"),
    ("2.4.4. Đặc tả Use Case Nhắn tin thời gian thực và Truyền tệp đính kèm", "toc 3", "22"),
    ("2.4.5. Đặc tả Use Case Thực hiện cuộc gọi thoại trực tiếp (VoIP)", "toc 3", "23"),
    ("2.5. Biểu đồ hoạt động", "toc 2", "24"),
    ("2.5.1. Đăng bài viết có ảnh", "toc 3", "24"),
    ("2.5.2. Xóa thành viên khỏi nhóm", "toc 3", "25"),
    ("2.5.3. Dọn phiên khi ngắt kết nối", "toc 3", "25"),
    ("2.6. Biểu đồ trình tự", "toc 2", "26"),
    ("2.6.1. Xác thực tài khoản", "toc 3", "26"),
    ("2.6.2. Kết bạn", "toc 3", "27"),
    ("2.6.3. Tải bài viết và ảnh", "toc 3", "27"),
    ("2.6.4. Nhắn tin và nhận thông báo", "toc 3", "28"),
    ("2.6.5. Gọi thoại trực tiếp", "toc 3", "29"),
    ("2.6.6. Gọi thoại nhóm", "toc 3", "30"),
    ("2.7. Biểu đồ trạng thái", "toc 2", "30"),
    ("2.7.1. Trạng thái phiên kết nối TCP", "toc 3", "30"),
    ("2.7.2. Trạng thái lời mời kết bạn", "toc 3", "31"),
    ("2.8. Thiết kế cơ sở dữ liệu", "toc 2", "32"),
    ("2.8.1. Các bảng cho tài khoản và mạng xã hội", "toc 3", "32"),
    ("2.8.2. Các bảng cho hội thoại và tin nhắn", "toc 3", "33"),
    ("2.9. Giao thức trao đổi thông điệp", "toc 2", "34"),
    ("2.9.1. Cấu trúc Packet", "toc 3", "34"),
    ("2.9.2. Phân loại Action và kiểu dữ liệu", "toc 3", "35"),
    ("2.10. Thiết kế giao diện người dùng", "toc 2", "36"),
    ("2.10.1. Sơ đồ luồng màn hình", "toc 3", "36"),
    ("2.10.2. Chuyển đổi tương tác thành thông điệp mạng", "toc 3", "37"),
    ("CHƯƠNG 3. CÀI ĐẶT VÀ MÔ TẢ ỨNG DỤNG", "toc 1", "38"),
    ("3.1. Môi trường và triển khai", "toc 2", "38"),
    ("3.1.1. Cấu trúc chương trình", "toc 3", "38"),
    ("3.1.2. Cấu hình máy chủ", "toc 3", "39"),
    ("3.1.3. Khởi tạo cơ sở dữ liệu và thư mục lưu trữ", "toc 3", "39"),
    ("3.1.4. Quy trình chạy thực tế trên mạng LAN", "toc 3", "40"),
    ("3.2. Cài đặt các thành phần mạng cốt lõi", "toc 2", "41"),
    ("3.2.1. Máy chủ TCP đa luồng và điều phối phiên", "toc 3", "41"),
    ("3.2.2. Bộ đọc ghi thông điệp JSON trên kết nối TCP", "toc 3", "41"),
    ("3.2.3. Kênh đàm thoại và khung âm thanh qua TCP", "toc 3", "42"),
    ("3.3. Mô tả các màn hình chức năng chính", "toc 2", "43"),
    ("3.3.1. Màn hình kết nối và đăng nhập", "toc 3", "43"),
    ("3.3.2. Hồ sơ cá nhân và quản lý bạn bè", "toc 3", "44"),
    ("3.3.3. Bảng tin và xem ảnh bạn bè", "toc 3", "45"),
    ("3.3.4. Nhắn tin tức thời và gửi tệp", "toc 3", "46"),
    ("3.3.5. Đàm thoại thoại trực tiếp và nhóm", "toc 3", "47"),
    ("CHƯƠNG 4. KIỂM THỬ, ĐÁNH GIÁ VÀ KẾT LUẬN", "toc 1", "48"),
    ("4.1. Kiểm thử hệ thống", "toc 2", "48"),
    ("4.1.1. Môi trường và phương pháp thử", "toc 3", "48"),
    ("4.1.2. Kết nối, xác thực và kết bạn", "toc 3", "49"),
    ("4.1.3. Trao đổi tin nhắn và chia sẻ ảnh", "toc 3", "50"),
    ("4.1.4. Kiểm thử tải đồng thời và ngắt kết nối đột ngột", "toc 3", "51"),
    ("4.1.5. Kết quả kiểm thử tự động với Maven Surefire", "toc 3", "52"),
    ("4.2. Đánh giá kết quả đạt được", "toc 2", "53"),
    ("4.2.1. Đánh giá theo yêu cầu đặt ra", "toc 3", "53"),
    ("4.2.2. Phân tích hiệu năng và tài nguyên", "toc 3", "54"),
    ("4.3. Kết luận và hướng phát triển", "toc 2", "54"),
    ("4.3.1. Kết luận", "toc 3", "54"),
    ("4.3.2. Hướng phát triển", "toc 3", "55"),
    ("TÀI LIỆU THAM KHẢO", "toc 1", "56")
]

for title, style, page in toc_items:
    p_dm_hinh.insert_paragraph_before(f"{title}\t{page}", style=style)

print("Inserted new MỤC LỤC entries.")

doc.save(r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx')
print("Saved final synced docx!")
