from __future__ import annotations

import shutil
import subprocess
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from docx.text.paragraph import Paragraph


ROOT = Path(r"E:\LTMDITU\bao-cao")
SRC = ROOT / "DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx"
OUT = ROOT / "DiTuVippro_BaoCao_LapTrinhMang_HoanThienSoDo.docx"
BACKUP = ROOT / "qa" / "DiTuVippro_BaoCao_LapTrinhMang_TruocSuaSoDo.docx"
GEN = ROOT / "diagrams-revised"
JAR = Path(r"C:\Users\ADMIN\Downloads\plantuml.jar")


COMMON = r"""
skinparam backgroundColor white
skinparam defaultFontName "Times New Roman"
skinparam defaultFontSize 18
skinparam dpi 160
skinparam shadowing false
skinparam monochrome true
skinparam ArrowColor black
skinparam NoteBackgroundColor white
skinparam NoteBorderColor black
skinparam ParticipantBackgroundColor white
skinparam ParticipantBorderColor black
skinparam ActivityBackgroundColor white
skinparam ActivityBorderColor black
skinparam StateBackgroundColor white
skinparam StateBorderColor black
skinparam RectangleBackgroundColor white
skinparam RectangleBorderColor black
skinparam ComponentBackgroundColor white
skinparam ComponentBorderColor black
skinparam DatabaseBackgroundColor white
skinparam DatabaseBorderColor black
hide footbox
""".strip()


