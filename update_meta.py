import zipfile
import tempfile
import os
import shutil

def update_pages_meta(docx_path, page_count=56):
    temp_dir = tempfile.mkdtemp()
    temp_zip = os.path.join(temp_dir, "temp.zip")
    with zipfile.ZipFile(docx_path, 'r') as zin, zipfile.ZipFile(temp_zip, 'w', compression=zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == 'docProps/app.xml':
                xml = data.decode('utf-8')
                import re
                xml = re.sub(r'<Pages>\d+</Pages>', f'<Pages>{page_count}</Pages>', xml)
                data = xml.encode('utf-8')
            zout.writestr(item, data)
    shutil.move(temp_zip, docx_path)
    shutil.rmtree(temp_dir)
    print(f"Updated {docx_path} metadata to {page_count} pages.")

update_pages_meta("e:/LTMDITU/bao-cao/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx", 56)
update_pages_meta("C:/Users/ADMIN/Downloads/DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx", 56)
