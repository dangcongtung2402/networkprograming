from collections import Counter, defaultdict
from pathlib import Path

from docx import Document
from docx.oxml.ns import qn


source = Path(r"C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang.docx")
doc = Document(source)

print(f"paragraphs={len(doc.paragraphs)} tables={len(doc.tables)} images={len(doc.inline_shapes)} sections={len(doc.sections)}")

style_counts = Counter(p.style.name for p in doc.paragraphs)
print("\nSTYLE COUNTS")
for name, count in style_counts.most_common():
    print(f"{name}: {count}")

print("\nHEADING OUTLINE")
for index, paragraph in enumerate(doc.paragraphs):
    if paragraph.style.name.startswith("Heading") or paragraph.style.name in {"Title", "Subtitle"}:
        print(f"{index:04d} | {paragraph.style.name:<12} | {paragraph.text[:160]}")

print("\nSTYLE DEFINITIONS")
for name in ["Normal", "Title", "Heading 1", "Heading 2", "Heading 3", "Caption", "TOC 1", "TOC 2", "TOC 3"]:
    style = next((item for item in doc.styles if item.name == name), None)
    if style is None:
        continue
    fmt = style.paragraph_format
    print(
        f"{name}: font={style.font.name} size={style.font.size.pt if style.font.size else None} "
        f"bold={style.font.bold} italic={style.font.italic} align={fmt.alignment} "
        f"before={fmt.space_before.pt if fmt.space_before else None} "
        f"after={fmt.space_after.pt if fmt.space_after else None} "
        f"line={fmt.line_spacing}"
    )

print("\nRUN FORMATTING BY PARAGRAPH STYLE")
run_stats = defaultdict(Counter)
for paragraph in doc.paragraphs:
    for run in paragraph.runs:
        if not run.text.strip():
            continue
        size = run.font.size.pt if run.font.size else None
        font = run.font.name or (
            run._element.rPr.rFonts.get(qn("w:ascii"))
            if run._element.rPr is not None and run._element.rPr.rFonts is not None
            else None
        )
        run_stats[paragraph.style.name][(font, size, run.bold, run.italic)] += len(run.text)

for style_name in ["Normal", "Caption", "TOC 1", "TOC 2", "TOC 3", "Heading 1", "Heading 2", "Heading 3"]:
    print(style_name)
    for key, chars in run_stats[style_name].most_common(8):
        print(f"  chars={chars:6d} font={key[0]} size={key[1]} bold={key[2]} italic={key[3]}")

print("\nCAPTION-LIKE PARAGRAPHS")
for index, paragraph in enumerate(doc.paragraphs):
    text = paragraph.text.strip()
    if text.startswith(("Hình ", "Bảng ")):
        print(f"{index:04d} | {paragraph.style.name:<14} | {text[:160]}")
