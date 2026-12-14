from pathlib import Path

import pypdfium2 as pdfium


PDF = Path(r"E:\LTMDITU\bao-cao\qa\rebuild\word-export.pdf")
OUT = Path(r"E:\LTMDITU\bao-cao\qa\rebuild\rendered-word")
OUT.mkdir(parents=True, exist_ok=True)
for old_page in OUT.glob("page-*.png"):
    old_page.unlink()

document = pdfium.PdfDocument(str(PDF))
for index in range(len(document)):
    page = document[index]
    image = page.render(scale=1.7, rotation=0).to_pil()
    image.save(OUT / f"page-{index + 1}.png")
print(f"rendered={len(document)}")
