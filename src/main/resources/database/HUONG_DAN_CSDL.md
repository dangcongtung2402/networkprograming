# Cơ sở dữ liệu DiTuVippro

## Cấu hình kết nối

Server đọc cấu hình tại file `server.properties` ở thư mục gốc dự án:

```properties
db.host=localhost
db.port=3306
db.name=dituvippro
db.user=root
db.password=
server.port=5000
server.maxThreads=100
```

Nếu MySQL nằm trên máy khác, đổi `db.host` thành IP máy MySQL và cho phép kết nối từ máy chạy server.

## Tạo các bảng

1. Mở MySQL Workbench.
2. Chọn **File → Open SQL Script**.
3. Mở `src/main/resources/database/dituvippro.sql`.
4. Chạy toàn bộ file.

File SQL không xóa database và có thể chạy lại an toàn. Khi chạy `ServerMain`, ứng dụng tự tạo database, các bảng còn thiếu và dữ liệu mẫu từ chính file SQL này. Vì vậy bước import Workbench là tùy chọn.

## Chạy server

Chạy main class:

```text
com.dituvippro.server.ServerMain
```

Khi kết nối thành công, console sẽ hiện:

```text
[DBConnection] Kết nối và khởi tạo CSDL thành công: localhost:3306/dituvippro
```