DIAGRAMS = {
    "fig03_tcp_lifecycle": r"""
@startuml
participant "Client" as C
participant "Server" as S

== Thiết lập kết nối ==
C -> S : Bước một: yêu cầu mở kết nối
S --> C : Bước hai: chấp nhận và xác nhận
C -> S : Bước ba: xác nhận hoàn tất
note over C,S
Kênh truyền TCP hai chiều đã sẵn sàng
end note

== Trao đổi dữ liệu ==
C -> S : Gửi một bản tin yêu cầu
S --> C : Xác nhận dữ liệu đã nhận
S -> C : Gửi bản tin phản hồi
C --> S : Xác nhận dữ liệu đã nhận

== Kết thúc kết nối ==
C -> S : Đề nghị đóng chiều gửi
S --> C : Xác nhận đề nghị
S -> C : Đề nghị đóng chiều còn lại
C --> S : Xác nhận và giải phóng kết nối
@enduml
""",
    "fig05_architecture": r"""
@startuml
left to right direction
package "Nhiều máy trạm" {
  rectangle "Client A\nTạo yêu cầu và nhận kết quả" as CA
  rectangle "Client B\nTạo yêu cầu và nhận sự kiện" as CB
  rectangle "Client C\nNhắn tin và gọi thoại" as CC
  rectangle "Các Client khác" as CN
}
cloud "Mạng LAN hoặc Internet\nKết nối TCP hai chiều" as NET
package "Máy chủ" {
  rectangle "Bộ phận tiếp nhận kết nối" as LISTEN
  rectangle "Nhóm luồng xử lý riêng\ncho từng Client" as WORKERS
  rectangle "Xác thực và xử lý nghiệp vụ" as SERVICE
  rectangle "Quản lý phiên trực tuyến\nvà chuyển sự kiện" as ONLINE
}
database "Cơ sở dữ liệu MySQL" as DB
folder "Kho ảnh, tệp và âm thanh" as FILES

CA --> NET
CB --> NET
CC --> NET
CN --> NET
NET --> LISTEN : Yêu cầu và phản hồi
LISTEN --> WORKERS : Giao kết nối
WORKERS --> SERVICE : Chuyển bản tin
SERVICE --> DB : Đọc và ghi dữ liệu
SERVICE --> FILES : Lưu và tải tệp
SERVICE --> ONLINE : Phát sự kiện
ONLINE --> NET : Chuyển đến Client đích
@enduml
""",
    "fig06_lan_deployment": r"""
@startuml
left to right direction
node "Máy A\nServer và MySQL" as A
node "Bộ chuyển mạch\nhoặc bộ định tuyến Wi-Fi" as R
node "Máy B\nClient" as B
node "Máy C\nClient" as C
node "Máy D\nClient" as D
node "Các máy trạm khác" as N

A -- R : Kết nối mạng nội bộ
R -- B : Một kết nối TCP riêng
R -- C : Một kết nối TCP riêng
R -- D : Một kết nối TCP riêng
R -- N : Các kết nối độc lập

note bottom of A
Máy chủ là nút trung tâm.
Các Client không kết nối trực tiếp với nhau.
end note
@enduml
""",
    "fig07_framing": r"""
@startuml
top to bottom direction
rectangle "Client\nTạo một bản tin JSON" as A
rectangle "Đặt ký tự xuống dòng\nsau mỗi bản tin" as B
cloud "Luồng byte TCP\ncó thể chia nhỏ hoặc ghép các đoạn truyền" as C
rectangle "Server\nTích lũy các byte nhận được" as D
rectangle "Đọc đến ký tự xuống dòng\nđể lấy một bản tin hoàn chỉnh" as E
rectangle "Khôi phục gói tin\nvà chuyển tới bộ xử lý" as F

A -down-> B : Chuyển dữ liệu thành văn bản
B -down-> C : Gửi liên tiếp theo đúng thứ tự
C -down-> D : Truyền các byte
D -down-> E : Ghép lại dữ liệu
E -down-> F : Tách từng bản tin

note bottom of C
TCP bảo đảm thứ tự byte nhưng không giữ ranh giới của từng lần gửi.
Ký tự xuống dòng được dùng làm dấu phân cách thống nhất ở hai đầu.
end note
@enduml
""",
    "fig08_request_response": r"""
@startuml
participant "Client" as C
participant "Server" as S

== Yêu cầu và phản hồi ==
C -> C : Tạo một mã yêu cầu duy nhất
C -> S : Gửi yêu cầu kèm mã yêu cầu
S -> S : Kiểm tra phiên và xử lý nghiệp vụ
S --> C : Trả kết quả kèm cùng mã yêu cầu
C -> C : Ghép kết quả với thao tác đang chờ

== Sự kiện thời gian thực ==
S --> C : Gửi sự kiện không cần Client hỏi lại
C -> C : Chuyển sự kiện tới chức năng liên quan

note over C,S
Mã yêu cầu giúp phân biệt phản hồi với sự kiện do máy chủ chủ động gửi.
end note
@enduml
""",
    "fig09_server_algorithm": r"""
@startuml
start
:Mở cổng mạng và khởi tạo nhóm luồng;
while (Máy chủ còn hoạt động?) is (Có)
  :Chờ một Client kết nối;
  :Chấp nhận kết nối;
  :Giao kết nối cho một luồng xử lý riêng;
  fork
    :Luồng lắng nghe quay lại\nđể nhận Client tiếp theo;
  fork again
    :Nhận từng bản tin hoàn chỉnh;
    :Kiểm tra phiên và quyền truy cập;
    :Thực hiện nghiệp vụ;
    :Gửi phản hồi hoặc sự kiện;
    :Đóng phiên khi Client ngắt kết nối;
  end fork
endwhile (Không)
:Đóng cổng và giải phóng tài nguyên;
stop
@enduml
""",
    "fig10_client_algorithm": r"""
@startuml
start
:Nhập địa chỉ máy chủ và cổng kết nối;
:Mở kết nối TCP;
if (Kết nối thành công?) then (Có)
  :Khởi động luồng nhận dữ liệu nền;
  while (Người dùng còn làm việc?) is (Có)
    :Tạo và gửi yêu cầu;
    :Nhận dữ liệu từ máy chủ;
    if (Là phản hồi cho yêu cầu đang chờ?) then (Có)
      :Hoàn tất thao tác tương ứng;
    else (Không)
      :Chuyển sự kiện đến chức năng liên quan;
    endif
  endwhile (Không)
  :Gửi yêu cầu đăng xuất và đóng kết nối;
else (Không)
  :Thông báo không thể kết nối;
endif
stop
@enduml
""",
    "fig11_multithread": r"""
@startuml
top to bottom direction
package "Phía Client" {
  rectangle "Client A" as A
  rectangle "Client B" as B
  rectangle "Client C" as C
  rectangle "Các Client khác" as N
}
package "Phía Server" {
  rectangle "Luồng lắng nghe chung" as L
  rectangle "Nhóm luồng xử lý" as P
  rectangle "Luồng xử lý của Client A" as HA
  rectangle "Luồng xử lý của Client B" as HB
  rectangle "Luồng xử lý của Client C và các Client khác" as HC
  rectangle "Dịch vụ dùng chung" as S
  rectangle "Bộ quản lý phiên trực tuyến" as O
}
database "MySQL" as DB
folder "Kho tệp" as F

A --> L
B --> L
C --> L
N --> L
L --> P : Giao từng kết nối
P --> HA
P --> HB
P --> HC
HA --> S
HB --> S
HC --> S
S --> DB
S --> F
HA --> O
HB --> O
HC --> O
O --> A : Sự kiện cho Client A
O --> B : Sự kiện cho Client B
@enduml
""",
    "fig12_general_network": r"""
@startuml
top to bottom direction
package "Các Client" {
  rectangle "Client A\nĐăng nhập và bảng tin" as A
  rectangle "Client B\nNhắn tin" as B
  rectangle "Client C\nGọi thoại" as C
  rectangle "Các Client khác" as N
}
cloud "Kênh TCP\nYêu cầu, phản hồi và sự kiện" as TCP
package "Server" {
  rectangle "Tiếp nhận nhiều kết nối" as ACCEPT
  rectangle "Xử lý từng phiên độc lập" as SESSION
  rectangle "Dịch vụ tài khoản, bạn bè,\nbài viết, tin nhắn và cuộc gọi" as SERVICE
}
database "Dữ liệu nghiệp vụ" as DB
folder "Ảnh, tệp và âm thanh" as FS

A <--> TCP
B <--> TCP
C <--> TCP
N <--> TCP
TCP <--> ACCEPT
ACCEPT --> SESSION
SESSION --> SERVICE
SERVICE --> DB
SERVICE --> FS
@enduml
""",
    "fig13_realtime_clients": r"""
@startuml
participant "Client A\nNgười gửi hoặc người gọi" as A
participant "Server" as S
participant "Client B\nNgười nhận" as B
participant "Client C\nThành viên liên quan" as C

A -> S : Gửi tin nhắn hoặc yêu cầu gọi
S -> S : Xác thực phiên và kiểm tra quyền
S -> S : Lưu trạng thái cần thiết
S --> B : Chuyển sự kiện thời gian thực
S --> C : Chuyển sự kiện khi có liên quan
B -> S : Gửi phản hồi của người nhận
S --> A : Thông báo kết quả cho người gửi

group Khi cuộc gọi được chấp nhận
A -> S : Gửi các khung âm thanh
S --> B : Chuyển tiếp khung âm thanh
B -> S : Gửi các khung âm thanh
S --> A : Chuyển tiếp khung âm thanh
end
@enduml
""",
    "fig14_activity_register": r"""
@startuml
start
partition "Client" {
  :Nhập tên đăng nhập, mật khẩu và thông tin cá nhân;
  :Gửi yêu cầu đăng ký;
}
partition "Server" {
  :Kiểm tra định dạng và dữ liệu bắt buộc;
  if (Tên đăng nhập đã tồn tại?) then (Có)
    :Trả thông báo cần chọn tên khác;
  else (Không)
    :Mã hóa mật khẩu;
    :Lưu tài khoản mới;
    :Trả kết quả đăng ký thành công;
  endif
}
partition "Client" {
  :Hiển thị kết quả cho người dùng;
}
stop
@enduml
""",
    "fig15_activity_login": r"""
@startuml
start
partition "Client" {
  :Nhập thông tin đăng nhập;
  :Gửi yêu cầu xác thực;
}
partition "Server" {
  :Tìm tài khoản và kiểm tra mật khẩu;
  if (Thông tin hợp lệ?) then (Có)
    :Gắn người dùng với phiên kết nối;
    :Cập nhật trạng thái trực tuyến;
    :Thông báo trạng thái tới các Client liên quan;
    :Trả kết quả đăng nhập thành công;
  else (Không)
    :Trả thông báo đăng nhập không thành công;
  endif
}
partition "Client" {
  :Hiển thị kết quả;
}
stop
@enduml
""",
    "fig16_activity_post": r"""
@startuml
start
partition "Client" {
  :Chọn ảnh và nhập nội dung bài viết;
  :Gửi dữ liệu bài viết;
}
partition "Server" {
  :Kiểm tra phiên, loại tệp và kích thước ảnh;
  if (Dữ liệu hợp lệ?) then (Có)
    :Lưu ảnh vào kho tệp;
    :Lưu thông tin bài viết vào cơ sở dữ liệu;
    :Trả kết quả thành công;
  else (Không)
    :Trả lý do không thể đăng bài;
  endif
}
partition "Client" {
  :Cập nhật bảng tin hoặc hiển thị lỗi;
}
stop
@enduml
""",
    "fig17_activity_message_seen": r"""
@startuml
start
partition "Client A" {
  :Soạn và gửi tin nhắn;
}
partition "Server" {
  :Kiểm tra phiên và quyền tham gia hội thoại;
  :Lưu tin nhắn;
  :Xác nhận cho Client A;
  if (Client B đang trực tuyến?) then (Có)
    :Chuyển tin nhắn mới tới Client B;
  else (Không)
    :Giữ tin nhắn để đồng bộ khi kết nối lại;
  endif
}
partition "Client B" {
  :Hiển thị tin nhắn;
  :Gửi xác nhận đã xem;
}
partition "Server" {
  :Lưu trạng thái đã xem;
  :Thông báo trạng thái cho Client A;
}
stop
@enduml
""",
    "fig18_activity_call": r"""
@startuml
start
partition "Client A" {
  :Bắt đầu cuộc gọi tới Client B;
}
partition "Server" {
  :Kiểm tra quan hệ và trạng thái trực tuyến;
  :Chuyển yêu cầu gọi tới Client B;
}
partition "Client B" {
  if (Chấp nhận cuộc gọi?) then (Có)
    :Gửi phản hồi chấp nhận;
  else (Không)
    :Gửi phản hồi từ chối hoặc để hết thời gian chờ;
  endif
}
partition "Server" {
  if (Cuộc gọi được chấp nhận?) then (Có)
    :Thiết lập trạng thái đang kết nối;
    :Chuyển tiếp âm thanh hai chiều;
    :Kết thúc và lưu lịch sử cuộc gọi;
  else (Không)
    :Cập nhật trạng thái từ chối hoặc nhỡ;
  endif
}
stop
@enduml
""",
    "fig19_seq_auth": r"""
@startuml
participant "Client" as C
participant "Server" as S
participant "Dịch vụ xác thực" as A
database "MySQL" as D

== Đăng ký ==
C -> S : Gửi thông tin đăng ký
S -> A : Yêu cầu kiểm tra và tạo tài khoản
A -> D : Kiểm tra tên đăng nhập và lưu tài khoản
D --> A : Trả kết quả
A --> S : Trả kết quả đăng ký
S --> C : Thông báo cho người dùng

== Đăng nhập ==
C -> S : Gửi thông tin đăng nhập
S -> A : Yêu cầu xác thực
A -> D : Đọc tài khoản
D --> A : Trả dữ liệu tài khoản
A --> S : Xác nhận hoặc từ chối
S --> C : Trả kết quả đăng nhập
@enduml
""",
    "fig20_seq_friend": r"""
@startuml
participant "Client A" as A
participant "Server" as S
database "MySQL" as D
participant "Client B" as B

A -> S : Gửi lời mời kết bạn tới Client B
S -> D : Lưu lời mời đang chờ
S --> A : Xác nhận đã gửi lời mời
S --> B : Thông báo có lời mời mới
B -> S : Chấp nhận lời mời
S -> D : Cập nhật quan hệ bạn bè hai chiều
S --> B : Xác nhận chấp nhận thành công
S --> A : Thông báo hai người đã trở thành bạn bè
@enduml
""",
    "fig21_seq_feed": r"""
@startuml
participant "Client A\nNgười đăng bài" as A
participant "Server" as S
database "MySQL" as D
participant "Kho ảnh" as F
participant "Client B\nNgười xem" as B

A -> S : Gửi nội dung và ảnh bài viết
S -> F : Lưu tệp ảnh
S -> D : Lưu thông tin bài viết
S --> A : Xác nhận đăng bài thành công
B -> S : Yêu cầu tải bảng tin
S -> D : Đọc danh sách bài viết phù hợp
D --> S : Trả danh sách bài viết
S --> B : Trả thông tin bảng tin
B -> S : Yêu cầu tải ảnh của một bài viết
S -> F : Đọc tệp ảnh
F --> S : Trả dữ liệu ảnh
S --> B : Trả ảnh cho Client B
@enduml
""",
    "fig22_seq_reaction": r"""
@startuml
participant "Client A" as A
participant "Server" as S
database "MySQL" as D
participant "Client B\nChủ bài viết" as B

A -> S : Gửi yêu cầu thích bài viết
S -> D : Lưu lượt thích
S --> A : Trả kết quả
S --> B : Thông báo bài viết có lượt thích mới
A -> S : Gửi nội dung bình luận
S -> D : Lưu bình luận
S --> A : Trả kết quả
S --> B : Thông báo bài viết có bình luận mới
@enduml
""",
    "fig23_seq_message_seen": r"""
@startuml
participant "Client A\nNgười gửi" as A
participant "Server" as S
database "MySQL" as D
participant "Client B\nNgười nhận" as B

A -> S : Gửi tin nhắn
S -> D : Lưu tin nhắn
S --> A : Xác nhận đã nhận tin nhắn
S --> B : Chuyển tin nhắn mới
B -> S : Gửi xác nhận đã xem
S -> D : Lưu trạng thái đã xem
S --> A : Thông báo người nhận đã xem
@enduml
""",
    "fig24_seq_attachment": r"""
@startuml
participant "Client A\nNgười gửi" as A
participant "Server" as S
participant "Kho tệp" as F
participant "Client B\nNgười nhận" as B

A -> S : Gửi ảnh, tệp hoặc tin nhắn thoại
S -> S : Kiểm tra loại tệp và kích thước
S -> F : Lưu dữ liệu tệp
S --> A : Xác nhận gửi thành công
S --> B : Thông báo có tin nhắn mới
B -> S : Yêu cầu tải tệp đính kèm
S -> F : Đọc tệp được phép tải
F --> S : Trả dữ liệu tệp
S --> B : Trả tệp cho Client B
@enduml
""",
    "fig25_seq_call": r"""
@startuml
participant "Client A\nNgười gọi" as A
participant "Server" as S
database "MySQL" as D
participant "Client B\nNgười nhận" as B

A -> S : Gửi yêu cầu bắt đầu cuộc gọi
S -> D : Lưu trạng thái đang gọi
S --> B : Thông báo có cuộc gọi đến
alt Client B chấp nhận
  B -> S : Chấp nhận cuộc gọi
  S -> D : Cập nhật trạng thái đã kết nối
  S --> A : Thông báo cuộc gọi được chấp nhận
  loop Trong thời gian đàm thoại
    A -> S : Gửi khung âm thanh
    S --> B : Chuyển tiếp khung âm thanh
    B -> S : Gửi khung âm thanh
    S --> A : Chuyển tiếp khung âm thanh
  end
  A -> S : Kết thúc cuộc gọi
  S -> D : Lưu thời điểm kết thúc
  S --> B : Thông báo cuộc gọi đã kết thúc
else Client B từ chối hoặc không trả lời
  B -> S : Từ chối hoặc hết thời gian chờ
  S -> D : Lưu trạng thái phù hợp
  S --> A : Thông báo kết quả cuộc gọi
end
@enduml
""",
    "fig26_seq_group_call": r"""
@startuml
participant "Client A\nChủ cuộc gọi" as A
participant "Server" as S
participant "Client B\nThành viên" as B
participant "Client C\nThành viên" as C

A -> S : Bắt đầu cuộc gọi nhóm
S --> B : Gửi lời mời tham gia
S --> C : Gửi lời mời tham gia
B -> S : Chấp nhận tham gia
C -> S : Chấp nhận tham gia
S --> A : Cập nhật danh sách thành viên
loop Trong thời gian gọi nhóm
  A -> S : Gửi khung âm thanh
  B -> S : Gửi khung âm thanh
  C -> S : Gửi khung âm thanh
  S --> A : Chuyển âm thanh của các thành viên khác
  S --> B : Chuyển âm thanh của các thành viên khác
  S --> C : Chuyển âm thanh của các thành viên khác
end
A -> S : Kết thúc cuộc gọi nhóm
S --> B : Thông báo kết thúc
S --> C : Thông báo kết thúc
@enduml
""",
    "fig27_seq_remove_member": r"""
@startuml
participant "Client chủ nhóm" as O
participant "Server" as S
database "MySQL" as D
participant "Client thành viên" as M

O -> S : Yêu cầu xóa thành viên khỏi nhóm
S -> D : Kiểm tra quyền chủ nhóm
alt Có quyền quản lý
  S -> D : Xóa thành viên khỏi danh sách nhóm
  S --> O : Xác nhận thao tác thành công
  S --> M : Thông báo đã bị xóa khỏi nhóm
else Không có quyền quản lý
  S --> O : Từ chối thao tác và nêu lý do
end
@enduml
""",
    "fig28_seq_reconnect": r"""
@startuml
participant "Client" as C
participant "Server" as S
database "MySQL" as D
participant "Client liên quan" as F

C -> S : Gửi yêu cầu đăng xuất và đóng kết nối
S -> S : Dọn phiên trực tuyến
S -> D : Cập nhật trạng thái ngoại tuyến
S --> F : Thông báo người dùng đã ngoại tuyến
== Khi đăng nhập lại ==
C -> S : Đăng nhập và mở phiên mới
S -> D : Đọc tin nhắn và thông báo chưa nhận
D --> S : Trả dữ liệu cần đồng bộ
S --> C : Trả dữ liệu và số lượng chưa đọc
@enduml
""",
    "fig29_call_state": r"""
@startuml
state "Đang gửi yêu cầu" as Requesting
state "Đang kết nối" as Connected
state "Bị từ chối" as Rejected
state "Cuộc gọi nhỡ" as Missed
state "Đã kết thúc" as Ended
[*] --> Requesting : Người dùng bắt đầu gọi
Requesting --> Connected : Người nhận chấp nhận
Requesting --> Rejected : Người nhận từ chối
Requesting --> Missed : Hết thời gian chờ
Connected --> Ended : Một bên kết thúc
Rejected --> [*]
Missed --> [*]
Ended --> [*]
@enduml
""",
    "fig33_audio_flow": r"""
@startuml
top to bottom direction
rectangle "Client A\nThu âm từ micro" as A1
rectangle "Chia âm thanh thành\ncác khung PCM" as A2
cloud "Kết nối TCP" as N1
rectangle "Server\nKiểm tra phiên và định tuyến" as S
cloud "Kết nối TCP" as N2
rectangle "Client B\nXếp khung vào bộ đệm" as B1
rectangle "Phát âm thanh ra loa" as B2

A1 -down-> A2 : Tạo dữ liệu âm thanh
A2 -down-> N1 : Gửi từng khung
N1 -right-> S : Truyền tới máy chủ
S -down-> N2 : Chuyển đúng người nhận
N2 -left-> B1 : Nhận theo thứ tự
B1 -down-> B2 : Phát liên tục
@enduml
""",
    "fig34_pcm_mixer": r"""
@startuml
start
:Nhận các khung âm thanh\ntừ những thành viên khác;
:Căn các khung theo cùng thời điểm;
:Chuyển từng cặp byte\nthành mẫu PCM có dấu;
:Cộng các mẫu ở cùng vị trí;
:Giới hạn tổng trong miền\ncủa PCM mười sáu bit;
:Tạo một khung âm thanh hỗn hợp;
:Đưa khung vào bộ đệm phát;
stop
@enduml
""",
}


