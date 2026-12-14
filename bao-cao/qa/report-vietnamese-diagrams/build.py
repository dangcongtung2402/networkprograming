from pathlib import Path
from zipfile import ZipFile,ZIP_DEFLATED
from copy import deepcopy
from io import BytesIO
from collections import defaultdict,Counter
import hashlib,json,re
from lxml import etree as E
from PIL import Image
import xml.etree.ElementTree as ET

root=Path('bao-cao')
work=root/'qa/report-vietnamese-diagrams'
source=root/'DiTuVippro_BaoCao_LapTrinhMang_TheoMau.docx'
target=root/'DiTuVippro_BaoCao_HoanThien_ThuyetMinh.docx'
NS={
 'w':'http://schemas.openxmlformats.org/wordprocessingml/2006/main',
 'a':'http://schemas.openxmlformats.org/drawingml/2006/main',
 'r':'http://schemas.openxmlformats.org/officeDocument/2006/relationships',
 'wp':'http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing',
 'pic':'http://schemas.openxmlformats.org/drawingml/2006/picture',
}
def tag(n):
 prefix,name=n.split(':');return '{'+NS[prefix]+'}'+name
def el(n,attrs=None,text=None):
 e=E.Element(tag(n))
 for key,v in (attrs or {}).items():e.set(tag(key),str(v))
 if text is not None:e.text=text
 return e
with ZipFile(source) as z:
 files={f.filename:z.read(f) for f in z.infolist()}
 infos=z.infolist()
document=E.fromstring(files['word/document.xml'])
rels=E.fromstring(files['word/_rels/document.xml.rels'])
body=document.find(tag('w:body'))
paragraphs=body.findall(tag('w:p'))
def text(p):
 return ''.join(p.itertext()) if False else ''.join(p.xpath('.//w:t/text()',namespaces=NS))
def plain(p):
 return ''.join(p.xpath('./w:r/w:t/text()',namespaces=NS))
def style(p):
 vals=p.xpath('./w:pPr/w:pStyle/@w:val',namespaces=NS)
 return vals[0] if vals else ''
def replace_text(p,value):
 # Update a plain paragraph while retaining properties and navigation anchors.
 keep={tag('w:pPr'),tag('w:bookmarkStart'),tag('w:bookmarkEnd')}
 rr=p.find(tag('w:r'))
 props=deepcopy(rr.find(tag('w:rPr'))) if rr is not None and rr.find(tag('w:rPr')) is not None else None
 for child in list(p):
  if child.tag not in keep:p.remove(child)
 r=el('w:r')
 if props is not None:r.append(props)
 r.append(el('w:t',text=value))
 end=p.find(tag('w:bookmarkEnd'))
 if end is not None:p.insert(list(p).index(end),r)
 else:p.append(r)
def replace_caption(p,value):
 # Number fields remain refreshable by Word.
 nodes=p.xpath('./w:r/w:t',namespaces=NS)
 assert nodes
 nodes[-1].text='. '+value
 for t in nodes[1:-1]:
  if t.text and t.text.strip() not in ('.',):t.text=''

# Match the reference's heading wording and hierarchy.
heading_map={
'2.2.':'2.2. Mô hình tổng quát Client-Server',
'2.3.':'2.3. Nguyên lý hoạt động của giao thức TCP-UDP',
'2.5.1.':'2.5.1. Kiến trúc và mô hình triển khai Client – Server',
'2.5.2.':'2.5.2. Phân tích tác nhân và yêu cầu hệ thống theo mô hình Client – Server',
'2.5.6.':'2.5.6. Phân tích quá trình truyền thông theo mô hình 7 tầng OSI và chồng giao thức TCP/IP',
'3.1.':'3.1 Môi trường và công cụ',
'3.2.':'3.2 Cài đặt và chạy chương trình',
'3.3.':'3.3 Hướng dẫn sử dụng các chức năng',
'3.3.1.':'3.3.1 Khởi chạy server',
'3.3.2.':'3.3.2 Khởi chạy client',
'3.4.':'3.4 Kiểm thử và kết quả',
}
for p in paragraphs:
 if style(p).startswith('Heading'):
  for prefix,new in sorted(heading_map.items(),key=lambda x:-len(x[0])):
   if plain(p).startswith(prefix+' '):
    replace_text(p,new);break
