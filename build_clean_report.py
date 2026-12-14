import os
import shutil
import docx
from docx.shared import Inches, Pt, Emu
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import qn, nsdecls
import copy

SRC_PATH = "C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx"
DST_PATH = "C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx"
MIRROR_PATH = "e:/LTMDITU/bao-cao/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx"
BACKUP_PATH = "C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx.pre_ui_fix.bak"

# 1. Create backup first
shutil.copy2(SRC_PATH, BACKUP_PATH)
print("Backup created at:", BACKUP_PATH)

doc = docx.Document(SRC_PATH)

def set_center(p):
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    pPr = p._p.get_or_add_pPr()
    jc = pPr.find(qn('w:jc'))
    if jc is None:
        jc = OxmlElement('w:jc')
        pPr.append(jc)
    jc.set(qn('w:val'), 'center')

# 2. Update Lời cảm ơn signature
for i, p in enumerate(doc.paragraphs):
    if p.text.strip() == "Đặng Công Tùng" and i < 80:
        p.text = "Đặng Công Tùng – Huỳnh Diệp"
        print(f"Updated Lời cảm ơn signature at P{i}: {p.text}")
        break

# 3. Center all figures and table captions, and scale oversized images
for i, p in enumerate(doc.paragraphs):
    txt = p.text.strip()
    if txt.startswith("Hình ") or txt.startswith("Bảng "):
        set_center(p)
        # ensure spacing
        p.paragraph_format.space_before = Pt(3)
        p.paragraph_format.space_after = Pt(4)

    if 'graphic' in p._p.xml:
        set_center(p)
        p.paragraph_format.space_before = Pt(4)
        p.paragraph_format.space_after = Pt(2)
        # Scale oversized images (excluding cover logos)
        if i > 25:
            for r in p.runs:
                for elem in r._r.iter():
                    if elem.tag.endswith('extent'):
                        cx = int(elem.attrib.get('cx', 0))
                        cy = int(elem.attrib.get('cy', 0))
                        max_cx = int(5.0 * 914400)
                        max_cy = int(4.0 * 914400)
                        ratio = 1.0
                        if cy > max_cy:
                            ratio = min(ratio, max_cy / cy)
                        if cx * ratio > max_cx:
                            ratio = min(ratio, max_cx / cx)
                        if ratio < 1.0:
                            new_cx = int(cx * ratio)
                            new_cy = int(cy * ratio)
                            elem.set('cx', str(new_cx))
                            elem.set('cy', str(new_cy))
                    elif elem.tag.endswith('ext') and 'cx' in elem.attrib and 'cy' in elem.attrib:
                        cx = int(elem.attrib.get('cx', 0))
                        cy = int(elem.attrib.get('cy', 0))
                        max_cx = int(5.0 * 914400)
                        max_cy = int(4.0 * 914400)
                        ratio = 1.0
                        if cy > max_cy:
                            ratio = min(ratio, max_cy / cy)
                        if cx * ratio > max_cx:
                            ratio = min(ratio, max_cx / cx)
                        if ratio < 1.0:
                            new_cx = int(cx * ratio)
                            new_cy = int(cy * ratio)
                            elem.set('cx', str(new_cx))
                            elem.set('cy', str(new_cy))

# 4. Insert 5 UI Screenshots into Section 3.3.5
# Find target paragraph: 3.4. Kiểm thử
target_p = None
for p in doc.paragraphs:
    if p.text.strip().startswith("3.4. Kiểm thử"):
        target_p = p
        break

if target_p is None:
    raise ValueError("Target paragraph '3.4. Kiểm thử' not found!")

img_dir = "e:/LTMDITU/bao-cao/assets/ui_screenshots"

# We will insert paragraphs before target_p
def add_para_before(target, text="", bold_prefix=None, space_before=2, space_after=3):
    p = target.insert_paragraph_before()
    p.paragraph_format.line_spacing = 1.15
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.space_after = Pt(space_after)
    if bold_prefix:
        r_b = p.add_run(bold_prefix)
        r_b.font.name = "Times New Roman"
        r_b.font.size = Pt(12)
        r_b.bold = True
    if text:
        r = p.add_run(text)
        r.font.name = "Times New Roman"
        r.font.size = Pt(12)
    return p

def add_img_before(target, img_name, width_in, caption_text):
    p_img = target.insert_paragraph_before()
    set_center(p_img)
    p_img.paragraph_format.space_before = Pt(4)
    p_img.paragraph_format.space_after = Pt(2)
    r = p_img.add_run()
    img_path = os.path.join(img_dir, img_name)
    r.add_picture(img_path, width=Inches(width_in))
    
    p_cap = target.insert_paragraph_before()
    set_center(p_cap)
    p_cap.paragraph_format.space_before = Pt(2)
    p_cap.paragraph_format.space_after = Pt(4)
    rc = p_cap.add_run(caption_text)
    rc.font.name = "Times New Roman"
    rc.font.size = Pt(11)
    rc.italic = True
    return p_img, p_cap

# Add content
add_para_before(target_p, "Dưới đây là hình ảnh minh chứng giao diện thực tế của ứng dụng DiTuVippro khi triển khai trên mạng LAN:")

# Sub a
add_para_before(target_p, "", bold_prefix="a. Cấu hình kết nối IP/Port và đăng nhập hệ thống", space_before=4)
add_img_before(target_p, "image23.png", 2.6, "Hình 35. Màn hình cấu hình kết nối IP/Port và đăng nhập")
add_para_before(target_p, "Giao diện khởi động cho phép nhập địa chỉ IP máy chủ và cổng dịch vụ TCP (mặc định 5000), kiểm tra trạng thái Socket thời gian thực và đăng nhập hoặc đăng ký tài khoản mới.")