CAPTION_TO_DIAGRAM = {
    "Hình 3.": ("fig03_tcp_lifecycle", 11.8),
    "Hình 5.": ("fig05_architecture", 15.7),
    "Hình 6.": ("fig06_lan_deployment", 15.2),
    "Hình 7.": ("fig07_framing", 15.7),
    "Hình 8.": ("fig08_request_response", 12.8),
    "Hình 9.": ("fig09_server_algorithm", 11.0),
    "Hình 10.": ("fig10_client_algorithm", 10.5),
    "Hình 11.": ("fig11_multithread", 15.7),
    "Hình 12.": ("fig12_general_network", 15.7),
    "Hình 13.": ("fig13_realtime_clients", 14.6),
    "Hình 14.": ("fig14_activity_register", 7.5),
    "Hình 15.": ("fig15_activity_login", 7.5),
    "Hình 16.": ("fig16_activity_post", 7.5),
    "Hình 17.": ("fig17_activity_message_seen", 6.6),
    "Hình 18.": ("fig18_activity_call", 6.8),
    "Hình 19.": ("fig19_seq_auth", 15.2),
    "Hình 20.": ("fig20_seq_friend", 15.2),
    "Hình 21.": ("fig21_seq_feed", 15.7),
    "Hình 22.": ("fig22_seq_reaction", 14.8),
    "Hình 23.": ("fig23_seq_message_seen", 14.8),
    "Hình 24.": ("fig24_seq_attachment", 14.8),
    "Hình 25.": ("fig25_seq_call", 15.4),
    "Hình 26.": ("fig26_seq_group_call", 15.4),
    "Hình 27.": ("fig27_seq_remove_member", 14.5),
    "Hình 28.": ("fig28_seq_reconnect", 14.5),
    "Hình 29.": ("fig29_call_state", 8.2),
    "Hình 33.": ("fig33_audio_flow", 11.5),
    "Hình 34.": ("fig34_pcm_mixer", 8.8),
}


