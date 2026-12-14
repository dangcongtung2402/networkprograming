from pathlib import Path
from zipfile import ZipFile,ZIP_DEFLATED
from lxml import etree as E
from copy import deepcopy
import json,re

q=Path('bao-cao/qa/final-review-20261127')
source=q/'current-snapshot.docx'
target=Path('bao-cao/DiTuVippro_BaoCao_HoanThien_RaSoatCuoi.docx')
W='http://schemas.openxmlformats.org/wordprocessingml/2006/main'
ns={'w':W}
def tag(n):return '{'+W+'}'+n
def el(n,attrs=None,text=None):
    e=E.Element(tag(n))
    for k,v in (attrs or {}).items():e.set(tag(k),str(v))
    if text is not None:e.text=text
    return e
def setprop(par,n,attrs):
    e=par.find(tag(n))
    if e is None:e=el(n);par.append(e)
    for k,v in attrs.items():e.set(tag(k),str(v))
    return e
with ZipFile(source) as z:files={n:z.read(n) for n in z.namelist()}
x=E.fromstring(files['word/document.xml']);body=x.find(tag('body'))
tables=json.loads((q/'tables.json').read_text(encoding='utf-8'))
tables[8][-1][1]='Kết xuất sơ đồ phân tích và thiết kế từ tệp .puml.'
tables[10][4][2]='Tin xuất hiện trong lịch sử và số chưa đọc được đồng bộ.'
widths=[
 [1700,7371],[850,3050,5171],[3000,4400,1671],[2400,3335,3336],
 [850,2400,5821],[1900,1900,5271],[2100,2600,4371],[2100,2600,4371],
 [2000,7071],[2350,750,700,5271],[1300,3300,4471],
]
def table(rows,ws):
    t=el('tbl');pr=el('tblPr')
    pr.append(el('tblW',{'w':sum(ws),'type':'dxa'}))
    pr.append(el('jc',{'val':'center'}))
    pr.append(el('tblInd',{'w':0,'type':'dxa'}))
    pr.append(el('tblCellSpacing',{'w':0,'type':'dxa'}))
    borders=el('tblBorders')
    for side in ['top','left','bottom','right','insideH','insideV']:
        borders.append(el(side,{'val':'single','sz':4,'color':'B8B8B8'}))
    pr.append(borders);pr.append(el('tblLayout',{'type':'fixed'}))
    mar=el('tblCellMar')
    for side,v in [('top',65),('bottom',65),('left',90),('right',90)]:
        mar.append(el(side,{'w':v,'type':'dxa'}))
    pr.append(mar);t.append(pr)
    grid=el('tblGrid')
    for w in ws:grid.append(el('gridCol',{'w':w}))
    t.append(grid)
    for i,values in enumerate(rows):
        rr=el('tr');rp=el('trPr');rp.append(el('cantSplit'))
        if i==0:rp.append(el('tblHeader'))
        rr.append(rp)
        for j,(w,value) in enumerate(zip(ws,values)):
            c=el('tc');cp=el('tcPr');cp.append(el('tcW',{'w':w,'type':'dxa'}))
            cp.append(el('vAlign',{'val':'center'}))
            if i==0:cp.append(el('shd',{'fill':'EEEEEE','val':'clear'}))
            c.append(cp)
            p=el('p');pp=el('pPr');pp.append(el('pStyle',{'val':'Normal'}))
            pp.append(el('ind',{'left':0,'right':0,'firstLine':0}))
            pp.append(el('spacing',{'before':0,'after':0,'line':252,'lineRule':'auto'}))
            pp.append(el('jc',{'val':'center' if i==0 or value.isdigit() or value.startswith('LAN-') else 'left'}))
            pp.append(el('widowControl',{'val':0}))
            if i==0:pp.append(el('keepNext'))
            p.append(pp)
            r=el('r');rpr=el('rPr')
            rpr.append(el('rFonts',{'ascii':'Times New Roman','hAnsi':'Times New Roman','eastAsia':'Times New Roman','cs':'Times New Roman'}))
            rpr.append(el('sz',{'val':24}));rpr.append(el('szCs',{'val':24}))
            rpr.append(el('color',{'val':'000000'}));rpr.append(el('lang',{'val':'vi-VN'}))
            if i==0:rpr.append(el('b'))
            r.append(rpr);r.append(el('t',text=value));p.append(r);c.append(p);rr.append(c)
        t.append(rr)
    return t
