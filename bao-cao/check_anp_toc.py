import sys
import pypdf

reader = pypdf.PdfReader("C:/Users/ADMIN/.gemini/antigravity/brain/9ee4b8cd-cbc0-434e-bc50-36f3203a8a0b/.user_uploaded/media_1793672472115_f74c1181.pdf")
print("Total pages in ANP:", len(reader.pages))

# Check table of contents (first 25 pages)
for p in range(5, 20):
    t = reader.pages[p].extract_text() or ""
    if "contents" in t.lower() or "chapter" in t.lower():
        for line in t.splitlines():
            if any(k in line.lower() for k in ["chapter", "star", "ring", "bus", "topology", "architecture", "socket"]):
                print(f"P{p+1}: {line}")