# Formal headings use black as in the reference, preserving other typography.
for p in paragraphs:
 if style(p).startswith('Heading'):
  for rpr in p.xpath('./w:r/w:rPr',namespaces=NS):
   for item in rpr.findall(tag('w:color')):rpr.remove(item)
   rpr.append(el('w:color',{'w:val':'000000'}))

captions={
'2-01':'Kiến trúc phân tầng và quy ước giao tiếp của DiTuVippro',
'2-02':'Trao đổi yêu cầu, phản hồi và sự kiện',
'2-03':'Quy trình trao đổi dữ liệu qua kết nối TCP',
'2-04':'Minh họa giao tiếp bằng các gói dữ liệu UDP',
'2-05':'Ánh xạ chức năng của DiTuVippro theo bảy tầng OSI',
'2-06':'Kiến trúc tổng thể của hệ thống',
'2-07':'Mô hình triển khai hai máy trạm và một máy chủ',
'2-08':'Hai người dùng trao đổi tin nhắn qua máy chủ',
'2-09':'Ca sử dụng tổng quát của hệ thống',
'2-10':'Ca sử dụng kết nối và quản lý phiên',
'2-11':'Ca sử dụng hồ sơ, bạn bè và bài viết',
'2-12':'Ca sử dụng hội thoại, chia sẻ tệp và gọi thoại',
'2-13':'Các bước chuẩn bị và tiếp nhận kết nối ở máy chủ',
'2-14':'Các bước kết nối và sử dụng dịch vụ ở máy trạm',
'2-15':'Mô hình xử lý nhiều phiên đồng thời',
'2-16':'Hoạt động kết nối và xác thực tài khoản',
'2-17':'Hoạt động gửi và tiếp nhận tin nhắn',
'2-18':'Trình tự xác thực và thiết lập phiên trực tuyến',
'2-19':'Trình tự gửi tin nhắn và cập nhật trạng thái đã xem',
'2-20':'Trình tự chia sẻ và tải tệp đính kèm',
'2-21':'Các nhóm thành phần trong mã nguồn',
'2-22':'Các lớp phía máy chủ và trách nhiệm xử lý',
'2-23':'Các lớp phía máy trạm và quan hệ cộng tác',
'2-24':'Quan hệ dữ liệu tài khoản, bạn bè và nội dung',
'2-25':'Quan hệ dữ liệu hội thoại, tin nhắn và tệp',
'2-26':'Trao đổi tin nhắn qua các tầng truyền thông',
'2-27':'Đóng gói, vận chuyển và khôi phục bản tin',
'2-28':'Thiết lập và kết thúc một kết nối',
'2-29':'Chồng giao thức sử dụng trong DiTuVippro',
'3-06':'Trình tự thiết lập và trao đổi âm thanh cuộc gọi cá nhân',
'3-07':'Trình tự tham gia và trao đổi âm thanh cuộc gọi nhóm',
}
catalog=json.loads((work/'diagrams.json').read_text(encoding='utf-8'))
relation={r.get('Id'):r for r in rels}
chapter=0
numbers=defaultdict(int)
mapping=[]
for i,p in enumerate(paragraphs):
 tx=plain(p)
 if style(p)=='Heading1':
  if 'CƠ SỞ LÝ THUYẾT' in tx:chapter=1
  elif 'PHÂN TÍCH VÀ THIẾT KẾ' in tx:chapter=2
  elif tx.startswith('CHƯƠNG 3'):chapter=3
 images=p.xpath('.//w:drawing//a:blip/@r:embed',namespaces=NS)
 if chapter==0 or not images:continue
 assert len(images)==1
 numbers[chapter]+=1
 key=f'{chapter}-{numbers[chapter]:02}'
 if key not in catalog:continue
 rid=images[0]
 spec=catalog[key]
 with Image.open(work/'puml'/f'{key}.png') as im:width,height=im.size
 display_width=min(spec['width'],spec['height']*width/height)
 display_height=display_width*height/width
 cx,cy=round(display_width*360000),round(display_height*360000)
 for extent in p.xpath('.//wp:extent|.//a:xfrm/a:ext',namespaces=NS):
  extent.set('cx',str(cx));extent.set('cy',str(cy))
 # Let figure and caption stay together without pulling following discussion.
 ppr=p.find(tag('w:pPr'))
 if ppr is not None:
  if ppr.find(tag('w:keepNext')) is None:ppr.insert(0,el('w:keepNext'))
 for shape in p.xpath('.//wp:docPr',namespaces=NS):
  shape.set('descr',captions.get(key,'Sơ đồ mô hình truyền thông'))
 part=f'media/dituvippro-{key}.png'
 relation[rid].set('Target',part)
 files['word/'+part]=(work/'puml'/f'{key}.png').read_bytes()
 cap=paragraphs[i+1]
 assert style(cap)=='Caption',(i,key,style(cap))
 if key in captions:replace_caption(cap,captions[key])
 mapping.append((key,rid))