CAPTION_SUFFIXES = {
    "Hình 3.": "Vòng đời kết nối và trao đổi dữ liệu qua TCP",
    "Hình 5.": "Kiến trúc tổng thể của hệ thống DiTuVippro",
    "Hình 6.": "Mô hình triển khai nhiều Client trên mạng LAN",
    "Hình 7.": "Phân tách bản tin trên luồng byte TCP",
    "Hình 8.": "Ghép phản hồi theo mã yêu cầu và tiếp nhận sự kiện thời gian thực",
    "Hình 9.": "Quy trình tiếp nhận và xử lý kết nối ở Server",
    "Hình 10.": "Quy trình gửi yêu cầu và nhận dữ liệu ở Client",
    "Hình 11.": "Tổ chức đa luồng cho nhiều Client tại Server",
    "Hình 12.": "Luồng dữ liệu tổng quát giữa các Client, Server và tầng lưu trữ",
    "Hình 13.": "Trao đổi tin nhắn và gọi thoại giữa nhiều Client",
    "Hình 14.": "Luồng đăng ký tài khoản",
    "Hình 15.": "Luồng đăng nhập và cập nhật trạng thái trực tuyến",
    "Hình 16.": "Luồng đăng bài kèm ảnh",
    "Hình 17.": "Luồng gửi tin nhắn và xác nhận đã xem",
    "Hình 18.": "Luồng thiết lập và kết thúc cuộc gọi một người với một người",
    "Hình 19.": "Trình tự đăng ký và đăng nhập",
    "Hình 20.": "Trình tự gửi và chấp nhận lời mời kết bạn",
    "Hình 21.": "Trình tự đăng bài, tải bảng tin và tải ảnh",
    "Hình 22.": "Trình tự thích và bình luận bài viết",
    "Hình 23.": "Trình tự gửi tin nhắn và xác nhận đã xem",
    "Hình 24.": "Trình tự gửi và tải tệp đa phương tiện trong trò chuyện",
    "Hình 25.": "Trình tự báo hiệu và truyền âm thanh cuộc gọi một người với một người",
    "Hình 26.": "Trình tự cuộc gọi thoại nhóm",
    "Hình 27.": "Trình tự chủ nhóm xóa thành viên",
    "Hình 28.": "Trình tự đăng xuất và đồng bộ dữ liệu khi đăng nhập lại",
    "Hình 29.": "Các trạng thái của một cuộc gọi",
    "Hình 33.": "Luồng thu, chuyển tiếp và phát khung âm thanh",
    "Hình 34.": "Quy trình trộn các luồng âm thanh PCM trong cuộc gọi nhóm",
}


