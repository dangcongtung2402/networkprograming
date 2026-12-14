from pathlib import Path
from PIL import Image, ImageDraw

src = Path(r"E:\LTMDITU\bao-cao\qa\rebuild\rendered-word")
files = sorted(src.glob("page-*.png"), key=lambda p: int(p.stem.split("-")[-1]))
outdir = Path(__file__).resolve().parent / "page-montages"
outdir.mkdir(exist_ok=True)
for old_montage in outdir.glob("pages-*.png"):
    old_montage.unlink()
chunk_size = 9
for chunk_index in range(0, len(files), chunk_size):
    chunk = files[chunk_index:chunk_index + chunk_size]
    canvas = Image.new("RGB", (3 * 430, 3 * 620), "#cfcfcf")
    for index, path in enumerate(chunk):
        image = Image.open(path).convert("RGB")
        image.thumbnail((410, 580))
        tile = Image.new("RGB", (430, 620), "white")
        tile.paste(image, ((430 - image.width) // 2, 30))
        ImageDraw.Draw(tile).text((10, 8), f"Trang {int(path.stem.split('-')[-1])}", fill="black")
        canvas.paste(tile, ((index % 3) * 430, (index // 3) * 620))
    first = chunk_index + 1
    last = chunk_index + len(chunk)
    canvas.save(outdir / f"pages-{first:02d}-{last:02d}.png")
print(len(files))