assert len(mapping)==36,len(mapping)
# Ensure PNG is declared even if the source package used only overrides.
types=E.fromstring(files['[Content_Types].xml'])
contentns='http://schemas.openxmlformats.org/package/2006/content-types'
if not any(e.get('Extension')=='png' for e in types):
 e=E.SubElement(types,'{'+contentns+'}Default');e.set('Extension','png');e.set('ContentType','image/png')
 files['[Content_Types].xml']=E.tostring(types,encoding='UTF-8',xml_declaration=True,standalone=True)

replacements={
'Khi người dùng gửi tin, ChatController':'Khi người dùng gửi tin, bộ điều khiển hội thoại thu nhận nội dung và người nhận. Bộ giao tiếp mạng chuyển dữ liệu thành một bản tin hoàn chỉnh rồi ghi vào kết nối TCP. Máy chủ đọc bản tin, xác định tài khoản của phiên và kiểm tra hội thoại trước khi lưu. Trong mã nguồn, các trách nhiệm này tương ứng với ChatController, NetworkClient, ClientHandler và ChatService.',
'Ở tầng Ứng dụng, SEND_MESSAGE':'Ở tầng Ứng dụng, yêu cầu gửi tin xác định nội dung người dùng muốn thực hiện. Góc nhìn Trình diễn thể hiện việc mã hóa JSON UTF-8 và chuyển dữ liệu nhị phân sang Base64. Góc nhìn Phiên thể hiện tài khoản đã đăng nhập cùng trạng thái kết nối. Trong chương trình Java, ba nhóm trách nhiệm này nằm trong các thành phần giao diện và xử lý bản tin.',
'Một lượt nhắn tin qua Server gồm hai lần truyền':'Một lượt nhắn tin qua máy chủ gồm yêu cầu từ người gửi và thông báo tin mới đến người nhận. Máy chủ kết thúc lần truyền thứ nhất để kiểm tra và lưu dữ liệu, sau đó tạo bản tin cho lần truyền tiếp theo. Người nhận mở hội thoại và trả xác nhận đã xem qua máy chủ. Trong mã nguồn, các gói tương ứng là SEND_MESSAGE, NEW_MESSAGE và MESSAGE_SEEN.',
'Packet có các trường type, requestId':'Ở phía gửi, ứng dụng chuyển dữ liệu thành JSON UTF-8 và đánh dấu điểm kết thúc bản tin. Ở phía nhận, TCP tái hợp luồng, sau đó ứng dụng đọc từng bản tin để kiểm tra và lưu nội dung. Bảng 2.2 mô tả ý nghĩa của sáu trường dữ liệu.',
'NetworkClient chuyển Packet thành JSON':'Bộ giao tiếp mạng chuyển yêu cầu thành JSON UTF-8, bổ sung dấu kết thúc dòng và gửi qua TCP. Bộ xử lý phiên ở máy chủ đọc trọn bản tin, kiểm tra điều kiện thực hiện và trả kết quả. Máy chủ cũng chủ động thông báo thay đổi tới các phiên khác, chẳng hạn khi có lời mời kết bạn hoặc tin nhắn mới.',
'NetworkClient dùng requestId':'Mỗi yêu cầu đang chờ được nhận diện bằng mã riêng. Khi phản hồi đến, bộ giao tiếp mạng tìm đúng thao tác để hoàn tất. Bản tin không ghép với thao tác đang chờ được chuyển tới bộ phân phối sự kiện. Vì vậy một kết nối có thể vừa trả kết quả cho người dùng vừa tiếp nhận thay đổi do máy chủ gửi.',
'Khi A gửi tin cho B, Server lưu tin':'Khi người gửi hoàn thành thao tác, máy chủ lưu tin trước rồi xác nhận kết quả. Nếu người nhận trực tuyến, máy chủ gửi thêm thông báo có tin mới. Nếu người nhận đã rời phiên, lịch sử vẫn nằm trong cơ sở dữ liệu và được tải bằng GET_MESSAGES khi họ đăng nhập lại. Trạng thái đã lưu và trạng thái đã xem được theo dõi ở các thời điểm riêng.',
'Các controller sử dụng NetworkClient':'Các lớp điều khiển giao diện tiếp nhận thao tác và gọi bộ giao tiếp mạng. Ở máy chủ, bộ xử lý phiên chuyển yêu cầu tới lớp nghiệp vụ. Lớp truy xuất dữ liệu thực hiện truy vấn MySQL. Package controller, client, server, service và database trong mã nguồn lần lượt hiện thực các nhóm trách nhiệm này.',
'ServerManager phụ trách vòng đời lắng nghe':'Bộ quản lý máy chủ điều phối việc tiếp nhận kết nối. Bộ xử lý phiên phụ trách một máy trạm, còn bộ quản lý trực tuyến tìm đường gửi sự kiện tới tài khoản đích. Lớp nghiệp vụ điều phối dữ liệu hội thoại, tệp và trạng thái gọi. Các lớp hiện thực lần lượt là ServerManager, ClientHandler, OnlineUserManager, ChatService, FileService và GroupCallRegistry.',
'NetworkClient giữ socket, luồng đọc':'Bộ giao tiếp mạng giữ kết nối và danh sách yêu cầu đang chờ. Bộ phân phối sự kiện chuyển thay đổi tới màn hình liên quan, còn thông tin phiên giữ tài khoản hiện tại. Đối tượng bản tin mô tả loại thao tác, mã yêu cầu, dữ liệu và kết quả. Các lớp hiện thực là NetworkClient, ClientEventDispatcher, ClientSession và Packet.',
'users là bảng định danh':'Dữ liệu tài khoản là gốc liên kết của các lời mời, quan hệ bạn bè và nội dung. Một bài viết có một tác giả, có thể nhận nhiều lượt thích và bình luận. Lời mời lưu người gửi, người nhận và trạng thái xử lý. Các quan hệ trên hình tương ứng với những bảng và ràng buộc được mô tả trong Bảng 2.3.',
'conversations biểu diễn hội thoại':'Mỗi hội thoại có loại trực tiếp hoặc nhóm và một tập thành viên. Tin nhắn xác định hội thoại, người gửi và tệp đính kèm nếu có. Mốc đọc thuộc về một người dùng trong một hội thoại, vì các thành viên có thể đọc đến những tin khác nhau. Bảng 2.4 liên hệ các tên nghiệp vụ trên hình với lược đồ hiện thực.',
'Kiểm thử tự động dùng JUnit 5':'Kiểm thử tự động sử dụng JUnit 5 và Maven Surefire. Lần chạy được ghi nhận ngày 17/11/2026 có 76 ca trong 31 lớp, với 0 ca thất bại, 0 lỗi và 0 ca bỏ qua. Các nhóm kiểm thử và kết quả được tổng hợp từ những tệp XML trong target/surefire-reports.',
'Nhật ký lưu trong target/server-startup-verification.out':'Nhật ký target/server-startup-verification.out ghi nhận một lần khởi tạo kết nối MySQL và lắng nghe TCP 5000 thành công. Ảnh giao diện minh họa các màn hình đã có trong dự án. Các ca LAN trong bảng là kịch bản nghiệm thu với kết quả mong đợi. Việc xác nhận độ trễ thoại, tải đồng thời và chất lượng âm thanh cần một đợt đo thực tế.',
}
changed=set()
for p in paragraphs:
 if style(p) in ('Caption',) or style(p).startswith(('TOC','TableofFigures')):continue
 tx=plain(p)
 for start,value in replacements.items():
  if tx.startswith(start):
   replace_text(p,value);changed.add(start);break