def build_diagrams() -> None:
    GEN.mkdir(parents=True, exist_ok=True)
    puml_paths = []
    for name, body in DIAGRAMS.items():
        source = body.replace("@startuml", "@startuml\n" + COMMON, 1).strip() + "\n"
        path = GEN / f"{name}.puml"
        path.write_text(source, encoding="utf-8")
        puml_paths.append(path)
    subprocess.run(
        ["java", "-jar", str(JAR), "-charset", "UTF-8", "-tpng", *map(str, puml_paths)],
        check=True,
        cwd=GEN,
    )


def find_exact(doc: Document, text: str) -> Paragraph:
    for paragraph in doc.paragraphs:
        if paragraph.text.strip() == text:
            return paragraph
    raise KeyError(text)


def find_prefix(doc: Document, prefix: str) -> Paragraph:
    for paragraph in doc.paragraphs:
        if paragraph.text.strip().startswith(prefix):
            return paragraph
    raise KeyError(prefix)


def set_text(paragraph: Paragraph, text: str, *, align=None, first_line=None) -> None:
    paragraph.clear()
    run = paragraph.add_run(text)
    run.font.name = "Times New Roman"
    run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    run.font.size = Pt(13)
    if align is not None:
        paragraph.alignment = align
    if first_line is not None:
        paragraph.paragraph_format.first_line_indent = Cm(first_line)


