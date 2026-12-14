from pathlib import Path
from textwrap import dedent
import json,re

root=Path('bao-cao/qa/report-vietnamese-diagrams')
out=root/'puml'
out.mkdir(exist_ok=True)
style='''skinparam dpi 210
skinparam defaultFontName "Times New Roman"
skinparam defaultFontSize 20
skinparam shadowing false
skinparam roundcorner 4
skinparam backgroundColor white
skinparam ArrowColor #333333
skinparam defaultTextAlignment center
skinparam ParticipantBackgroundColor #F3F6FA
skinparam ParticipantBorderColor #444444
skinparam RectangleBackgroundColor #F3F6FA
skinparam RectangleBorderColor #444444
skinparam PackageBackgroundColor white
skinparam PackageBorderColor #444444
skinparam ActivityBackgroundColor #F3F6FA
skinparam ActivityBorderColor #444444
skinparam UsecaseBackgroundColor white
skinparam UsecaseBorderColor #444444
skinparam ClassBackgroundColor #F3F6FA
skinparam ClassBorderColor #444444
skinparam NoteBackgroundColor white
skinparam NoteBorderColor #888888
skinparam DatabaseBackgroundColor #F5F5F5
skinparam DatabaseBorderColor #444444
skinparam sequenceMessageAlign center
skinparam sequenceParticipantPadding 18
skinparam classAttributeIconSize 0
hide footbox
'''
catalog={}
def diagram(key,body,height=8.0,width=15.6):
    txt='@startuml\n'+style+dedent(body).strip()+'\n@enduml\n'
    (out/f'{key}.puml').write_text(txt,encoding='utf-8')
    catalog[key]={'height':height,'width':width}
diagram('1-01',r'''
rectangle "Tầng 7\nỨng dụng" as A
rectangle "Tầng 6\nTrình diễn" as B
rectangle "Tầng 5\nPhiên" as C
rectangle "Tầng 4\nGiao vận" as D
rectangle "Tầng 3\nMạng" as E
rectangle "Tầng 2\nLiên kết dữ liệu" as F
rectangle "Tầng 1\nVật lý" as G
A -down- B
B -down- C
C -down- D
D -down- E
E -down- F
F -down- G
''',7.1,6.0)
diagram('1-02',r'''
rectangle "Ứng dụng\nDịch vụ và dữ liệu người dùng" as A
rectangle "Giao vận\nTruyền dữ liệu giữa các tiến trình" as B
rectangle "Internet\nĐịnh địa chỉ và chuyển gói" as C
rectangle "Truy cập mạng\nTruyền dữ liệu qua liên kết" as D
A -down- B
B -down- C
C -down- D
''',5.2,10.4)
diagram('1-03',r'''
left to right direction
rectangle "Mô hình OSI" {
 rectangle "Ứng dụng\nTrình diễn\nPhiên" as A
 rectangle "Giao vận" as B
 rectangle "Mạng" as C
 rectangle "Liên kết dữ liệu\nVật lý" as D
 A -[hidden]down- B
 B -[hidden]down- C
 C -[hidden]down- D
}
rectangle "Mô hình TCP/IP" {
 rectangle "Ứng dụng" as E
 rectangle "Giao vận" as F
 rectangle "Internet" as G
 rectangle "Truy cập mạng" as H
 E -[hidden]down- F
 F -[hidden]down- G
 G -[hidden]down- H
}
A -- E
B -- F
C -- G
D -- H
''',5.8,14.4)
diagram('1-04',r'''
left to right direction
rectangle "Máy trạm\nTương tác với người dùng" as C
rectangle "Máy chủ\nCung cấp dịch vụ" as S
database "Dữ liệu dùng chung" as D
C --> S : Gửi yêu cầu
S --> C : Trả kết quả
S --> D : Đọc và ghi
''',4.0)
diagram('1-05',r'''
participant "Máy trạm" as C
participant "Máy chủ" as S
C -> S : Đề nghị thiết lập kết nối
S --> C : Chấp nhận và xác nhận
C -> S : Xác nhận đã sẵn sàng
note over C,S : Hai đầu bắt đầu trao đổi dữ liệu
''',4.4,13.5)