assert len(changed)==len(replacements),(set(replacements)-changed)
# Convert command-only lines to readable setup instructions.
for p in paragraphs:
 tx=plain(p).strip()
 if tx=='mysql -u root -p < src/main/resources/database/dituvippro.sql':
  replace_text(p,'Trong MySQL Workbench, mở tệp lược đồ của dự án và thực thi để tạo cơ sở dữ liệu cùng các bảng.')
 elif tx=='run-server.bat':
  replace_text(p,'Khởi động bằng tệp run-server.bat trong thư mục dự án.')
 # Preserve the directory and configuration names needed to operate the project.

# Helper for readable prose and Word tables using source typography.
basep=paragraphs[320]
def newpara(value,keep=False):
 p=el('w:p')
 if basep.find(tag('w:pPr')) is not None:
  pp=deepcopy(basep.find(tag('w:pPr')))
  for n in pp.findall(tag('w:pageBreakBefore'))+pp.findall(tag('w:sectPr')):pp.remove(n)
 else:pp=el('w:pPr')
 ind=pp.find(tag('w:ind'))
 if ind is None:ind=el('w:ind');pp.append(ind)
 ind.set(tag('w:firstLine'),'450')
 spacing=pp.find(tag('w:spacing'))
 if spacing is None:spacing=el('w:spacing');pp.append(spacing)
 spacing.set(tag('w:line'),'300');spacing.set(tag('w:lineRule'),'auto');spacing.set(tag('w:after'),'100')
 if keep:pp.insert(0,el('w:keepNext'))
 p.append(pp)
 r=el('w:r')
 r.append(el('w:t',text=value))
 p.append(r)
 return p
