from pathlib import Path
import json
import re

from pypdf import PdfReader
from pdf2image import convert_from_path
from PIL import Image, ImageDraw, ImageFont


PDFS = {
    "webrtc": Path(r"C:\Users\ADMIN\Downloads\[studocu.com] - BÁO CÁO BÀI TẬP LỚN - HỆ THỐNG HỌP TRỰC TUYẾN SỬ DỤNG WEBRTC 23IT.B198 &.pdf"),
    "ftp": Path(r"C:\Users\ADMIN\Downloads\[studocu.com] - ĐỒ ÁN LẬP TRÌNH MẠNG - XÂY DỰNG CHƯƠNG TRÌNH FTP 22ITe.pdf"),
}

OUT = Path(__file__).resolve().parent


def flatten_outline(items, depth=0):
    rows = []
    for item in items or []:
        if isinstance(item, list):
            rows.extend(flatten_outline(item, depth + 1))
        else:
            rows.append({"depth": depth, "title": str(getattr(item, "title", item))})
    return rows


for label, path in PDFS.items():
    reader = PdfReader(path)
    pages = []
    heading_hits = []
    for index, page in enumerate(reader.pages, start=1):
        text = (page.extract_text() or "").replace("\x00", "")
        pages.append(f"\n===== PAGE {index} =====\n{text}")
        lines = [re.sub(r"\s+", " ", line).strip() for line in text.splitlines()]
        for line in lines:
            if re.match(r"^(CHƯƠNG|Chương|PHẦN|Phần|[0-9]+(?:\.[0-9]+){0,3}\s+|MỤC LỤC|DANH MỤC|LỜI|KẾT LUẬN|TÀI LIỆU)", line):
                heading_hits.append({"page": index, "text": line[:240]})
    (OUT / f"{label}.txt").write_text("\n".join(pages), encoding="utf-8")
    summary = {
        "path": str(path),
        "pages": len(reader.pages),
        "metadata": {str(k): str(v) for k, v in (reader.metadata or {}).items()},
        "outline": flatten_outline(getattr(reader, "outline", [])),
        "heading_hits": heading_hits,
    }
    (OUT / f"{label}-summary.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(f"{label}: {len(reader.pages)} pages, {len(heading_hits)} heading-like lines")


def make_montage(label, page_numbers):
    path = PDFS[label]
    rendered = []
    poppler = r"C:\Users\ADMIN\.cache\codex-runtimes\codex-primary-runtime\dependencies\native\poppler\Library\bin"
    for page_number in page_numbers:
        image = convert_from_path(
            path,
            dpi=90,
            first_page=page_number,
            last_page=page_number,
            poppler_path=poppler,
        )[0]
        image.thumbnail((520, 720))
        tile = Image.new("RGB", (540, 765), "white")
        tile.paste(image, ((540 - image.width) // 2, 30))
        ImageDraw.Draw(tile).text((12, 8), f"{label} - trang {page_number}", fill="black")
        rendered.append(tile)
    cols = 3
    rows = (len(rendered) + cols - 1) // cols
    montage = Image.new("RGB", (cols * 540, rows * 765), "#d9d9d9")
    for index, tile in enumerate(rendered):
        montage.paste(tile, ((index % cols) * 540, (index // cols) * 765))
    montage.save(OUT / f"{label}-montage.png")


make_montage("webrtc", [1, 2, 5, 6, 10, 13, 18, 28, 32, 40, 50, 61])
make_montage("ftp", [2, 3, 5, 7, 8, 9, 13, 22, 27, 30, 32, 33])
