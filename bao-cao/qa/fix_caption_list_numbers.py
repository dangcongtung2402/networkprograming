from pathlib import Path
from tempfile import NamedTemporaryFile
from zipfile import ZipFile, ZIP_DEFLATED
import re

from lxml import etree


DOCX = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_DinhDangHoanThien.docx")
NS = {"w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main"}


def paragraph_text(paragraph):
    return "".join(paragraph.xpath(".//w:t/text()", namespaces=NS)).strip()


with ZipFile(DOCX, "r") as source:
    document_xml = source.read("word/document.xml")
    root = etree.fromstring(document_xml)

    section = None
    figure_number = 0
    table_number = 0
    for paragraph in root.xpath(".//w:body//w:p", namespaces=NS):
        text = paragraph_text(paragraph)
        if text == "DANH MỤC HÌNH ẢNH":
            section = "figures"
            continue
        if text == "DANH MỤC BẢNG":
            section = "tables"
            continue
        if text == "DANH MỤC TỪ VIẾT TẮT":
            section = None
            continue

        if section == "figures" and re.match(r"^Hình\s*\.", text):
            figure_number += 1
            for node in paragraph.xpath(".//w:t", namespaces=NS):
                if node.text and re.search(r"Hình\s*\.", node.text):
                    node.text = re.sub(r"Hình\s*\.", f"Hình {figure_number}.", node.text, count=1)
                    break
        elif section == "tables" and re.match(r"^Bảng\s*\.", text):
            table_number += 1
            for node in paragraph.xpath(".//w:t", namespaces=NS):
                if node.text and re.search(r"Bảng\s*\.", node.text):
                    node.text = re.sub(r"Bảng\s*\.", f"Bảng {table_number}.", node.text, count=1)
                    break

    updated = etree.tostring(root, xml_declaration=True, encoding="UTF-8", standalone="yes")

    with NamedTemporaryFile(delete=False, suffix=".docx", dir=DOCX.parent) as handle:
        temp_path = Path(handle.name)

    with ZipFile(temp_path, "w", ZIP_DEFLATED) as target:
        for item in source.infolist():
            data = updated if item.filename == "word/document.xml" else source.read(item.filename)
            target.writestr(item, data)

temp_path.replace(DOCX)
print(f"figures={figure_number} tables={table_number}")