def replace_caption_suffix(doc: Document, prefix: str, suffix: str) -> None:
    paragraph = find_prefix(doc, prefix)
    runs = list(paragraph.runs)
    boundary = next((i for i, run in enumerate(runs) if run.text.startswith(". ")), None)
    if boundary is None:
        raise RuntimeError(f"Không tìm thấy ranh giới chú thích: {paragraph.text}")
    boundary_run = runs[boundary]
    boundary_run.text = ". " + suffix
    boundary_run.font.name = "Times New Roman"
    boundary_run._element.get_or_add_rPr().rFonts.set(qn("w:eastAsia"), "Times New Roman")
    boundary_run.font.size = Pt(13)
    boundary_run.bold = True
    boundary_run.italic = True
    for run in runs[boundary + 1:]:
        paragraph._p.remove(run._r)
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.first_line_indent = Cm(0)
    paragraph.paragraph_format.space_before = Pt(3)
    paragraph.paragraph_format.space_after = Pt(6)


def replace_image_before_caption(doc: Document, prefix: str, image_path: Path, width_cm: float) -> None:
    caption = find_prefix(doc, prefix)
    previous = caption._p.getprevious()
    if previous is None or previous.tag != qn("w:p"):
        raise RuntimeError(f"Không tìm thấy đoạn hình trước {prefix}")
    for child in list(previous):
        if child.tag != qn("w:pPr"):
            previous.remove(child)
    image_paragraph = Paragraph(previous, caption._parent)
    image_paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    image_paragraph.paragraph_format.first_line_indent = Cm(0)
    image_paragraph.paragraph_format.keep_with_next = True
    image_paragraph.paragraph_format.space_before = Pt(3)
    image_paragraph.paragraph_format.space_after = Pt(0)
    image_paragraph.add_run().add_picture(str(image_path), width=Cm(width_cm))


def move_general_diagrams(doc: Document) -> None:
    start = find_exact(doc, "2.5.1. Sơ đồ tổng quát của hệ thống mạng")
    end = find_exact(doc, "2.5.2. Đặc tả luồng xử lý Client–Server")
    target = find_exact(doc, "2.2.3. Tổ chức các thành phần mã nguồn")
    body = doc._element.body
    children = list(body)
    start_index = children.index(start._p)
    end_index = children.index(end._p)
    block = children[start_index:end_index]
    for element in block:
        target._p.addprevious(element)

    set_text(start, "2.2.3. Mô hình giao tiếp tổng quát giữa nhiều Client", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)
    set_text(target, "2.2.4. Tổ chức các thành phần mã nguồn", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)
    set_text(find_exact(doc, "2.5. Sơ đồ tổng quát và phân tích luồng chức năng mạng"),
             "2.5. Phân tích luồng chức năng mạng", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)
    set_text(end, "2.5.1. Đặc tả luồng xử lý Client–Server", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)
    set_text(find_exact(doc, "2.5.3. Biểu đồ hoạt động"), "2.5.2. Biểu đồ hoạt động", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)
    set_text(find_exact(doc, "2.5.4. Biểu đồ tuần tự – tương tác giữa các máy"),
             "2.5.3. Biểu đồ trình tự tương tác giữa các máy", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)
    set_text(find_exact(doc, "2.5.5. Biểu đồ trạng thái cuộc gọi"),
             "2.5.4. Biểu đồ trạng thái cuộc gọi", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)


def replace_paragraph_by_prefix(doc: Document, prefix: str, new_text: str) -> None:
    paragraph = find_prefix(doc, prefix)
    set_text(paragraph, new_text, align=WD_ALIGN_PARAGRAPH.JUSTIFY, first_line=1)
    paragraph.paragraph_format.line_spacing = 1.15
    paragraph.paragraph_format.space_after = Pt(3)


