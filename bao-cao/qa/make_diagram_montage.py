from pathlib import Path
from PIL import Image, ImageDraw
import sys


source = Path(sys.argv[1])
output = Path(sys.argv[2])
files = sorted(source.glob("*.png"))
tiles = []
for path in files:
    image = Image.open(path).convert("RGB")
    image.thumbnail((650, 520))
    tile = Image.new("RGB", (680, 570), "white")
    tile.paste(image, ((680 - image.width) // 2, 40))
    ImageDraw.Draw(tile).text((12, 12), path.name, fill="black")
    tiles.append(tile)

columns = 3
rows = (len(tiles) + columns - 1) // columns
montage = Image.new("RGB", (columns * 680, rows * 570), "#d9d9d9")
for index, tile in enumerate(tiles):
    montage.paste(tile, ((index % columns) * 680, (index // columns) * 570))
montage.save(output)
print(f"diagrams={len(files)} output={output}")
