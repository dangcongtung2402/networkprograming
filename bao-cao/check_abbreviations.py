import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

print("P178-P181:")
for i in range(175, 185):
    print(f"P{i}: [{doc.paragraphs[i].style.name}] {doc.paragraphs[i].text}")