diagram('2-01',r'''
top to bottom direction
package "Máy trạm" {
 rectangle "Giao diện người dùng" as A
 rectangle "Bộ phận giao tiếp mạng" as B
 A -right-> B : Gửi thao tác
}
package "Máy chủ" {
 rectangle "Bộ phận xử lý phiên" as C
 rectangle "Nghiệp vụ và lưu trữ" as D
 C -right-> D : Xử lý yêu cầu
}
rectangle "Quy ước bản tin chung\nÝ nghĩa dữ liệu và cách phản hồi" as P
B <--> C : Trao đổi qua mạng
B ..> P : Sử dụng
C ..> P : Sử dụng
''',6.3)
diagram('2-02',r'''
participant "Máy trạm" as C
participant "Máy chủ" as S
participant "Giao diện" as U
C -> S : Yêu cầu xem bảng tin
C -> S : Yêu cầu lấy số chưa đọc
S --> C : Kết quả xem bảng tin
C -> U : Hiển thị bài viết
S -> C : Thông báo có hoạt động mới
C -> U : Cập nhật thông báo
S --> C : Kết quả lấy số chưa đọc
C -> U : Cập nhật số lượng
''',7.4)
diagram('2-03',r'''
participant "Máy trạm" as C
participant "Máy chủ" as S
C -> S : Đề nghị kết nối
S --> C : Chấp nhận kết nối
C -> S : Gửi một bản tin đầy đủ
S -> S : Đọc và kiểm tra nội dung
S --> C : Trả kết quả xử lý
C -> C : Cập nhật thao tác đang chờ
''',6.1,14.0)
diagram('2-04',r'''
participant "Bên gửi" as A
participant "Bên nhận" as B
A -> B : Gửi gói dữ liệu thứ nhất
A ->x B : Gói dữ liệu có thể bị mất
A -> B : Gửi gói dữ liệu tiếp theo
B -> B : Đọc từng gói nhận được
note over A,B : Ứng dụng tự xử lý yêu cầu về độ tin cậy
''',5.7)
diagram('2-05',r'''
rectangle "Ứng dụng\nGửi tin nhắn trong hội thoại" as A
rectangle "Trình diễn\nBiểu diễn và mã hóa dữ liệu" as B
rectangle "Phiên\nDuy trì người dùng đã đăng nhập" as C
rectangle "Giao vận\nTruyền luồng dữ liệu có thứ tự" as D
rectangle "Mạng\nChuyển gói tới địa chỉ máy chủ" as E
rectangle "Liên kết và vật lý\nTruyền khung và tín hiệu trong LAN" as F
A -down-> B
B -down-> C
C -down-> D
D -down-> E
E -down-> F
''',8.6,10.8)
diagram('2-06',r'''
top to bottom direction
rectangle "Máy trạm A" as A
rectangle "Máy trạm B" as B
package "Máy chủ" {
 rectangle "Tiếp nhận và quản lý kết nối" as S
 rectangle "Xác thực và xử lý nghiệp vụ" as N
 S -down-> N
}
database "Cơ sở dữ liệu" as D
folder "Kho ảnh và tệp" as F
A <--> S : Gửi và nhận dữ liệu
B <--> S : Gửi và nhận dữ liệu
N --> D : Đọc và ghi
N --> F : Lưu và tải
''',10.3)
diagram('2-07',r'''
left to right direction
node "Máy B\nỨng dụng người dùng" as B
node "Máy C\nỨng dụng người dùng" as C
node "Máy A\nChương trình máy chủ" as A
database "Cơ sở dữ liệu" as D
folder "Kho tệp" as F
B <--> A : Kết nối trong LAN
C <--> A : Kết nối trong LAN
A --> D
A --> F
''',4.9)
diagram('2-08',r'''
participant "Người gửi" as A
participant "Máy chủ" as S
participant "Người nhận" as B
A -> S : Gửi tin nhắn
S -> S : Lưu vào lịch sử
S --> A : Xác nhận đã lưu
S -> B : Báo có tin mới khi trực tuyến
B -> S : Yêu cầu xem hội thoại
S --> B : Trả lịch sử tin nhắn
''',6.4)
diagram('2-09',r'''
left to right direction
actor "Khách" as K
actor "Thành viên" as U
actor "Chủ nhóm" as O
rectangle "Hệ thống DiTuVippro" {
 usecase "Đăng ký và đăng nhập" as L
 usecase "Hồ sơ và bạn bè" as F
 usecase "Bài viết và tương tác" as P
 usecase "Nhắn tin và gửi tệp" as M
 usecase "Gọi thoại" as C
 usecase "Xem thông báo" as N
 usecase "Xóa thành viên nhóm" as G
}
K --> L
U --> F
U --> P
U --> M
U --> C
U --> N
O --|> U
O --> G
''',8.8)
diagram('2-10',r'''
left to right direction
actor "Khách" as K
actor "Thành viên" as U
rectangle "Kết nối và phiên" {
 usecase "Kiểm tra máy chủ" as P
 usecase "Tạo tài khoản" as R
 usecase "Đăng nhập" as L
 usecase "Đồng bộ dữ liệu cá nhân" as D
 usecase "Đăng xuất" as O
}
K --> P
K --> R
K --> L
U --> D
U --> O
''',6.3)
diagram('2-11',r'''
left to right direction
actor "Thành viên" as U
rectangle "Hồ sơ, bạn bè và bài viết" {
 usecase "Cập nhật hồ sơ" as H
 usecase "Tìm bạn và gửi lời mời" as F
 usecase "Xử lý lời mời kết bạn" as A
 usecase "Đăng bài kèm ảnh" as P
 usecase "Thích và bình luận" as C
}
U --> H
U --> F
U --> A
U --> P
U --> C
''',6.7)
diagram('2-12',r'''
left to right direction
actor "Thành viên" as U
actor "Chủ nhóm" as O
rectangle "Hội thoại và liên lạc" {
 usecase "Nhắn tin và đọc lịch sử" as M
 usecase "Chia sẻ tệp và tin thoại" as F
 usecase "Tạo hội thoại nhóm" as G
 usecase "Gọi thoại cá nhân hoặc nhóm" as C
 usecase "Xóa thành viên" as X
}
U --> M
U --> F
U --> G
U --> C
O --|> U
O --> X
''',6.8)
diagram('2-13',r'''
start
:Đọc thông tin cấu hình;
:Chuẩn bị cơ sở dữ liệu;
:Mở cổng tiếp nhận;
:Chuẩn bị nhóm xử lý kết nối;
:Chờ và tiếp nhận máy trạm;
:Giao phiên cho bộ phận xử lý;
note right
 Tiếp tục tiếp nhận máy khác
 trong khi các phiên đang làm việc
end note
stop
''',7.0,11.7)
diagram('2-14',r'''
start
:Nhập địa chỉ máy chủ;
:Đề nghị thiết lập kết nối;
if (Kết nối thành công?) then (Có)
 :Chuẩn bị gửi và nhận bản tin;
 :Mở màn hình đăng nhập;
 :Trao đổi dữ liệu theo thao tác;
 :Giải phóng kết nối khi kết thúc;
else (Không)
 :Hiển thị lỗi kết nối;
endif
stop
''',6.8)
diagram('2-15',r'''
top to bottom direction
rectangle "Máy trạm A" as A
rectangle "Máy trạm B" as B
rectangle "Máy trạm C" as C
rectangle "Bộ phận tiếp nhận kết nối" as L
package "Nhóm xử lý đồng thời" {
 rectangle "Xử lý phiên A" as HA
 rectangle "Xử lý phiên B" as HB
 rectangle "Xử lý phiên C" as HC
}
rectangle "Danh sách người dùng trực tuyến" as O
A --> L
B --> L
C --> L
L --> HA
L --> HB
L --> HC
HA ..> O : Đăng ký phiên
HB ..> O
HC ..> O
''',8.7)
diagram('2-16',r'''
start
:Nhập địa chỉ và tài khoản;
:Kết nối tới máy chủ;
if (Kết nối được?) then (Có)
 :Gửi thông tin đăng nhập;
 if (Tài khoản hợp lệ?) then (Có)
  :Ghi nhận phiên trực tuyến;
  :Mở màn hình chính;
 else (Không)
  :Báo thông tin đăng nhập sai;
 endif
else (Không)
 :Báo không kết nối được;
endif
stop
''',7.6)
diagram('2-17',r'''
start
:Chọn hội thoại và soạn tin;
:Gửi yêu cầu tới máy chủ;
if (Được phép gửi?) then (Có)
 :Lưu vào lịch sử hội thoại;
 :Trả kết quả cho người gửi;
 if (Người nhận trực tuyến?) then (Có)
  :Gửi thông báo tin mới;
 else (Không)
  :Cho phép đọc lại khi đăng nhập;
 endif
else (Không)
 :Trả lý do từ chối;
endif
stop
''',7.7)
diagram('2-18',r'''
participant "Máy trạm" as C
participant "Xác thực\ntrên máy chủ" as S
database "Tài khoản" as D
C -> S : Gửi thông tin đăng nhập
S -> D : Tra cứu tài khoản
D --> S : Trả dữ liệu đối chiếu
S -> S : Kiểm tra mật khẩu
S -> S : Ghi nhận phiên hợp lệ
S --> C : Xác nhận đăng nhập thành công
note over C,S : Nếu xác thực sai, trả lý do thất bại
''',7.2)
diagram('2-19',r'''
participant "Người gửi" as A
participant "Máy chủ" as S
participant "Người nhận" as B
A -> S : Gửi nội dung tin nhắn
S -> S : Kiểm tra và lưu lịch sử
S --> A : Xác nhận đã lưu
S -> B : Báo có tin mới khi trực tuyến
B -> S : Xác nhận đã mở hội thoại
S -> S : Cập nhật mốc đọc
S -> A : Thông báo người nhận đã xem
''',7.5)
diagram('2-20',r'''
participant "Người gửi" as A
participant "Máy chủ" as S
database "Kho dữ liệu" as D
participant "Người nhận" as B
A -> S : Gửi tin kèm dữ liệu tệp
S -> D : Lưu tệp và tin nhắn
D --> S : Mã tệp đã lưu
S --> A : Xác nhận gửi thành công
S -> B : Báo có tin và tệp đính kèm
B -> S : Yêu cầu tải tệp
S -> D : Đọc tệp tương ứng
S --> B : Trả nội dung tệp
''',8.2)
diagram('2-21',r'''
top to bottom direction
package "Phía máy trạm" {
 rectangle "Giao diện và điều khiển" as A
 rectangle "Giao tiếp mạng" as B
 A --> B
}
rectangle "Giao thức dùng chung\nQuy ước bản tin và kiểu dữ liệu" as C
package "Phía máy chủ" {
 rectangle "Xử lý kết nối và phiên" as D
 rectangle "Nghiệp vụ ứng dụng" as E
 rectangle "Truy xuất dữ liệu" as F
 D --> E
 E --> F
}
B ..> C
D ..> C
B <--> D : Trao đổi bản tin
''',7.3)
diagram('2-22',r'''
top to bottom direction
class "Quản lý máy chủ" as M {
 Khởi động dịch vụ
 Tiếp nhận kết nối
}
class "Xử lý phiên" as H {
 Nhận bản tin
 Kiểm tra người dùng
 Trả kết quả
}
class "Quản lý trực tuyến" as O {
 Tìm phiên người nhận
 Gửi sự kiện
}
class "Nghiệp vụ" as N {
 Xác thực và hội thoại
 Bài viết và tệp
}
class "Truy xuất dữ liệu" as D {
 Đọc và ghi dữ liệu
}
M --> H : Tạo phiên
H --> O : Gửi sự kiện
H --> N : Chuyển yêu cầu
N --> D : Lưu và truy vấn
''',8.0)
diagram('2-23',r'''
top to bottom direction
class "Điều khiển giao diện" as U {
 Nhận thao tác người dùng
 Cập nhật màn hình
}
class "Giao tiếp mạng" as N {
 Gửi yêu cầu
 Ghép phản hồi
}
class "Phân phối sự kiện" as E {
 Chuyển thay đổi tới màn hình
}
class "Thông tin phiên" as S {
 Tài khoản đang đăng nhập
 Trạng thái kết nối
}
class "Bản tin" as P {
 Loại và mã yêu cầu
 Nội dung và kết quả
}
U --> N : Gửi thao tác
N --> E : Nhận thay đổi
E --> U : Cập nhật
N --> S : Duy trì phiên
N --> P : Đọc và tạo
''',8.0)
diagram('2-24',r'''
top to bottom direction
hide circle
entity "Người dùng" as U {
 Mã người dùng
 Tên đăng nhập
 Họ tên
}
entity "Lời mời kết bạn" as R {
 Người gửi
 Người nhận
 Trạng thái
}
entity "Quan hệ bạn bè" as F {
 Hai người dùng
 Thời điểm kết bạn
}
entity "Bài viết" as P {
 Tác giả
 Nội dung
 Ảnh đính kèm
}
entity "Lượt thích" as L {
 Bài được thích
 Người thực hiện
}
entity "Bình luận" as C {
 Bài được bình luận
 Người viết và nội dung
}
U ||--o{ R : Gửi hoặc nhận
U ||--o{ F : Thiết lập
U ||--o{ P : Đăng
P ||--o{ L : Nhận
P ||--o{ C : Có
U ||--o{ L : Thực hiện
U ||--o{ C : Viết
''',8.6)
diagram('2-25',r'''
top to bottom direction
hide circle
entity "Người dùng" as U {
 Mã người dùng
}
entity "Hội thoại" as C {
 Mã hội thoại
 Loại và tên
}
entity "Thành viên" as M {
 Hội thoại tham gia
 Người dùng và vai trò
}
entity "Tin nhắn" as N {
 Hội thoại và người gửi
 Nội dung và tệp
}
entity "Tệp đính kèm" as F {
 Mã tệp
 Vị trí và kích cỡ
}
entity "Mốc đọc" as R {
 Người dùng và hội thoại
 Tin cuối đã đọc
}
U ||--o{ M : Tham gia
C ||--o{ M : Gồm
C ||--o{ N : Lưu
U ||--o{ N : Gửi
F |o--o{ N : Đính kèm
U ||--o{ F : Tải lên
C ||--o{ R : Theo dõi
U ||--o{ R : Đánh dấu
''',9.0)
diagram('2-26',r'''
participant "Máy trạm gửi" as A
participant "Máy chủ" as S
participant "Máy trạm nhận" as B
note over A
 Tầng ứng dụng tạo yêu cầu
 Các tầng dưới truyền dữ liệu
end note
A -> S : Chuyển yêu cầu gửi tin
S -> S : Đọc, kiểm tra và lưu
S -> B : Chuyển sự kiện tin mới
note over B
 Các tầng dưới nhận dữ liệu
 Tầng ứng dụng hiển thị tin
end note
''',7.0)
diagram('2-27',r'''
rectangle "Nội dung ứng dụng\nTin nhắn và người nhận" as A
rectangle "Biểu diễn bản tin\nMã hóa và đặt dấu kết thúc" as B
rectangle "Truyền qua mạng\nChia đoạn, đóng gói và chuyển đi" as C
rectangle "Khôi phục tại máy chủ\nTái hợp luồng và đọc bản tin" as D
rectangle "Xử lý nghiệp vụ\nKiểm tra quyền và lưu nội dung" as E
A -down-> B
B -down-> C
C -down-> D
D -down-> E
''',7.4,12.0)
diagram('2-28',r'''
participant "Máy trạm" as C
participant "Máy chủ" as S
group Thiết lập
 C -> S : Đề nghị mở kết nối
 S --> C : Đồng ý và xác nhận
 C -> S : Xác nhận sẵn sàng
end
C -> S : Đăng nhập và sử dụng dịch vụ
S --> C : Trả kết quả và sự kiện
group Kết thúc bình thường
 C -> S : Đăng xuất và đóng chiều gửi
 S --> C : Xác nhận kết thúc
 S -> C : Đóng chiều gửi còn lại
 C --> S : Xác nhận đã hoàn tất
end
''',8.6,14.0)
diagram('2-29',r'''
rectangle "Ứng dụng\nNghiệp vụ và quy ước bản tin" as A
rectangle "Giao vận\nKết nối TCP giữa hai tiến trình" as B
rectangle "Internet\nĐịa chỉ và đường đi của gói" as C
rectangle "Truy cập mạng\nTruyền dữ liệu qua LAN" as D
A -down- B
B -down- C
C -down- D
''',6.8,12.0)
diagram('3-06',r'''
participant "Người gọi" as A
participant "Máy chủ" as S
participant "Người nhận" as B
A -> S : Đề nghị gọi thoại
S -> B : Báo có cuộc gọi đến
B -> S : Chấp nhận cuộc gọi
S -> A : Xác nhận đã kết nối
group Trong thời gian gọi
 A -> S : Gửi khung âm thanh
 S -> B : Chuyển âm thanh tới người nghe
 B -> S : Gửi âm thanh chiều ngược lại
 S -> A : Chuyển âm thanh tới người gọi
end
A -> S : Kết thúc cuộc gọi
S -> B : Thông báo kết thúc
''',11.4)
diagram('3-07',r'''
participant "Người tạo" as A
participant "Máy chủ" as S
participant "Thành viên" as B
A -> S : Bắt đầu cuộc gọi nhóm
S -> B : Mời tham gia
B -> S : Chấp nhận tham gia
S -> A : Cập nhật người trong cuộc gọi
group Trao đổi âm thanh
 A -> S : Gửi âm thanh
 S -> B : Chuyển khung của người nói
 B -> B : Trộn âm từ các thành viên
 B -> S : Gửi âm thanh chiều ngược lại
 S -> A : Chuyển khung tới người nghe
end
B -> S : Rời cuộc gọi
S -> A : Cập nhật trạng thái mới
''',9.8)
(root/'diagrams.json').write_text(json.dumps(catalog,ensure_ascii=False,indent=2),encoding='utf-8')
assert len(catalog)==36
print('Created',len(catalog),'diagram sources')

