import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

print(f"Total tables: {len(doc.tables)}")
for i, table in enumerate(doc.tables):
    first_cell = table.cell(0, 0).text.strip().replace('\n', ' ')
    rows = len(table.rows)
    cols = len(table.columns)
    print(f"Table {i}: {rows}x{cols} - First cell: '{first_cell[:50]}'")
