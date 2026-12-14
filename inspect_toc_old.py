import docx

doc = docx.Document('e:/LTMDITU/bao-cao/Báo cáo Lập trình mạng - Bản hoàn thiện.docx')
for i in range(40, 160):
    t = doc.paragraphs[i].text.strip()
    if t:
        print(f'{i:3d}: {t}')
