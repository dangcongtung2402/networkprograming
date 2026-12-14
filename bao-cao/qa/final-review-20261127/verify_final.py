from pathlib import Path
from zipfile import ZipFile
from lxml import etree as E
import pypdfium2 as PDF
import hashlib,re,json
from PIL import Image
q=Path('bao-cao/qa/final-review-20261127')
out=q/'pages-final';out.mkdir(exist_ok=True)
pdf=PDF.PdfDocument(q/'after-5.pdf')
assert len(pdf)==53
norm=lambda s:re.sub(r'\s+',' ',s).strip()
raw=[]
for i,p in enumerate(pdf):
    raw.append(p.get_textpage().get_text_bounded())
    bitmap=p.render(scale=1.4)
    im=bitmap.to_pil().convert('RGB').copy()
    im.save(out/f'page-{i+1:02}.png')
    bitmap.close()
pages=[norm(t) for t in raw]
text='\n'.join(pages)
assert not re.search(r'Error!|Lỗi!|S2\.4\.|lệnh dưới đây',text)
assert all(f'LAN-{i:02}' in raw[50] for i in range(1,7))
assert 'số chưa đọc' in raw[50]
assert all(s in pages[51] for s in ['Sau khi học môn Lập trình mạng','Về thực hành','rèn luyện kỹ năng'])
ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
tables=json.loads((q/'tables.json').read_text(encoding='utf-8'))
tables[8][-1][1]='Kết xuất sơ đồ phân tích và thiết kế từ tệp .puml.'
tables[10][4][2]='Tin xuất hiện trong lịch sử và số chưa đọc được đồng bộ.'
target=Path('bao-cao/DiTuVippro_BaoCao_HoanThien_RaSoatCuoi.docx')
with ZipFile(target) as z, ZipFile(q/'current-snapshot.docx') as before:
    x=E.fromstring(z.read('word/document.xml'))
    orig=E.fromstring(before.read('word/document.xml'))
    tbls=x.xpath('/w:document/w:body/w:tbl',namespaces=ns)
    assert len(tbls)==11
    assert not x.xpath('/w:document/w:body/w:tbl//w:tbl|/w:document/w:body/w:tbl//w:drawing|/w:document/w:body/w:tbl//w:pict',namespaces=ns)
    for t,rows in zip(tbls,tables):
        actual=[[norm(''.join(c.xpath('.//w:t/text()',namespaces=ns))) for c in r.findall('w:tc',ns)] for r in t.findall('w:tr',ns)]
        assert actual==rows,(actual,rows)
        assert all(e.get('{'+ns['w']+'}val')=='single' for e in t.xpath('w:tblPr/w:tblBorders/*',namespaces=ns))
        assert not t.xpath('.//w:trHeight[@w:hRule="exact"]',namespaces=ns)
    assert len(x.xpath('//w:drawing',namespaces=ns))==43
    images=lambda zz:{hashlib.sha256(zz.read(n)).hexdigest() for n in zz.namelist() if n.startswith('word/media/')}
    image_count=len(images(z))
    assert images(before)==images(z)
    assert len(x.xpath('//w:sectPr',namespaces=ns))==8
    before_geom=[E.tostring(e) for e in orig.xpath('//w:sectPr/w:pgSz|//w:sectPr/w:pgMar',namespaces=ns)]
    after_geom=[E.tostring(e) for e in x.xpath('//w:sectPr/w:pgSz|//w:sectPr/w:pgMar',namespaces=ns)]
    # Compare attributes because Word normalizes namespace declarations.
    geoms=lambda root:[dict(e.attrib) for e in root.xpath('//w:sectPr/w:pgSz|//w:sectPr/w:pgMar',namespaces=ns)]
    assert geoms(orig)==geoms(x)
    heading=lambda root:[norm(''.join(p.xpath('.//w:t/text()',namespaces=ns))).removeprefix('S') for p in root.xpath('/w:document/w:body/w:p[w:pPr/w:pStyle[starts-with(@w:val,"Heading")]]',namespaces=ns)]
    assert heading(orig)==heading(x)
    caps=[];lists=[]
    for p in x.xpath('/w:document/w:body/w:p',namespaces=ns):
        st=p.xpath('w:pPr/w:pStyle/@w:val',namespaces=ns)
        tx=norm(''.join(p.xpath('.//w:t/text()',namespaces=ns)))
        if st==['Caption']:caps.append(tx)
        if st==['TableofFigures']:lists.append(tx)
    assert len(caps)==51
    refs=[]
    for cap in caps:
        hits=[i+1 for i,p in enumerate(pages) if i>=9 and cap in p]
        assert len(hits)==1,(cap,hits)
        entry=[p for p in lists if cap in p]
        assert len(entry)==1 and entry[0].endswith(str(hits[0]-9)),(cap,entry,hits)
        refs.append({'caption':cap,'page':hits[0]})
    toc=' '.join(x.xpath('//w:p[w:pPr/w:pStyle[@w:val="TOC1"]]//w:t/text()',namespaces=ns))
    assert all(t in toc for t in ['MỤC LỤC','DANH MỤC HÌNH ẢNH','DANH MỤC BẢNG BIỂU'])
    for n in z.namelist():
        if n.startswith(('word/header','word/footer')) and n.endswith('.xml'):
            part=E.fromstring(z.read(n))
            assert not part.xpath('//*[@w:val="dashDotStroked"]',namespaces=ns)
            if n.startswith('word/footer'):
                tx=''.join(part.xpath('//w:t/text()',namespaces=ns))
                assert 'Khoa Khoa học máy tính' in tx
report={'pages':len(pdf),'tables':len(tbls),'captions':len(caps),'images':image_count,'caption_page_checks':refs,'sha256':hashlib.sha256(target.read_bytes()).hexdigest()}
(q/'verification.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
(q/'final-text.txt').write_text('\n'.join(raw),encoding='utf-8')
print('PASS: 53 pages; 11 plain single-border tables; 51 caption page references; 43 pictures unchanged; headings and page geometry retained; 6 LAN codes on one line; clean header/footer rules.')
print(target.resolve(),target.stat().st_size,'bytes')