def after(anchor,nodes):
 index=body.index(anchor)+1
 for n in nodes:body.insert(index,n);index+=1

caption_template=deepcopy(paragraphs[291])
assert style(caption_template)=='Caption'
def tablecap(value):
 p=deepcopy(caption_template)
 for n in p.xpath('.//w:bookmarkStart|.//w:bookmarkEnd',namespaces=NS):n.getparent().remove(n)
 replace_caption(p,value)
 return p
def table(rows,widths):
 t=el('w:tbl')
 props=el('w:tblPr')
 props.append(el('w:tblW',{'w:w':sum(widths),'w:type':'dxa'}))
 borders=el('w:tblBorders')
 for side in ['top','left','bottom','right','insideH','insideV']:
  borders.append(el('w:'+side,{'w:val':'single','w:sz':5,'w:color':'B8B8B8'}))
 props.append(borders)
 margins=el('w:tblCellMar')
 for side,value in [('top',70),('bottom',70),('left',90),('right',90)]:
  margins.append(el('w:'+side,{'w:w':value,'w:type':'dxa'}))
 props.append(margins)
 t.append(props)
 grid=el('w:tblGrid')
 for width in widths:grid.append(el('w:gridCol',{'w:w':width}))
 t.append(grid)
 for i,values in enumerate(rows):
  rr=el('w:tr')
  trprops=el('w:trPr');trprops.append(el('w:cantSplit'))
  if i==0:trprops.append(el('w:tblHeader'))
  rr.append(trprops)
  for width,value in zip(widths,values):
   cell=el('w:tc')
   cp=el('w:tcPr');cp.append(el('w:tcW',{'w:w':width,'w:type':'dxa'}));cp.append(el('w:vAlign',{'w:val':'center'}))
   if i==0:cp.append(el('w:shd',{'w:fill':'EEEEEE'}))
   cell.append(cp)
   p=el('w:p')
   pp=el('w:pPr');pp.append(el('w:spacing',{'w:before':0,'w:after':0,'w:line':250,'w:lineRule':'auto'}))
   pp.append(el('w:ind',{'w:left':0,'w:right':0,'w:firstLine':0}))
   pp.append(el('w:jc',{'w:val':'center' if i==0 or str(value).isdigit() else 'left'}))
   if i==0:pp.append(el('w:keepNext'))
   p.append(pp)
   rrn=el('w:r');rpr=el('w:rPr');rpr.append(el('w:rFonts',{'w:ascii':'Times New Roman','w:hAnsi':'Times New Roman'}))
   rpr.append(el('w:sz',{'w:val':23}))
   if i==0:rpr.append(el('w:b'))
   rrn.append(rpr);rrn.append(el('w:t',text=str(value)));p.append(rrn);cell.append(p);rr.append(cell)
  t.append(rr)
 return t