# Sub b
add_para_before(target_p, "", bold_prefix="b. Quản lý thông tin cá nhân và danh sách bạn bè", space_before=4)
add_img_before(target_p, "image24.png", 4.2, "Hình 36. Giao diện trang cá nhân và trạng thái trực tuyến")
add_img_before(target_p, "image25.png", 4.2, "Hình 37. Danh sách bạn bè và quản lý quan hệ kết bạn")
add_para_before(target_p, "Trang cá nhân cho phép quản lý thông tin người dùng, ảnh đại diện và bio. Danh sách bạn bè hiển thị trạng thái trực tuyến (online/offline) tức thời qua kết nối TCP mở, hỗ trợ gửi lời mời kết bạn và mở nhanh cuộc trò chuyện riêng.")

# Sub c
add_para_before(target_p, "", bold_prefix="c. Bảng tin và chia sẻ hình ảnh qua mạng LAN", space_before=4)
add_img_before(target_p, "image26.png", 4.2, "Hình 38. Bảng tin hiển thị bài đăng hình ảnh qua TCP")
add_para_before(target_p, "Bảng tin hiển thị danh sách bài đăng kèm hình ảnh được đồng bộ từ máy chủ qua kết nối TCP. Người dùng có thể đăng bài viết mới kèm ảnh chất lượng cao và thực hiện các tương tác thời gian thực như thả tim hoặc bình luận hai chiều.")

# Sub d
add_para_before(target_p, "", bold_prefix="d. Nhắn tin thời gian thực và gọi thoại VoIP", space_before=4)
add_img_before(target_p, "image27.png", 4.2, "Hình 39. Giao diện nhắn tin thời gian thực, gửi tệp và cuộc gọi thoại")
add_para_before(target_p, "Cửa sổ hội thoại hỗ trợ trao đổi tin nhắn văn bản, truyền tệp đa phương tiện và tin nhắn thoại WAV. Tích hợp trực tiếp chức năng gọi thoại trực tuyến (VoIP) với hộp thoại đàm thoại hai chiều và cơ chế cập nhật trạng thái đã xem (Seen) ngay lập tức.")

# 5. Update DANH MỤC HÌNH ẢNH in SDT element 73
elem73 = doc._body._body[73]
sdt_content = None
for child in elem73:
    if child.tag.endswith('sdtContent'):
        sdt_content = child
        break

if sdt_content is not None:
    # Find the paragraph for Hình 34 to use as template
    template_p = None
    for p_child in sdt_content:
        texts = [t.text for t in p_child.iter() if t.tag.endswith('}t') and t.text]
        if any("Hình 34" in t for t in texts):
            template_p = p_child
            break
            
    if template_p is not None:
        new_figs = [
            ("Hình 35. Màn hình cấu hình kết nối IP/Port và đăng nhập", "50", "_Toc245669292"),
            ("Hình 36. Giao diện trang cá nhân và trạng thái trực tuyến", "51", "_Toc245669293"),
            ("Hình 37. Danh sách bạn bè và quản lý quan hệ kết bạn", "51", "_Toc245669294"),
            ("Hình 38. Bảng tin hiển thị bài đăng hình ảnh qua TCP", "52", "_Toc245669295"),
            ("Hình 39. Giao diện nhắn tin thời gian thực, gửi tệp và cuộc gọi thoại", "52", "_Toc245669296"),
        ]
        
        # Insert after template_p
        parent = template_p.getparent()
        insert_idx = list(parent).index(template_p) + 1
        
        for fig_title, fig_pg, fig_anchor in new_figs:
            new_p = copy.deepcopy(template_p)
            # update texts
            for t_elem in new_p.iter():
                if t_elem.tag.endswith('}t'):
                    if "Hình 34" in (t_elem.text or ""):
                        t_elem.text = fig_title
                    elif (t_elem.text or "").strip() == "48":
                        t_elem.text = fig_pg
                elif t_elem.tag.endswith('}hyperlink'):
                    t_elem.set(qn('w:anchor'), fig_anchor)
                elif t_elem.tag.endswith('}instrText'):
                    t_elem.text = f" PAGEREF {fig_anchor} \\h "
            parent.insert(insert_idx, new_p)
            insert_idx += 1
        print("Updated DANH MỤC HÌNH ẢNH with Hình 35-39!")

# 6. Clean up excessive empty paragraphs
paras = list(doc.paragraphs)
removed_count = 0

# A: In Nhận xét giảng viên: from P37 to P59
# Let's count consecutive empties between P37 and P59
nx_empties = []
for i, p in enumerate(paras):
    if 37 < i < 60 and not p.text.strip():
        nx_empties.append(p)
# keep 5, remove the rest
for p in nx_empties[5:]:
    p._element.getparent().remove(p._element)
    removed_count += 1

# B: In the rest of the document: remove consecutive empty paragraphs
paras = list(doc.paragraphs)
consecutive_empty = 0
for i, p in enumerate(paras):
    if i < 37:
        continue # leave cover alone
    if not p.text.strip():
        consecutive_empty += 1
        if consecutive_empty > 1: # remove if more than 1
            p._element.getparent().remove(p._element)
            removed_count += 1
    else:
        consecutive_empty = 0

print(f"Removed {removed_count} redundant empty paragraphs!")

# 7. Save document
doc.save(DST_PATH)
print("Saved to:", DST_PATH)
shutil.copy2(DST_PATH, MIRROR_PATH)
print("Mirrored to:", MIRROR_PATH)
