import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')

DOCX_SRC = r'e:\LTMDITU\bao-cao\Báo cáo Lập trình mạng - Bản hoàn thiện.docx'
doc = docx.Document(DOCX_SRC)

# Let's inspect paragraphs 208 to 230
print("Fixing order of Section 1.2...")

# In the current doc:
# P220 is picture for Star vs Ring
# P221 is caption "Hình 1.2. So sánh mô hình mạng hình sao..."
# P222 is explanation "Hình 1.2 thể hiện sự tương phản..."
# P223 is picture for Client-Server
# P224 is caption "Hình 1.3. Kênh kết nối giữa Client và Server..."
# P225 is [VKU Nhãn] Nguyên lý hoạt động
# P226 is [Normal] Server được khởi chạy trước...
# P227 is [VKU Nhãn] Ứng dụng trong đồ án
# P228 is [Normal] DiTuVippro chọn Client-Server...

# Notice: P220-P222 (Star vs Ring) should be AFTER P219 (Lựa chọn mô hình tô pô cho DiTuVippro)
# And P223-P228 (Client Server) should be in Section 1.2.1, right after P213!
# Let's check: P219 is already in 1.2.2!
# So P220-P222 is ALREADY right after P219!
# But P223-P228 was placed AFTER P222! That's why Client-Server ended up at the end of 1.2.2!

# To fix this:
# We just need to move P223-P228 (Client Server picture and explanation) up into Section 1.2.1 (before P216 "1.2.2. Các mô hình tô pô mạng...")!
# And then update captions:
# Client-Server becomes Hình 1.2!
# Star vs Ring becomes Hình 1.3!

p_topo_heading = None
for p in doc.paragraphs:
    if p.text.strip().startswith("1.2.2. Các mô hình tô pô mạng"):
        p_topo_heading = p
        break

# Paragraphs to move before p_topo_heading:
# P223, P224, P225, P226, P227, P228
p_pic_cs = doc.paragraphs[223]
p_cap_cs = doc.paragraphs[224]
p_nl_lbl = doc.paragraphs[225]
p_nl_txt = doc.paragraphs[226]
p_ud_lbl = doc.paragraphs[227]
p_ud_txt = doc.paragraphs[228]

# Move them before p_topo_heading
p_topo_heading._p.addprevious(p_pic_cs._p)
p_topo_heading._p.addprevious(p_cap_cs._p)
p_topo_heading._p.addprevious(p_nl_lbl._p)
p_topo_heading._p.addprevious(p_nl_txt._p)
p_topo_heading._p.addprevious(p_ud_lbl._p)
p_topo_heading._p.addprevious(p_ud_txt._p)

# Also remove the duplicate P214 & P215 if needed
# Let's inspect P214 and P215
for p in doc.paragraphs:
    if p.text.strip() == "Ứng dụng và giới hạn":
        p._p.getparent().remove(p._p)
    elif p.text.strip().startswith("Mô hình ngang hàng phù hợp với các hệ thống chia sẻ"):
        p._p.getparent().remove(p._p)

# Update caption text:
p_cap_cs.text = "Hình 1.2. Kênh kết nối giữa Client và Server qua hai Socket, trích từ giáo trình [1]"

for p in doc.paragraphs:
    if p.text.strip().startswith("Hình 1.2. So sánh mô hình mạng hình sao"):
        p.text = "Hình 1.3. So sánh mô hình mạng hình sao (Star Topology) và hình vòng (Ring Topology)"
    elif p.text.strip().startswith("Hình 1.2 thể hiện sự tương phản"):
        p.text = "Hình 1.3 thể hiện sự tương phản giữa mô hình mạng hình sao (bên trái) và mô hình mạng hình vòng (bên phải). DiTuVippro tận dụng cấu trúc hình sao để duy trì các kênh Socket độc lập đến từng máy trạm."

# Also update in DANH MỤC HÌNH ẢNH:
for p in doc.paragraphs:
    if "Hình 1.2. So sánh" in p.text:
        p.text = "Hình 1.3. So sánh mô hình mạng hình sao (Star Topology) và hình vòng (Ring Topology)\t3"
    elif "Hình 1.3. Kênh kết nối" in p.text or "Hình 1.2. Kênh kết nối" in p.text:
        p.text = "Hình 1.2. Kênh kết nối giữa Client và Server qua hai Socket, trích từ giáo trình [1]\t3"

doc.save(DOCX_SRC)
print("Flow fixed and captions updated cleanly!")