# Three additional tables clarify how text labels map to implementation.
protocol=[
 ['Thông tin','Trường hiện thực','Ý nghĩa sử dụng'],
 ['Loại thao tác','type','Chọn nghiệp vụ hoặc loại sự kiện mà hai đầu trao đổi.'],
 ['Mã yêu cầu','requestId','Ghép phản hồi với yêu cầu đang chờ ở máy trạm.'],
 ['Kết quả','success','Cho biết yêu cầu xử lý thành công hay thất bại.'],
 ['Thông báo','message','Chứa lời giải thích hoặc tham số ngắn theo loại bản tin.'],
 ['Nội dung','data','Chứa dữ liệu nghiệp vụ của yêu cầu, phản hồi hoặc sự kiện.'],
 ['Thời điểm','timestamp','Ghi thời điểm tạo bản tin theo mili giây.'],
]
social=[
 ['Tên trên sơ đồ','Bảng hiện thực','Dữ liệu và ràng buộc chính'],
 ['Người dùng','users','Tên đăng nhập duy nhất, mật khẩu băm, họ tên và ảnh đại diện.'],
 ['Lời mời kết bạn','friend_requests','Người gửi, người nhận và trạng thái. Mỗi cặp gửi–nhận có ràng buộc duy nhất.'],
 ['Quan hệ bạn bè','friendships','Liên kết hai tài khoản và lưu trạng thái quan hệ.'],
 ['Bài viết','posts','Liên kết tác giả với nội dung và đường dẫn ảnh.'],
 ['Lượt thích','post_likes','Mỗi cặp người dùng–bài viết được lưu duy nhất.'],
 ['Bình luận','comments','Tham chiếu tác giả và bài viết, lưu nội dung bình luận.'],
]
chat=[
 ['Tên nghiệp vụ','Bảng hiện thực','Dữ liệu và ràng buộc chính'],
 ['Hội thoại','conversations','Loại trực tiếp hoặc nhóm, tên và thời điểm cập nhật.'],
 ['Thành viên','conversation_members','Liên kết người dùng–hội thoại duy nhất, kèm vai trò trong nhóm.'],
 ['Tin nhắn','messages','Hội thoại, người gửi, nội dung, trạng thái và mã tệp tùy chọn.'],
 ['Mốc đọc','conversation_reads','Khóa ghép người dùng–hội thoại và tin cuối đã đọc.'],
 ['Tệp đính kèm','files','Tên gốc, vị trí lưu, kích cỡ, loại dữ liệu và người tải lên.'],
 ['Thông báo','notifications','Người nhận, người tạo sự kiện và cờ đã đọc.'],
 ['Lịch sử cuộc gọi','calls','Hai đầu tham gia, trạng thái, thời lượng và thời điểm.'],
 ['Nhật ký hệ thống','system_logs','Cấu trúc lưu loại sự kiện và mô tả trong lược đồ.'],
]
after(paragraphs[299],[
 tablecap('Cấu trúc thông tin của bản tin trao đổi'),
 table(protocol,[1950,1800,5320]),
 newpara('Trong hiện thực, mã bản tin được sinh khi tạo đối tượng Packet. Phản hồi dùng lại mã yêu cầu gốc. Sự kiện có mã riêng và được nhận diện khi không thuộc danh sách đang chờ. JSON biểu diễn ký tự xuống dòng bên trong chuỗi theo quy tắc escape, nên phần dữ liệu vẫn đi trong một dòng bản tin [4].'),
])
after(paragraphs[386],[
 tablecap('Dữ liệu tài khoản, quan hệ và nội dung'),
 table(social,[2100,2400,4570]),
])
after(paragraphs[390],[
 tablecap('Dữ liệu hội thoại và các bảng hỗ trợ'),
 table(chat,[2100,2400,4570]),
 newpara('Khi tạo hội thoại nhóm, lớp truy xuất dữ liệu ghi hội thoại và các thành viên trong một giao dịch. Nếu một bước ghi lỗi, giao dịch được hoàn tác. Việc xóa thành viên cũng có giao dịch để thay đổi danh sách thành viên và dữ liệu liên quan cùng nhau. Các ràng buộc duy nhất trong lược đồ hỗ trợ tránh lưu lặp thành viên hoặc lượt thích.'),
])
after(paragraphs[326],[newpara('Máy chủ lấy người thực hiện từ phiên đã xác thực. Khi truy xuất lịch sử hoặc gửi tin, nghiệp vụ còn kiểm tra tư cách thành viên của hội thoại. Đối với thao tác xóa thành viên, máy chủ đối chiếu vai trò chủ nhóm. Như vậy tài khoản đăng nhập và quyền đối với dữ liệu là hai điều kiện được kiểm tra ở các bước khác nhau.')])
after(paragraphs[366],[newpara('Trong hình, “Xác nhận đăng nhập thành công” tương ứng với phản hồi LOGIN_SUCCESS. “Trả lý do thất bại” tương ứng với LOGIN_FAILED. Khi thất bại, người dùng được sửa thông tin trên màn hình đăng nhập. Việc mở được kết nối TCP mới chỉ đáp ứng điều kiện đường truyền [5], còn tài khoản phải vượt qua bước xác thực của ứng dụng.')])
after(paragraphs[369],[newpara('Xác nhận đã lưu cho biết máy chủ đã tiếp nhận tin vào lịch sử. Thông báo tin mới phụ thuộc việc người nhận đang trực tuyến. Trạng thái đã xem chỉ xuất hiện sau khi máy nhận mở hội thoại và gửi xác nhận đọc. Ba mốc này giúp giải thích trường hợp người gửi thấy tin đã gửi nhưng người nhận vẫn chưa đọc.')])
after(paragraphs[373],[newpara('Phần dữ liệu nhị phân và bản ghi metadata được ghi ở những thao tác riêng. Nếu lưu tệp thành công nhưng ghi dữ liệu hoặc tạo tin nhắn thất bại, hiện thực cần bổ sung cơ chế dọn tệp còn lại. Ngoài ra, phân quyền tải tệp cần được kiểm tra theo hội thoại và chủ sở hữu khi hoàn thiện cơ chế truy cập. Đây là các điểm cần tiếp tục xử lý để kho tệp và dữ liệu quan hệ nhất quán hơn.')])
after(paragraphs[447],[newpara('Mỗi người gửi có hàng đợi âm thanh riêng tại máy nhận. Khi hàng đợi đầy, bộ trộn loại khung cũ để nhận khung mới. Nếu nguồn âm thanh chưa có dữ liệu, nó chưa đóng góp mẫu ở lượt trộn đó. Chặn tổng mẫu trong miền 16 bit tránh tràn số khi nhiều người cùng nói. Chất lượng nghe còn phụ thuộc nhịp thu phát và độ trễ của từng đường truyền.')])
# Replace aggregate test row with meaningful existing evidence, without rerunning code.
counts=Counter()
errors=Counter()
for path in Path('target/surefire-reports').glob('TEST-*.xml'):
 rr=ET.parse(path).getroot()
 pkg=rr.get('name','').split('.')[2]
 counts[pkg]+=int(rr.get('tests','0'))
 errors[pkg]+=int(rr.get('failures','0'))+int(rr.get('errors','0'))
