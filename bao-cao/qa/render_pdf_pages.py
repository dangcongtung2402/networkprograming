from pathlib import Path
import argparse

import pypdfium2 as pdfium


parser = argparse.ArgumentParser()
parser.add_argument("pdf", type=Path)
parser.add_argument("output", type=Path)
parser.add_argument("--scale", type=float, default=1.4)
args = parser.parse_args()

args.output.mkdir(parents=True, exist_ok=True)
for old in args.output.glob("page-*.png"):
    old.unlink()

document = pdfium.PdfDocument(str(args.pdf))
for index, page in enumerate(document):
    image = page.render(scale=args.scale).to_pil()
    image.save(args.output / f"page-{index + 1}.png")

print(f"pages={len(document)}")
