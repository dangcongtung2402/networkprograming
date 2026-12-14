from pathlib import Path
from PIL import Image, ImageDraw

src = Path(r"E:\LTMDITU\bao-cao\so-do")
files = sorted(src.glob("*.png"))
tiles = []
for path in files:
    image = Image.open(path).convert("RGB")
    image.thumbnail((480, 430))
    tile = Image.new("RGB", (500, 475), "white")
    tile.paste(image, ((500 - image.width) // 2, 35))
    ImageDraw.Draw(tile).text((10, 10), path.name, fill="black")
    tiles.append(tile)
cols = 4
rows = (len(tiles) + cols - 1) // cols
out = Image.new("RGB", (cols * 500, rows * 475), "#d9d9d9")
for index, tile in enumerate(tiles):
    out.paste(tile, ((index % cols) * 500, (index // cols) * 475))
out.save(Path(__file__).with_name("diagrams-montage.png"))
print(len(files))