old_tables=body.findall(tag('tbl'))
assert len(old_tables)==len(tables)==11
for old,rows,ws in zip(old_tables,tables,widths):body.replace(old,table(rows,ws))

changes=[]
def text(p):return ''.join(p.xpath('.//w:t/text()',namespaces=ns))
def replace(p,new):
    before=text(p)
    props=p.find(tag('pPr'))
    for c in list(p):
        if c is not props and c.tag not in [tag('bookmarkStart'),tag('bookmarkEnd')]:p.remove(c)
    r=el('r');r.append(el('t',text=new));p.append(r)
    changes.append({'old':before,'new':new})
for p in body.findall(tag('p')):
    tx=text(p)
    if tx.startswith('S2.4. '):replace(p,tx[1:])
    elif 'Cặp requestId giúp' in tx:replace(p,tx.replace('Cặp requestId giúp','Trường requestId giúp'))
    elif tx.startswith('Cài JDK, Maven và MySQL trên máy phù hợp.'):
        replace(p,'Cài JDK, Maven và MySQL trên máy phù hợp. Từ thư mục có pom.xml, mở tệp src/main/resources/database/dituvippro.sql trong MySQL Workbench và thực thi để tạo cơ sở dữ liệu cùng các bảng. Tài khoản thực thi phải có quyền tạo và cập nhật cơ sở dữ liệu.')
    elif tx.startswith('Trong MySQL Workbench, mở tệp lược đồ của dự án'):
        body.remove(p);changes.append({'old':tx,'new':'Removed duplicate setup instruction'})
    elif tx=='Khởi động bằng tệp run-server.bat trong thư mục dự án.':
        body.remove(p);changes.append({'old':tx,'new':'Removed duplicate launch instruction'})
    elif tx.startswith('Xác nhận đã lưu cho biết máy chủ đã tiếp nhận tin vào lịch sử.'):
        body.remove(p);changes.append({'old':tx,'new':'Removed repeated delivery/read explanation already covered in sections 2.5.1 and 2.5.4'})
    elif tx.startswith('Trong chồng TCP/IP, Packet JSON thuộc tầng Ứng dụng'):
        replace(p,'Trong chồng TCP/IP, bản tin JSON và quy ước trao đổi thuộc tầng Ứng dụng; TCP cung cấp dịch vụ Giao vận qua giao diện Socket. IP đảm nhiệm định địa chỉ, còn Ethernet hoặc Wi-Fi cung cấp truy cập mạng. Thử PING/PONG ở tầng ứng dụng giúp kiểm tra khả năng trao đổi bản tin trước khi đối chiếu lỗi đăng nhập hoặc lỗi xử lý nghiệp vụ.')
    elif tx.startswith('[2] Lê Cao Sơn Tiến'):
        replace(p,'[2] Lê Cao Sơn Tiến và Trần Viết Đạt, Báo cáo Lập trình mạng R-Connect. Tham khảo cấu trúc trình bày và phần lý thuyết chung.')

