import sys
import re
import docx
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH

sys.stdout.reconfigure(encoding='utf-8')

DOCX_PATH = 'bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx'
doc = docx.Document(DOCX_PATH)

print(f"Loaded document. Paragraphs: {len(doc.paragraphs)}, Tables: {len(doc.tables)}")

# ==============================================================================
# STEP 1: REMOVE ALL PAGE CITATIONS IN BODY
# ==============================================================================
print("\n--- STEP 1: REMOVING PAGE CITATIONS IN BODY ---")
replacements = [
    (r'\[1,\s*tr\.\s*23–26\]\s*\[2,\s*ch\.\s*6\]', '[1], [2]'),
    (r'\[1,\s*tr\.\s*25–29\]', '[1]'),
    (r'\[1,\s*tr\.\s*24–29\]', '[1]'),
    (r'\[10,\s*mục\s*4\]', '[10]'),
    (r'\[11,\s*trang\s*PDF\s*1–4\]', '[11]'),
    (r'\[2,\s*tr\.\s*89–94\]', '[2]'),
    (r'\[1,\s*tr\.\s*[^\]]+\]', '[1]'),
    (r'\[2,\s*tr\.\s*[^\]]+\]', '[2]'),
    (r'\[3,\s*tr\.\s*[^\]]+\]', '[3]'),
]

fixed_citations = 0
for i, p in enumerate(doc.paragraphs):
    orig = p.text
    new_text = orig
    for pat, rep in replacements:
        new_text = re.sub(pat, rep, new_text)
    if new_text != orig:
        print(f"P{i} updated citation:\n  Old: {orig[:80]}...\n  New: {new_text[:80]}...")
        p.text = new_text
        fixed_citations += 1

print(f"Total paragraphs with citations fixed: {fixed_citations}")

# ==============================================================================
# STEP 2: CLEAN UP REFERENCES SECTION (TÀI LIỆU THAM KHẢO)
# ==============================================================================
print("\n--- STEP 2: CLEANING REFERENCES SECTION ---")
ref_replacements = {
    '[1] Huỳnh Công Pháp': '[1] Huỳnh Công Pháp. Giáo trình Lập trình mạng. Đại học Đà Nẵng, 2021.',
    '[2] Bogdan Ciubotaru': '[2] Bogdan Ciubotaru và Gabriel-Miro Muntean. Advanced Network Programming – Principles and Techniques: Network Application Programming with Java. Springer, 2013.',
    '[3] Trường Đại học Công nghệ Thông tin': '[3] Trường Đại học Công nghệ Thông tin và Truyền thông Việt – Hàn, Đại học Đà Nẵng. Đề cương chi tiết học phần Lập trình mạng (Network Programming), 2022.',
    '[10] S. Josefsson': '[10] S. Josefsson. The Base16, Base32, and Base64 Data Encodings. RFC 4648, 2006. https://www.rfc-editor.org/info/rfc4648/',
    '[11] Shiow-yang Wu': '[11] Shiow-yang Wu. Distributed Systems, Lecture 07b: Remote Invocation – RMI. Department of Computer Science and Information Engineering, National Dong Hwa University.',
}

for i, p in enumerate(doc.paragraphs):
    for key, clean_val in ref_replacements.items():
        if key in p.text:
            print(f"P{i} cleaned reference:\n  Old: {p.text}\n  New: {clean_val}")
            p.text = clean_val

# Remove any remaining 'tr.' or 'ch.' in references paragraphs (P406+)
for i in range(406, len(doc.paragraphs)):
    p = doc.paragraphs[i]
    if any(k in p.text.lower() for k in ['tr.', 'trang', 'mục', 'ch.']):
        cleaned = re.sub(r',\s*tr\.\s*[0-9–\-]+', '', p.text)
        cleaned = re.sub(r',\s*ch\.\s*[0-9–\-]+', '', cleaned)
        cleaned = re.sub(r',\s*mục\s*[0-9]+', '', cleaned)
        cleaned = re.sub(r',\s*trang\s*PDF\s*[0-9–\-]+', '', cleaned)
        if cleaned != p.text:
            print(f"P{i} further cleaned: {cleaned}")
            p.text = cleaned

doc.save(DOCX_PATH)
print("Saved after Step 1 & 2.")