def revise_prose(doc: Document) -> None:
    replacements = {
        "DiTuVippro không dùng RMI":
            "DiTuVippro không dùng RMI mà tự thiết kế giao thức trên Socket thuần. Mỗi yêu cầu mang một mã riêng để Server trả kết quả đúng thao tác đang chờ; các thông báo thời gian thực được Server chủ động chuyển đến Client liên quan. Cách tổ chức này giúp làm rõ cơ chế yêu cầu, phản hồi và gọi ngược trong lập trình mạng mà không phụ thuộc vào RMI.",
        "Gói tin được tuần tự hóa sang JSON":
            "Gói tin được chuyển thành văn bản JSON theo mã hóa UTF-8 bằng thư viện Gson. Định dạng này dễ kiểm tra, cho phép bổ sung trường dữ liệu và tự mã hóa ký tự xuống dòng nằm trong nội dung. Vì vậy, ký tự xuống dòng đặt ở cuối mỗi gói có thể được dùng làm ranh giới bản tin trên kết nối TCP.",
        "Máy A chạy Server và MySQL":
            "Máy A chạy Server và MySQL, đóng vai trò nút trung tâm. Máy B, máy C và các máy trạm khác chạy Client, mỗi máy duy trì một kết nối riêng đến máy A qua bộ chuyển mạch hoặc bộ định tuyến Wi-Fi. Khi một Client mất kết nối, Server dọn phiên của Client đó mà không ảnh hưởng đến các kết nối còn lại.",
        "Mỗi gói JSON được kết thúc bằng":
            "Ứng dụng đặt một ký tự xuống dòng sau mỗi bản tin JSON. Ở phía gửi, dữ liệu được ghi đầy đủ rồi đẩy ngay vào kết nối; ở phía nhận, bộ đệm tích lũy các byte cho đến khi gặp ký tự phân cách, từ đó khôi phục đúng một bản tin hoàn chỉnh. Ký tự xuống dòng nằm trong nội dung văn bản được mã hóa an toàn nên không làm tách nhầm bản tin.",
        "Một socket TCP song công":
            "Một kết nối đồng thời mang phản hồi cho thao tác đang chờ và các sự kiện do Server chủ động gửi. Client gắn một mã duy nhất cho từng yêu cầu; phản hồi mang cùng mã sẽ hoàn tất đúng thao tác tương ứng, còn dữ liệu không gắn với thao tác đang chờ được chuyển tới bộ phận xử lý sự kiện.",
        "Server được xây dựng theo 6 bước":
            "Server được tổ chức theo quy trình: mở cổng, chờ kết nối, chấp nhận Client, giao kết nối cho một luồng xử lý riêng, nhận từng bản tin hoàn chỉnh, thực hiện nghiệp vụ và gửi kết quả. Luồng lắng nghe luôn quay lại nhận Client mới, trong khi các luồng xử lý làm việc độc lập với từng phiên.",
        "Client mở Socket tới IP":
            "Client mở kết nối tới địa chỉ và cổng của Server, sau đó duy trì một luồng nền để nhận dữ liệu liên tục. Yêu cầu của người dùng được gửi qua kết nối này; phản hồi được ghép với thao tác đang chờ, còn sự kiện thời gian thực được chuyển tới chức năng liên quan. Khi đăng xuất hoặc đóng chương trình, Client đóng kết nối và giải phóng tài nguyên.",
        "Hai sơ đồ tổng quát dưới đây":
            "Hai sơ đồ dưới đây bổ sung cho kiến trúc và mô hình triển khai. Sơ đồ thứ nhất mô tả đường đi của dữ liệu giữa nhiều Client, Server và tầng lưu trữ; sơ đồ thứ hai làm rõ cách Server trung gian chuyển tin nhắn, trạng thái và âm thanh giữa các Client đang kết nối.",
        "Bảng tin trả về danh sách bài":
            "Server trả danh sách bài viết cùng số lượt thích, số bình luận và trạng thái tương tác của người dùng. Ảnh của từng bài được Client tải riêng theo định danh bài viết để tránh làm gói bảng tin quá lớn.",
        "Khi nhiều người nói cùng lúc":
            "Khi nhiều người nói cùng lúc, mỗi thành viên nhận nhiều luồng PCM. Bộ trộn cộng các mẫu ở cùng vị trí, giới hạn kết quả trong miền giá trị của PCM mười sáu bit để tránh vỡ tiếng, rồi tạo một khung âm thanh hỗn hợp đưa ra loa.",
    }
    for prefix, new_text in replacements.items():
        replace_paragraph_by_prefix(doc, prefix, new_text)

    heading = find_exact(doc, "2.3.3. Ghép yêu cầu và phản hồi bằng requestId")
    set_text(heading, "2.3.3. Ghép yêu cầu và phản hồi bằng mã yêu cầu", align=WD_ALIGN_PARAGRAPH.LEFT, first_line=0)


def replace_range_with_paragraph(doc: Document, start_heading: str, end_heading: str, text: str) -> None:
    start = find_exact(doc, start_heading)
    end = find_exact(doc, end_heading)
    body = doc._element.body
    children = list(body)
    start_index = children.index(start._p)
    end_index = children.index(end._p)
    for element in children[start_index + 1:end_index]:
        body.remove(element)
    paragraph_xml = doc.add_paragraph()._p
    end._p.addprevious(paragraph_xml)
    paragraph = Paragraph(paragraph_xml, end._parent)
    set_text(paragraph, text, align=WD_ALIGN_PARAGRAPH.JUSTIFY, first_line=1)
    paragraph.paragraph_format.line_spacing = 1.15
    paragraph.paragraph_format.space_after = Pt(3)


def simplify_implementation_section(doc: Document) -> None:
    replace_paragraph_by_prefix(
        doc,
        "Các đoạn mã dưới đây",
        "Các thuật toán dưới đây được diễn đạt theo từng bước xử lý để làm rõ luồng mạng, thay cho việc chép lại mã nguồn dài.",
    )
    replace_range_with_paragraph(
        doc,
        "3.2.1. Vòng đọc gói tin và tách gói ở Server",
        "3.2.2. Ghép yêu cầu–phản hồi bất đồng bộ ở Client",
        "Mỗi kết nối có một luồng xử lý riêng. Luồng này liên tục nhận dữ liệu, tách từng bản tin theo ký tự xuống dòng, khôi phục gói tin, kiểm tra phiên rồi chuyển yêu cầu đến dịch vụ phù hợp. Khi Client ngắt kết nối, Server xóa phiên trực tuyến và đóng tài nguyên của kết nối đó.",
    )
    replace_range_with_paragraph(
        doc,
        "3.2.2. Ghép yêu cầu–phản hồi bất đồng bộ ở Client",
        "3.2.3. Đẩy sự kiện thời gian thực đến người dùng online",
        "Trước khi gửi yêu cầu, Client tạo một mã duy nhất và ghi nhận thao tác đang chờ. Luồng nhận dữ liệu hoạt động độc lập: phản hồi mang mã trùng khớp sẽ hoàn tất thao tác tương ứng; dữ liệu không khớp với yêu cầu đang chờ được chuyển sang bộ xử lý sự kiện thời gian thực.",
    )
    replace_range_with_paragraph(
        doc,
        "3.2.3. Đẩy sự kiện thời gian thực đến người dùng online",
        "3.2.4. Trộn âm thanh PCM trong cuộc gọi nhóm",
        "Server tra cứu phiên trực tuyến theo định danh người dùng. Nếu người nhận đang kết nối, sự kiện được ghi xuống đúng kết nối của họ; nếu người nhận ngoại tuyến, dữ liệu nghiệp vụ vẫn được lưu trong cơ sở dữ liệu để đồng bộ khi đăng nhập lại.",
    )
    replace_range_with_paragraph(
        doc,
        "3.2.4. Trộn âm thanh PCM trong cuộc gọi nhóm",
        "3.3. Hướng dẫn cài đặt và sử dụng",
        "Bộ trộn nhận các khung âm thanh của những thành viên khác, căn chúng theo cùng thời điểm, chuyển từng cặp byte thành mẫu PCM, cộng các mẫu ở cùng vị trí và giới hạn kết quả trong miền PCM mười sáu bit. Khung hỗn hợp sau đó được đưa vào bộ đệm phát của Client.",
    )


