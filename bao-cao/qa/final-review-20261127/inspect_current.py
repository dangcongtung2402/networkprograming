from pathlib import Path
from lxml import etree as E
from zipfile import ZipFile, ZIP_DEFLATED
import base64,json,re,difflib
q=Path('bao-cao/qa/final-review-20261127')
pkg='http://schemas.microsoft.com/office/2006/xmlPackage'
ct='http://schemas.openxmlformats.org/package/2006/content-types'
flat=E.parse(str(q/'current-flat.xml'))
types=E.Element('{'+ct+'}Types',nsmap={None:ct})
with ZipFile(q/'current-snapshot.docx','w',ZIP_DEFLATED) as z:
    for p in flat.getroot():
        name=p.get('{'+pkg+'}name').lstrip('/')
        typ=p.get('{'+pkg+'}contentType')
        xml=p.find('{'+pkg+'}xmlData')
        if xml is not None:data=E.tostring(xml[0],xml_declaration=True,encoding='UTF-8',standalone=True)
        else:data=base64.b64decode(p.findtext('{'+pkg+'}binaryData'))
        z.writestr(name,data)
        E.SubElement(types,'{'+ct+'}Override',PartName='/'+name,ContentType=typ)
    z.writestr('[Content_Types].xml',E.tostring(types,xml_declaration=True,encoding='UTF-8',standalone=True))
ns={'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main','mc':'http://schemas.openxmlformats.org/markup-compatibility/2006'}
def tree(path):
    with ZipFile(path) as z:x=E.fromstring(z.read('word/document.xml'))
    for a in x.xpath('//mc:AlternateContent',namespaces=ns):
        c=a.find('mc:Choice',ns)
        if c is None:c=a.find('mc:Fallback',ns)
        par=a.getparent();idx=par.index(a)
        for e in list(c):par.insert(idx,e);idx+=1
        par.remove(a)
    return x
x=tree(q/'current-snapshot.docx')
old=tree('bao-cao/DiTuVippro_BaoCao_HoanThien_ThuyetMinh.docx')
tx=lambda root:[''.join(p.xpath('.//w:t/text()',namespaces=ns)) for p in root.xpath('/w:document/w:body/w:p',namespaces=ns)]
diff='\n'.join(difflib.unified_diff(tx(old),tx(x),fromfile='saved',tofile='current',lineterm=''))
(q/'current-changes.txt').write_text(diff,encoding='utf-8')
lines=[];tables=[]
for i,t in enumerate(x.xpath('/w:document/w:body/w:tbl',namespaces=ns)):
    rows=[]
    for r in t.findall('w:tr',ns):
        values=[]
        for c in r.findall('w:tc',ns):
            def visible(node):
                if node.tag=='{'+ns['w']+'}t':return node.text or ''
                if node.tag in ['{'+ns['w']+'}br','{'+ns['w']+'}tab']:return ' '
                return ''.join(visible(n) for n in node)+(' ' if node.tag=='{'+ns['w']+'}p' else '')
            value=re.sub(r'\s+',' ',visible(c)).strip()
            values.append(re.sub(r'\s+([,.;:!?])',r'\1',value))
        rows.append(values)
    tables.append(rows);lines.append('TABLE '+str(i));lines+=[' | '.join(r) for r in rows]
lines.append('BODY PARAGRAPHS')
for i,p in enumerate(x.xpath('/w:document/w:body/w:p',namespaces=ns)):
    st=p.xpath('w:pPr/w:pStyle/@w:val',namespaces=ns)
    lines.append(f'{i:03} [{st[0] if st else "Normal"}] '+''.join(p.xpath('.//w:t/text()',namespaces=ns)))
(q/'content-review.txt').write_text('\n'.join(lines),encoding='utf-8')
(q/'tables.json').write_text(json.dumps(tables,ensure_ascii=False,indent=2),encoding='utf-8')
print('Snapshot extracted; tables',len(tables),'body paragraphs',len(tx(x)))
print(diff[:18000] if diff else 'No body text differences in the currently open copy')
