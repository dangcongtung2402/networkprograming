import pypdf

reader = pypdf.PdfReader("C:/Users/ADMIN/.gemini/antigravity/brain/9ee4b8cd-cbc0-434e-bc50-36f3203a8a0b/.user_uploaded/media_1793672472115_f74c1181.pdf")

with open("bao-cao/anp_topology.txt", "w", encoding="utf-8") as f:
    for p in range(15, 25): # pages around chapter 2
        f.write(f"--- PAGE {p+1} ---\n")
        f.write(reader.pages[p].extract_text() or "")
        f.write("\n\n")

print("Wrote topology pages from ANP.")
