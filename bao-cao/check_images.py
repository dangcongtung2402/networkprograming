import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản chỉnh sửa.docx')

print(f"Total paragraphs: {len(doc.paragraphs)}")
images_found = 0
for i, p in enumerate(doc.paragraphs):
    for r in p.runs:
        if 'graphic' in r._element.xml:
            print(f"Image found at P{i}: text='{p.text[:60]}'")
            images_found += 1

print(f"Total images found in paragraphs: {images_found}")

# Also check tables
for t_idx, table in enumerate(doc.tables):
    for r_idx, row in enumerate(table.rows):
        for c_idx, cell in enumerate(row.cells):
            for p in cell.paragraphs:
                for r in p.runs:
                    if 'graphic' in r._element.xml:
                        print(f"Image found in Table {t_idx} [{r_idx},{c_idx}]: text='{p.text[:60]}'")
                        images_found += 1