def add_mysql_startup_note(doc: Document) -> None:
    next_heading = find_exact(doc, "3.3.2. Cấu hình Server")
    paragraph_xml = doc.add_paragraph()._p
    next_heading._p.addprevious(paragraph_xml)
    paragraph = Paragraph(paragraph_xml, next_heading._parent)
    set_text(
        paragraph,
        "Trước khi khởi chạy Server, cần bảo đảm dịch vụ MySQL đang hoạt động và chấp nhận kết nối tại cổng cấu hình. Nếu chương trình báo không thể kết nối hoặc kết nối bị từ chối, cần kiểm tra dịch vụ MySQL, cổng 3306, tên cơ sở dữ liệu dituvippro, tài khoản và mật khẩu trong tệp cấu hình.",
        align=WD_ALIGN_PARAGRAPH.JUSTIFY,
        first_line=1,
    )
    paragraph.paragraph_format.line_spacing = 1.15
    paragraph.paragraph_format.space_after = Pt(3)


def clean_chapter_two_code(doc: Document) -> None:
    replace_paragraph_by_prefix(
        doc,
        "TCP chỉ cung cấp luồng byte",
        "TCP chỉ cung cấp luồng byte nên ứng dụng cần quy ước cấu trúc bản tin riêng. Mỗi bản tin gồm loại thông điệp, mã yêu cầu, trạng thái xử lý, thông báo, dữ liệu chi tiết và thời điểm tạo. Ý nghĩa của từng trường được trình bày trong bảng dưới đây.",
    )
    code_start = find_exact(doc, "{")
    table_caption = find_prefix(doc, "Bảng 9.")
    body = doc._element.body
    children = list(body)
    start_index = children.index(code_start._p)
    end_index = children.index(table_caption._p)
    for element in children[start_index:end_index]:
        body.remove(element)

    figure_caption = find_prefix(doc, "Hình 9.")
    next_heading = find_exact(doc, "2.4.2. Thuật toán phía Client")
    children = list(body)
    start_index = children.index(figure_caption._p)
    end_index = children.index(next_heading._p)
    for element in children[start_index + 1:end_index]:
        body.remove(element)

    replace_paragraph_by_prefix(
        doc,
        "Hệ thống định nghĩa hơn 50 loại gói",
        "Hệ thống định nghĩa các loại gói theo từng nhóm chức năng. Ngoài phản hồi cho yêu cầu, Server còn chủ động gửi sự kiện thời gian thực tới Client đang liên quan.",
    )
    replace_paragraph_by_prefix(
        doc,
        "Giáo trình mô tả Server đa tuyến",
        "Server dùng một luồng lắng nghe chung và giao mỗi kết nối cho một luồng xử lý riêng trong nhóm luồng. Khi Client A gửi dữ liệu cho Client B, luồng của A xử lý yêu cầu, bộ quản lý phiên tìm kết nối đang hoạt động của B, rồi Server chuyển sự kiện xuống đúng kết nối đó. Cách tổ chức này hỗ trợ nhiều Client đồng thời nhưng vẫn giới hạn tài nguyên.",
    )


def remove_page_borders(doc: Document) -> None:
    for section in doc.sections:
        border = section._sectPr.find(qn("w:pgBorders"))
        if border is not None:
            section._sectPr.remove(border)


def remove_interface_evidence(doc: Document) -> None:
    start = find_prefix(doc, "Dưới đây là hình ảnh minh chứng giao diện thực tế")
    end = find_exact(doc, "3.4. Kiểm thử")
    body = doc._element.body
    children = list(body)
    start_index = children.index(start._p)
    end_index = children.index(end._p)
    for element in children[start_index:end_index]:
        body.remove(element)


def center_all_figures(doc: Document) -> None:
    for index, paragraph in enumerate(doc.paragraphs):
        if paragraph._p.xpath(".//w:drawing"):
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
            paragraph.paragraph_format.first_line_indent = Cm(0)
            paragraph.paragraph_format.keep_with_next = True
            paragraph.paragraph_format.space_before = Pt(3)
            paragraph.paragraph_format.space_after = Pt(0)
        if paragraph.style.name == "Caption" and paragraph.text.strip().startswith("Hình "):
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
            paragraph.paragraph_format.first_line_indent = Cm(0)
            paragraph.paragraph_format.space_before = Pt(3)
            paragraph.paragraph_format.space_after = Pt(6)
            if index > 0:
                doc.paragraphs[index - 1].paragraph_format.keep_with_next = True


def main() -> None:
    if not JAR.exists():
        raise FileNotFoundError(JAR)
    build_diagrams()
    shutil.copy2(SRC, BACKUP)
    doc = Document(SRC)
    move_general_diagrams(doc)
    revise_prose(doc)
    simplify_implementation_section(doc)
    add_mysql_startup_note(doc)
    clean_chapter_two_code(doc)
    remove_interface_evidence(doc)
    remove_page_borders(doc)

    for prefix, (name, width_cm) in CAPTION_TO_DIAGRAM.items():
        replace_image_before_caption(doc, prefix, GEN / f"{name}.png", width_cm)
    for prefix, suffix in CAPTION_SUFFIXES.items():
        replace_caption_suffix(doc, prefix, suffix)

    center_all_figures(doc)
    doc.core_properties.title = "Báo cáo đồ án Lập trình mạng DiTuVippro"
    doc.save(OUT)
    print(OUT)


if __name__ == "__main__":
    main()