groups=[
 ('Giao thức',('protocol',),'Dữ liệu bản tin, sự kiện, thoại và số chưa đọc.'),
 ('Máy chủ và gọi nhóm',('server',),'Điểm khởi động và cách chọn người nhận.'),
 ('Nghiệp vụ',('service',),'Ảnh đại diện, hội thoại và quyền quản lý thành viên.'),
 ('Âm thanh',('audio',),'Định dạng PCM và trộn khung nhiều nguồn.'),
 ('Dữ liệu',('database',),'Khởi tạo lược đồ và cấu hình kết nối.'),
 ('Máy trạm và giao diện',('client','controller','model'),'Đích hội thoại, thành viên nhóm, hiển thị và tài nguyên.'),
 ('Tiện ích',('util',),'Thông báo, tệp đính kèm và xử lý lỗi bất đồng bộ.'),
]
test_rows=[['Nhóm kiểm thử','Số ca','Lỗi','Nội dung chính']]
for label,pkgs,descr in groups:
 test_rows.append([label,str(sum(counts[k] for k in pkgs)),str(sum(errors[k] for k in pkgs)),descr])
assert sum(int(x[1]) for x in test_rows[1:])==76,(counts,test_rows)
test_rows.append(['Tổng cộng','76','0','Kết quả lưu trong bộ báo cáo kiểm thử.'])
testcap=paragraphs[454]
old=testcap.getnext()
assert old.tag==tag('w:tbl')
body.replace(old,table(test_rows,[2350,700,700,5320]))
after(paragraphs[455],[newpara('Các kiểm thử lớp cho biết hành vi của những trường hợp đã mã hóa trong bộ test. Kịch bản tích hợp còn phải xác nhận thao tác đi qua giao diện, kết nối, máy chủ và dữ liệu thật. Vì thế kết quả tự động được đọc cùng bảng nghiệm thu LAN, thay vì dùng số ca đạt để suy ra độ trễ hoặc số người dùng hệ thống có thể phục vụ.')])
after(paragraphs[457],[
 newpara('Với ca LAN-03, ngoài việc tải được tệp, cần so sánh kích cỡ và nội dung sau tải. Với ca LAN-04, ghi nhận lịch sử cùng số chưa đọc trước và sau đăng nhập lại. Với các ca thoại, kiểm tra cả hai chiều nói và nghe, quyền tham gia, thao tác rời cuộc gọi và tình trạng thiết bị sau khi kết thúc.'),
])
# Pair each continued explanation with its preceding figure.
# A following diagram may share the page with the preceding data dictionary.
for index in [387]:
    props=paragraphs[index].find(tag('w:pPr'))
    for br in props.findall(tag('w:pageBreakBefore')):
        props.remove(br)
