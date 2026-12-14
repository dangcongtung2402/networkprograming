from pathlib import Path
from PIL import Image, ImageDraw


def make_montages(source: Path, output: Path, chunk_size: int = 9) -> None:
    files = sorted(source.glob("page-*.png"), key=lambda path: int(path.stem.split("-")[-1]))
    output.mkdir(parents=True, exist_ok=True)
    for old in output.glob("pages-*.png"):
        old.unlink()

    for start in range(0, len(files), chunk_size):
        chunk = files[start:start + chunk_size]
        canvas = Image.new("RGB", (3 * 430, 3 * 620), "#d0d0d0")
        for index, path in enumerate(chunk):
            image = Image.open(path).convert("RGB")
            image.thumbnail((410, 580))
            tile = Image.new("RGB", (430, 620), "white")
            tile.paste(image, ((430 - image.width) // 2, 30))
            ImageDraw.Draw(tile).text((10, 8), f"Trang {start + index + 1}", fill="black")
            canvas.paste(tile, ((index % 3) * 430, (index // 3) * 620))
        canvas.save(output / f"pages-{start + 1:02d}-{start + len(chunk):02d}.png")


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    make_montages(args.source, args.output)