paragraphs=body.findall(tag('p'))
start=next(i for i,p in enumerate(paragraphs) if text(p)=='KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN')
end=next(i for i,p in enumerate(paragraphs) if i>start and text(p)=='TÀI LIỆU THAM KHẢO')
old_conclusion=paragraphs[start+1:end]
prototype=deepcopy(next(p for p in old_conclusion if text(p)))
conclusion=[
 'Sau khi học môn Lập trình mạng và thực hiện đồ án DiTuVippro, nhóm đã củng cố kiến thức về mô hình Client–Server, địa chỉ IP, cổng dịch vụ, TCP và UDP. Việc đối chiếu mô hình OSI với chồng giao thức TCP/IP giúp nhóm hiểu quá trình dữ liệu đi từ giao diện ứng dụng qua kết nối mạng đến máy chủ, đồng thời phân biệt lỗi đường truyền với lỗi xác thực và xử lý nghiệp vụ.',
 'Về thực hành, nhóm đã vận dụng Java Socket để thiết lập kết nối, trao đổi bản tin JSON theo dòng và xử lý nhiều phiên bằng nhóm luồng. Nhóm biết tổ chức yêu cầu, phản hồi và sự kiện; quản lý tài khoản đã đăng nhập; phối hợp giao diện JavaFX với xử lý nền và lưu dữ liệu bằng MySQL. Các chức năng nhắn tin, chia sẻ tệp và gọi thoại là những tình huống cụ thể để áp dụng các kiến thức này.',
 'Quá trình thực hiện đồ án cũng giúp nhóm rèn luyện kỹ năng phân tích yêu cầu, vẽ sơ đồ hệ thống, đọc nhật ký lỗi và xây dựng ca kiểm thử. Nhóm nhận thấy kết quả kiểm thử từng lớp cần được đối chiếu với kiểm thử tích hợp trên nhiều máy, vì chất lượng hoạt động còn phụ thuộc đường truyền, thiết bị âm thanh và cách phối hợp các thành phần.',
 'Kết quả đạt được là một ứng dụng mạng xã hội trong phạm vi LAN cùng bộ tài liệu phân tích, thiết kế và hướng dẫn sử dụng. Trong thời gian tới, nhóm có thể tiếp tục đo độ trễ khi truyền tệp và gọi thoại đồng thời, hoàn thiện phân quyền tải tệp, bổ sung mã hóa đường truyền và kiểm thử tải. Đây là cơ sở để vận dụng kiến thức của môn học vào những ứng dụng mạng có yêu cầu cao hơn.',
]
anchor=paragraphs[start];index=body.index(anchor)+1
for p in old_conclusion:body.remove(p)
for value in conclusion:
    p=deepcopy(prototype)
    for b in p.xpath('.//w:bookmarkStart|.//w:bookmarkEnd',namespaces=ns):b.getparent().remove(b)
    replace(p,value);body.insert(index,p);index+=1
files['word/document.xml']=E.tostring(x,xml_declaration=True,encoding='UTF-8',standalone=True)

for name in list(files):
    if not name.startswith(('word/header','word/footer')) or not name.endswith('.xml'):continue
    part=E.fromstring(files[name])
    for e in part.xpath('//w:tblBorders/*',namespaces=ns):
        if e.get(tag('val')) not in ('none','nil'):
            e.set(tag('val'),'single');e.set(tag('sz'),'4');e.set(tag('color'),'808080')
    for e in part.xpath('//w:pBdr|//w:tcBorders',namespaces=ns):e.getparent().remove(e)
    if name.startswith('word/footer'):
        for t in part.xpath('//w:t',namespaces=ns):
            if t.text and len(t.text)-len(t.text.lstrip())>=5:t.text=t.text.lstrip()
        for p in part.xpath('//w:tbl//w:p',namespaces=ns):
            pp=p.find(tag('pPr'))
            if pp is None:pp=el('pPr');p.insert(0,pp)
            setprop(pp,'spacing',{'before':0,'after':0,'line':240,'lineRule':'auto'})
            setprop(pp,'ind',{'left':0,'right':0,'firstLine':0})
    files[name]=E.tostring(part,xml_declaration=True,encoding='UTF-8',standalone=True)

with ZipFile(target,'w',ZIP_DEFLATED) as z:
    for n,data in files.items():z.writestr(n,data)
(q/'editorial-changes.json').write_text(json.dumps(changes,ensure_ascii=False,indent=2),encoding='utf-8')
assert len(x.xpath('/w:document/w:body/w:tbl',namespaces=ns))==11
assert not x.xpath('/w:document/w:body/w:tbl//w:tbl',namespaces=ns)
assert not x.xpath('/w:document/w:body/w:tbl//w:drawing|/w:document/w:body/w:tbl//w:pict',namespaces=ns)
print('Rebuilt 11 plain tables; cleaned header/footer rules; updated conclusion and',len(changes),'editorial changes.')
print(target.resolve())
