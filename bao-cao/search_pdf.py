import sys
import pypdf
# Let's inspect syllabus and curriculum PDFs
pdfs = [
    ("Syllabus", "C:/Users/ADMIN/.gemini/antigravity/brain/9ee4b8cd-cbc0-434e-bc50-36f3203a8a0b/.user_uploaded/media_1793672472110_f6000580.pdf"),
    ("GiaoTrinhTCP", "C:/Users/ADMIN/.gemini/antigravity/brain/9ee4b8cd-cbc0-434e-bc50-36f3203a8a0b/.user_uploaded/media_1793672472110_0b893746.pdf"),
    ("ANP", "C:/Users/ADMIN/.gemini/antigravity/brain/9ee4b8cd-cbc0-434e-bc50-36f3203a8a0b/.user_uploaded/media_1793672472115_f74c1181.pdf"),
]

for label, path in pdfs:
    try:
        reader = pypdf.PdfReader(path)
        print(f"=== {label} (Total pages: {len(reader.pages)}) ===")
        full_text = ""
        for i, page in enumerate(reader.pages):
            text = page.extract_text() or ""
            if any(term in text.lower() for term in ["topology", "hình sao", "hình vòng", "star", "ring", "bus", "mesh"]):
                print(f"  Page {i+1} mentions topology/star/ring/bus")
    except Exception as e:
        print(f"Error {label}: {e}")
