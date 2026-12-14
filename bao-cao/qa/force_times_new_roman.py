from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile
import os
import sys

from lxml import etree


DOCX = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(r"E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx")
TMP = DOCX.with_name(DOCX.stem + "_font_tmp.docx")
FONT = "Times New Roman"

W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
A = "http://schemas.openxmlformats.org/drawingml/2006/main"
M = "http://schemas.openxmlformats.org/officeDocument/2006/math"
NS = {"w": W, "a": A, "m": M}


def set_word_rfonts(rpr):
    rfonts = rpr.find(f"{{{W}}}rFonts")
    if rfonts is None:
        rfonts = etree.Element(f"{{{W}}}rFonts")
        rpr.insert(0, rfonts)
    for name in ("ascii", "hAnsi", "eastAsia", "cs"):
        rfonts.set(f"{{{W}}}{name}", FONT)
    for name in ("asciiTheme", "hAnsiTheme", "eastAsiaTheme", "cstheme"):
        rfonts.attrib.pop(f"{{{W}}}{name}", None)


def ensure_run_properties(run):
    rpr = run.find(f"{{{W}}}rPr")
    if rpr is None:
        rpr = etree.Element(f"{{{W}}}rPr")
        run.insert(0, rpr)
    set_word_rfonts(rpr)


def set_drawing_fonts(rpr):
    for local in ("latin", "ea", "cs"):
        node = rpr.find(f"{{{A}}}{local}")
        if node is None:
            node = etree.Element(f"{{{A}}}{local}")
            rpr.append(node)
        node.set("typeface", FONT)


def patch_xml(name, data):
    parser = etree.XMLParser(remove_blank_text=False, resolve_entities=False)
    try:
        root = etree.fromstring(data, parser)
    except etree.XMLSyntaxError:
        return data

    changed = False

    # Mọi run văn bản trong thân bài, bảng, mục lục, chú thích, header/footer,
    # footnote/endnote, comment và textbox đều nhận font trực tiếp.
    for run in root.xpath(".//w:r", namespaces=NS):
        ensure_run_properties(run)
        changed = True

    # Font kế thừa ở style, docDefaults, paragraph mark và numbering.
    for rpr in root.xpath(".//w:rPr", namespaces=NS):
        set_word_rfonts(rpr)
        changed = True

    # Text DrawingML/SmartArt nếu có.
    for rpr in root.xpath(".//a:rPr | .//a:defRPr | .//a:endParaRPr", namespaces=NS):
        set_drawing_fonts(rpr)
        changed = True

    # Theme major/minor fonts: không để Word quay về Calibri/Cambria.
    if name == "word/theme/theme1.xml":
        for node in root.xpath(".//a:fontScheme//a:latin | .//a:fontScheme//a:ea | .//a:fontScheme//a:cs | .//a:fontScheme//a:font", namespaces=NS):
            node.set("typeface", FONT)
            changed = True

    # Word mặc định dùng Cambria Math; báo cáo không có nhu cầu dùng font riêng
    # cho công thức nên đồng bộ cả thiết lập này về Times New Roman.
    if name == "word/settings.xml":
        for node in root.xpath(".//m:mathFont", namespaces=NS):
            node.set(f"{{{M}}}val", FONT)
            changed = True

    # Loại các khai báo font không còn được sử dụng để tệp không giữ danh sách
    # Calibri/Cambria/Arial/Consolas chỉ do mẫu Word cũ để lại.
    if name == "word/fontTable.xml":
        fonts = root.xpath("./w:font", namespaces=NS)
        for node in fonts:
            if node.get(f"{{{W}}}name") != FONT:
                root.remove(node)
                changed = True

    if not changed:
        return data
    return etree.tostring(root, xml_declaration=True, encoding="UTF-8", standalone=None)


with ZipFile(DOCX, "r") as zin, ZipFile(TMP, "w", ZIP_DEFLATED) as zout:
    for info in zin.infolist():
        data = zin.read(info.filename)
        if info.filename.startswith("word/") and info.filename.endswith(".xml"):
            data = patch_xml(info.filename, data)
        zout.writestr(info, data)

os.replace(TMP, DOCX)
print(DOCX)
