import docx

doc = docx.Document('C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx')

sections = []
current_sec = "Front matter"
current_words = 0
current_paras = 0

for p in doc.paragraphs:
    t = p.text.strip()
    if t.startswith('CHƯƠNG ') or t.startswith('MỞ ĐẦU') or t.startswith('KẾT LUẬN') or t.startswith('TÀI LIỆU'):
        sections.append((current_sec, current_paras, current_words))
        current_sec = t
        current_words = 0
        current_paras = 0
    current_paras += 1
    current_words += len(t.split())

sections.append((current_sec, current_paras, current_words))

for s, p_cnt, w_cnt in sections:
    print(f'{s[:45]:<45} | Paras: {p_cnt:3d} | Words: {w_cnt:5d}')
