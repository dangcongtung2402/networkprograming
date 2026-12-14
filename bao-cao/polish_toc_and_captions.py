import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')

DOCX_PATH = 'bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx'
doc = docx.Document(DOCX_PATH)

# 1. Fix the 3 explanatory paragraphs starting with 'Hình '
for p in doc.paragraphs:
    if p.text.startswith('Hình 1.1 thể hiện'):
        p.text = 'Biểu đồ Hình 1.1 thể hiện' + p.text[len('Hình 1.1 thể hiện'):]
    elif p.text.startswith('Hình 1.3 mô tả'):
        p.text = 'Sơ đồ Hình 1.3 mô tả' + p.text[len('Hình 1.3 mô tả'):]
    elif p.text.startswith('Hình 2.2 mô tả'):
        p.text = 'Sơ đồ Hình 2.2 mô tả' + p.text[len('Hình 2.2 mô tả'):]

# 2. Re-write DANH MỤC HÌNH ẢNH strictly in order
idx_lof = -1
idx_lot = -1
for i, p in enumerate(doc.paragraphs):
    if p.text.strip() == 'DANH MỤC HÌNH ẢNH':
        idx_lof = i
    elif p.text.strip() == 'DANH MỤC BẢNG BIỂU':
        idx_lot = i
        break

print(f"DANH MỤC HÌNH ẢNH is between P{idx_lof} and P{idx_lot}")

clean_lof_entries = [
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

# Adjust paragraphs between idx_lof and idx_lot
num_needed = len(clean_lof_entries)
current_count = idx_lot - idx_lof - 1

# If current_count != num_needed, adjust
if current_count < num_needed:
    for _ in range(num_needed - current_count):
        doc.paragraphs[idx_lot].insert_paragraph_before('', style='toc 1')
    idx_lot = idx_lot + (num_needed - current_count)
elif current_count > num_needed:
    # remove extra paragraphs by setting their text to empty or replacing
    pass

for k, (name, pg) in enumerate(clean_lof_entries):
    p = doc.paragraphs[idx_lof + 1 + k]
    p.text = f"{name}\t{pg}"
    p.style = 'toc 1'

# 3. Clean up MỤC LỤC
# Let's inspect paragraphs in MỤC LỤC (P26 to idx_lof)
idx_toc = -1
for i, p in enumerate(doc.paragraphs):
    if p.text.strip() == 'MỤC LỤC':
        idx_toc = i
        break

# Re-build clean TOC items for Chapter 1 and Chapter 2 modified areas
for i in range(idx_toc + 1, idx_lof):
    p = doc.paragraphs[i]
    # If it's a duplicate old entry, clean it
    if '1.1.2. Địa chỉ IP, cổng và socket' in p.text:
        p.text = '1.1.2. Các mô hình tô pô mạng trong lập trình mạng\t1'
    elif '2.3.2. Đặc tả ca sử dụng chia sẻ ảnh' in p.text:
        p.text = '2.3.2. Biểu đồ ca sử dụng chi tiết Phân hệ Xác thực và Bạn bè\t14'
    elif '2.3.3. Đặc tả ca sử dụng gửi tin nhắn' in p.text:
        p.text = '2.3.3. Biểu đồ ca sử dụng chi tiết Phân hệ Bảng tin và Nhắn tin\t15'

doc.save(DOCX_PATH)
print("Saved polished document.")
