from pathlib import Path
import json
import re
import sys

from docx import Document
from pypdf import PdfReader

root = Path(r"E:\LTMDITU\bao-cao")
docx_path = root / "Báo cáo Lập trình mạng - Bản hoàn thiện.docx"
pdf_path = root / "qa" / "rebuild" / "word-export.pdf"
manifest_path = root / "qa" / "rebuild" / "final-manifest.json"


def norm(value):
    return re.sub(r"\s+", "", value or "")


doc = Document(docx_path)
reader = PdfReader(pdf_path)
pages = [(page.extract_text() or "") for page in reader.pages]
normalized = [norm(text) for text in pages]
sys.stdout.reconfigure(encoding="utf-8")
body_start = max(
    i for i, text in enumerate(pages)
    if ("MỞ ĐẦU" in text or "PHẦN MỞ ĐẦU" in text) and "Giới thiệu" in text
)
manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
errors = []

for item in manifest:
    caption = item["caption"]
    matches = [i for i, text in enumerate(normalized) if i >= body_start and norm(caption) in text]
    if len(matches) != 1:
        errors.append(("caption-count", caption, matches))
        continue
    page_index = matches[0]
    if item.get("next") and norm(item["next"]) not in normalized[page_index]:
        errors.append(("detached-description", caption, page_index + 1))
    if not any(norm(caption) in text for text in normalized[:body_start]):
        errors.append(("missing-index", caption))

all_text = "\n".join(paragraph.text for paragraph in doc.paragraphs)
if re.search(r"\[\d+,[^\]]+\]", all_text):
    errors.append(("page-specific-citation",))
for banned in ("8080", "KICK_MEMBER", "MESSAGE_SENT_ACK", "last_seen_message_id"):
    if banned in all_text:
        errors.append(("stale-term", banned))

headings = [p.text for p in doc.paragraphs if p.style.name.startswith("Heading")]
for heading in headings:
    if not any(norm(heading) in text for text in normalized[:body_start]):
        errors.append(("heading-missing-from-toc", heading))

print(f"pages={len(pages)} body_start={body_start + 1} figures={len(doc.inline_shapes)} tables={len(doc.tables)}")
print(f"manifest={len(manifest)} headings={len(headings)} errors={len(errors)}")
for error in errors:
    print(error)
if errors:
    raise SystemExit(1)
