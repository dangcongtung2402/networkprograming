import sys
import docx

sys.stdout.reconfigure(encoding='utf-8')
doc = docx.Document('bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')

print("=== CHECKING PHẦN MỞ ĐẦU TEXT ===")
for i in range(180, 193):
    print(f"P{i:3d}: [{doc.paragraphs[i].style.name}] {doc.paragraphs[i].text}")

print("\n=== CHECKING CHƯƠNG 1 TEXT (P192 to P230) ===")
for i in range(192, 230):
    txt = doc.paragraphs[i].text.strip()
    if txt:
        print(f"P{i:3d}: [{doc.paragraphs[i].style.name}] {txt[:90]}")
