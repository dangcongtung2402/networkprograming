from pathlib import Path
from PIL import Image,ImageDraw
from lxml import etree as E
import pypdfium2 as PDF
from zipfile import ZipFile
import json,re,sys

q=Path('bao-cao/qa/report-vietnamese-diagrams')
version=sys.argv[1] if len(sys.argv)>1 else '1'
d=PDF.PdfDocument(q/f'check-{version}.pdf')
out=q/f'pages-{version}'
out.mkdir(exist_ok=True)
texts=[]
for start in range(0,len(d),12):
 ids=list(range(start,min(start+12,len(d))))
 montage=Image.new('RGB',(1280,400*((len(ids)+3)//4)),'#dfe3e6')
 for j,i in enumerate(ids):
  page=d[i]
  img=page.render(scale=1.4).to_pil().convert('RGB')
  img.save(out/f'page-{i+1:02}.png')
  preview=img.copy();preview.thumbnail((305,365))
  x,y=j%4*320+5,j//4*400+5
  montage.paste(preview,(x,y));ImageDraw.Draw(montage).text((x,y+370),str(i+1),fill='black')
  tx=page.get_textpage().get_text_bounded()
  texts.append(tx)
  lines=[x.strip() for x in tx.splitlines() if x.strip()]
  content=[x for x in lines if not x.startswith(('ĐỒ ÁN MÔN','GVHD:','Khoa Khoa','ĐẶNG CÔNG','HUỲNH DIỆP')) and not re.fullmatch(r'[\divx]+',x)]
  print(f'{i+1:02} {len(tx):4} '+ ' / '.join(content[:2])[:130])
 montage.save(q/f'montage-{version}-{start}.jpg',quality=93)
alltext='\n'.join(texts)
(q/f'pdftext-{version}.txt').write_text(alltext,encoding='utf-8')
assert len(d)<60
assert not any(x in alltext for x in ['Error!','Lỗi! Không tìm','!TEST_RESULT'])
assert 'MỤC LỤC' in texts[4]
assert all(x in '\n'.join(texts[4:7]) for x in ['DANH MỤC HÌNH ẢNH','DANH MỤC BẢNG BIỂU'])
doc=Path('bao-cao/DiTuVippro_BaoCao_HoanThien_ThuyetMinh.docx')
with ZipFile(doc) as z:
 xml=E.fromstring(z.read('word/document.xml'))
 ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main','a':'http://schemas.openxmlformats.org/drawingml/2006/main'}
 sect=xml.xpath('//w:sectPr',namespaces=ns)
 assert len(sect)==8
 assert len(xml.xpath('//w:drawing',namespaces=ns))==43
 import hashlib
 files={hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist() if n.startswith('word/media/')}
 for path in (q/'puml').glob('*.png'):
  assert hashlib.sha256(path.read_bytes()).hexdigest() in files,path.name
 assert len(xml.xpath('/w:document/w:body/w:tbl',namespaces=ns))==11
 print('PASS sections=8 pictures=43 diagrams=36 tables=11')
assert len(list((q/'puml').glob('*.puml')))==36
print('Word/PDF pages',len(d))


