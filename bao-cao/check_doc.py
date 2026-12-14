import sys
import re
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

print('--- CHECKING CITATIONS IN DOCUMENT ---')
count = 0
for i, p in enumerate(doc.paragraphs):
    matches = re.findall(r'\[\d+[^\]]*\]', p.text)
    if matches:
        for m in matches:
            if any(k in m.lower() for k in ['tr.', 'trang', 'mục', 'ch.', 'pdf', '–', '-']):
                print(f'P{i}: {m} in "{p.text[:90]}..."')
                count += 1

print(f'Total citations with page/detail references: {count}')

print('\n--- CHECKING REFERENCES SECTION ---')
ref_idx = -1
for i, p in enumerate(doc.paragraphs):
    if 'TÀI LIỆU THAM KHẢO' in p.text.upper() and i > 50:
        ref_idx = i
        break

if ref_idx != -1:
    for i in range(ref_idx, min(ref_idx + 25, len(doc.paragraphs))):
        print(f'{i}: {doc.paragraphs[i].text}')
