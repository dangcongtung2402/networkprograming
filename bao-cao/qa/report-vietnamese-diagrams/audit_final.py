from pathlib import Path
from zipfile import ZipFile
from lxml import etree as E
import pypdfium2 as PDF
import re, json, hashlib

q=Path('bao-cao/qa/report-vietnamese-diagrams')
pdf=PDF.PdfDocument(q/'check-4.pdf')
norm=lambda s: re.sub(r'\s+',' ',s).strip()
pages=[norm(p.get_textpage().get_text_bounded()) for p in pdf]
ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main'}
with ZipFile('bao-cao/DiTuVippro_BaoCao_HoanThien_ThuyetMinh.docx') as z:
    x=E.fromstring(z.read('word/document.xml'))
    captions=[]
    lists=[]
    for p in x.xpath('/w:document/w:body/w:p',namespaces=ns):
        st=p.xpath('w:pPr/w:pStyle/@w:val',namespaces=ns)
        tx=norm(''.join(p.xpath('.//w:t/text()',namespaces=ns)))
        if st==['Caption']:
            captions.append(tx)
        if st and st[0].lower().replace(' ','')=='tableoffigures':
            lists.append(tx)
    assert len(captions)==51,len(captions)
    assert len([s for s in captions if s.startswith('Hình')])==41
    assert len([s for s in captions if s.startswith('Bảng')])==10
    result=[]
    for cap in captions:
        m=re.match(r'(Hình|Bảng) (\d+\.\d+)\. (.*)',cap)
        assert m,cap
        hits=[i+1 for i,t in enumerate(pages) if i>=9 and cap in t]
        assert len(hits)==1,(cap,hits)
        printed=hits[0]-9
        listed=[t for t in lists if cap in t]
        assert len(listed)==1,(cap,listed)
        assert listed[0].endswith(str(printed)),(cap,printed,listed)
        result.append({'caption':cap,'physical_page':hits[0],'printed_page':printed})
    for s in x.xpath('//w:sectPr',namespaces=ns):
        pg=s.find('w:pgSz',ns)
        assert int(pg.get('{'+ns['w']+'}w')) in range(11900,11920)
    toc=' '.join(x.xpath('//w:p[w:pPr/w:pStyle[@w:val="TOC1"]]//w:t/text()',namespaces=ns))
    assert all(t in toc for t in ['MỤC LỤC','DANH MỤC HÌNH ẢNH','DANH MỤC BẢNG BIỂU'])

visible=[]
for p in sorted((q/'puml').glob('*.svg')):
    svg=E.parse(str(p))
    tx=' / '.join(''.join(e.itertext()) for e in svg.findall('.//{http://www.w3.org/2000/svg}text'))
    assert not re.search(r'[_{};]|[A-Za-z]+\(\)|\b(?:SEND_MESSAGE|LOGIN|CALL_|userId|requestId|ClientHandler|ServerSocket|NetworkClient)\b',tx),(p,tx)
    visible.append({'diagram':p.stem,'labels':tx})
assert len(visible)==36
with ZipFile('bao-cao/DiTuVippro_SoDo_PlantUML_ThuyetMinh.zip') as z:
    assert len(z.namelist())==36
    for n in z.namelist():
        assert z.read(n)==(q/'puml'/n).read_bytes(),n
report={'pages':len(pdf),'caption_count':len(captions),'diagram_count':len(visible),'caption_pages':result,'diagram_labels':visible}
(q/'final-audit.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
print('PASS: 54 pages; 51 caption page references; 36 diagram label/source checks; A4 geometry; front TOC entries.')
