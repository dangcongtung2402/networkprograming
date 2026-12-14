from __future__ import annotations

import re
import sys
import zipfile
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from lxml import etree
from pypdf import PdfReader


DOCX = Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienSoDo.docx")
PDF = Path(r"E:\LTMDITU\bao-cao\qa\DiTuVippro_BaoCao_LapTrinhMang_HoanThienSoDo.pdf")
PUML_DIR = Path(r"E:\LTMDITU\bao-cao\diagrams-revised")


def main() -> None:
    sys.stdout.reconfigure(encoding="utf-8")
    with zipfile.ZipFile(DOCX) as archive:
        assert archive.testzip() is None, "DOCX ZIP is corrupt"
        xml_files = [name for name in archive.namelist() if name.endswith(".xml")]
        roots = [etree.fromstring(archive.read(name)) for name in xml_files]

    ns = {
        "w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main",
        "a": "http://schemas.openxmlformats.org/drawingml/2006/main",
    }
    page_borders = sum(len(root.xpath(".//w:pgBorders", namespaces=ns)) for root in roots)

    font_values: set[str] = set()
    theme_font_refs = 0
    for root in roots:
        for node in root.xpath(".//w:rFonts", namespaces=ns):
            for key in ("ascii", "hAnsi", "eastAsia", "cs"):
                value = node.get(f"{{{ns['w']}}}{key}")
                if value:
                    font_values.add(value)
        for node in root.xpath(".//*[@a:typeface]", namespaces=ns):
            value = node.get(f"{{{ns['a']}}}typeface")
            if value and not value.startswith("+"):
                font_values.add(value)
        theme_font_refs += len(root.xpath(".//*[@w:asciiTheme or @w:hAnsiTheme or @w:eastAsiaTheme or @w:cstheme]", namespaces=ns))

    document = Document(DOCX)
    body_text = "\n".join(paragraph.text for paragraph in document.paragraphs)
    use_case_hits = re.findall(r"\buse\s*case\b", body_text, flags=re.IGNORECASE)

    image_paragraphs = []
    def effective_alignment(paragraph):
        if paragraph.alignment is not None:
            return paragraph.alignment
        style = paragraph.style
        while style is not None:
            if style.paragraph_format.alignment is not None:
                return style.paragraph_format.alignment
            style = style.base_style
        return None

    uncentered_images = []
    for index, paragraph in enumerate(document.paragraphs):
        if paragraph._p.xpath(".//w:drawing|.//w:pict"):
            image_paragraphs.append(index)
            if effective_alignment(paragraph) != WD_ALIGN_PARAGRAPH.CENTER:
                uncentered_images.append((index, paragraph.text[:80], effective_alignment(paragraph)))

    figure_captions = [
        paragraph.text.strip()
        for paragraph in document.paragraphs
        if re.match(r"^Hình\s+\d+\.", paragraph.text.strip())
    ]
    uncentered_captions = [
        (index, paragraph.text[:100], paragraph.alignment)
        for index, paragraph in enumerate(document.paragraphs)
        if re.match(r"^Hình\s+\d+\.", paragraph.text.strip())
        and effective_alignment(paragraph) != WD_ALIGN_PARAGRAPH.CENTER
    ]

    forbidden_tokens = re.compile(
        r"println|readLine|CompletableFuture|Platform\.runLater|\bUI\b|UUID",
        flags=re.IGNORECASE,
    )
    diagram_token_hits = []
    for path in sorted(PUML_DIR.glob("*.puml")):
        matches = sorted(set(forbidden_tokens.findall(path.read_text(encoding="utf-8"))))
        if matches:
            diagram_token_hits.append((path.name, matches))

    page_count = len(PdfReader(str(PDF)).pages)

    print(f"DOCX size: {DOCX.stat().st_size:,} bytes")
    print(f"PDF pages: {page_count}")
    print(f"Page borders: {page_borders}")
    print(f"Font values: {sorted(font_values)}")
    print(f"Theme font refs: {theme_font_refs}")
    print(f"Use Case hits: {len(use_case_hits)}")
    print(f"Image paragraphs: {len(image_paragraphs)}; uncentered: {uncentered_images}")
    print(f"Figure captions: {len(figure_captions)}; uncentered: {uncentered_captions}")
    caption_numbers = [int(re.match(r"^Hình\s+(\d+)\.", caption).group(1)) for caption in figure_captions]
    print(f"Figure caption numbers: {caption_numbers}")
    print(f"Diagram forbidden-token hits: {diagram_token_hits}")

    assert page_count < 60
    assert page_borders == 0
    assert font_values <= {"Times New Roman"}, font_values
    assert theme_font_refs == 0
    assert not use_case_hits
    assert not uncentered_images
    assert not uncentered_captions
    assert not diagram_token_hits
    assert len(figure_captions) == 34
    assert caption_numbers == list(range(1, 35)), caption_numbers
    print("FINAL AUDIT: PASS")


if __name__ == "__main__":
    main()
