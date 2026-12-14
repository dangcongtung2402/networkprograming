from pathlib import Path

import pypdfium2 as pdfium
from PIL import Image
from PIL import ImageDraw


PDF = Path(r"C:\Users\ADMIN\Downloads\2021-Giao_trinh_Lap_trinh_mang_TCPSocket (1).pdf")
OUT = Path(r"E:\LTMDITU\bao-cao\assets\textbook-pages")
OUT.mkdir(parents=True, exist_ok=True)

document = pdfium.PdfDocument(str(PDF))
for page_number in (2, 3, 4, 5, 6, 11):
    page = document[page_number - 1]
    bitmap = page.render(scale=3.0, rotation=0)
    image = bitmap.to_pil()
    image.save(OUT / f"giao-trinh-page-{page_number:02d}.png")
    print(page_number, image.size)

# Cắt riêng các hình của giáo trình để đưa vào báo cáo; không giữ số trang,
# tiêu đề đầu trang hay đoạn văn xung quanh.
crops = {
    "mo-hinh-socket-tcp-ip.png": (3, (590, 1185, 1180, 1670)),
    "mo-hinh-client-server-socket.png": (3, (360, 2160, 1410, 2340)),
    "mo-hinh-server-da-luong.png": (11, (590, 830, 1175, 1275)),
    "mo-hinh-chi-tiet-server-da-luong.png": (11, (360, 1430, 1420, 1835)),
}
assets = OUT.parent
for name, (page_number, box) in crops.items():
    source = Image.open(OUT / f"giao-trinh-page-{page_number:02d}.png")
    cropped = source.crop(box)
    cropped.save(assets / name)
    print(name, cropped.size)

for page_number in (3, 11):
    source = Image.open(OUT / f"giao-trinh-page-{page_number:02d}.png").convert("RGB")
    draw = ImageDraw.Draw(source)
    for x in range(0, source.width, 200):
        draw.line((x, 0, x, source.height), fill=(220, 0, 0), width=2)
        draw.text((x + 4, 4), str(x), fill=(220, 0, 0))
    for y in range(0, source.height, 200):
        draw.line((0, y, source.width, y), fill=(220, 0, 0), width=2)
        draw.text((4, y + 4), str(y), fill=(220, 0, 0))
    source.save(OUT / f"giao-trinh-page-{page_number:02d}-grid.png")