pp=paragraphs[456].find(tag('w:pPr'))
br=pp.find(tag('w:pageBreakBefore'))
if br is None:
    br=el('w:pageBreakBefore')
    pp.insert(0,br)
br.set(tag('w:val'),'1')
for index in (410,415):
    for r in paragraphs[index].findall(tag('w:r')):
        old=r.find(tag('w:rPr'))
        if old is not None:r.remove(old)
        rpr=el('w:rPr')
        rpr.append(el('w:rFonts',{'w:ascii':'Times New Roman','w:hAnsi':'Times New Roman'}))
        rpr.append(el('w:sz',{'w:val':26}))
        r.insert(0,rpr)

# Keep commands as body text rather than figure labels. Record the native state.
files['word/document.xml']=E.tostring(document,encoding='UTF-8',xml_declaration=True,standalone=True)
files['word/_rels/document.xml.rels']=E.tostring(rels,encoding='UTF-8',xml_declaration=True,standalone=True)
# Remove orphan diagram media and their override types from the deliverable.
live_targets={'word/'+r.get('Target') for r in rels if '/image' in r.get('Type','') and not r.get('TargetMode')}
for part in list(files):
 if part.startswith('word/media/') and part not in live_targets:
  del files[part]
types=E.fromstring(files['[Content_Types].xml'])
for child in list(types):
 part=child.get('PartName','').lstrip('/')
 if part.startswith('word/media/') and part not in files:types.remove(child)
files['[Content_Types].xml']=E.tostring(types,encoding='UTF-8',xml_declaration=True,standalone=True)
with ZipFile(target,'w',ZIP_DEFLATED) as z:
 for name,data in files.items():z.writestr(name,data)
with ZipFile(root/'DiTuVippro_SoDo_PlantUML_ThuyetMinh.zip','w',ZIP_DEFLATED) as z:
 for path in sorted((work/'puml').glob('*.puml')):z.write(path,path.name)
# Preserve fixed page and style definitions. Only document and picture references changed.
with ZipFile(source) as a,ZipFile(target) as z:
 for part in a.namelist():
  if part in ('word/styles.xml','word/numbering.xml','word/settings.xml') or part.startswith(('word/header','word/footer')):
   assert a.read(part)==z.read(part),part
 assert a.read('word/document.xml')!=z.read('word/document.xml')
(work/'mapping.json').write_text(json.dumps(mapping,indent=2),encoding='utf-8')
print(target.resolve())
print('Updated diagrams',len(mapping),'Test groups',counts)


