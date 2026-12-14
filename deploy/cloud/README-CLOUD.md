# Deploy DiTuVippro Server lên cloud

Gói này chỉ chạy **TCP Server Java**. Giao diện JavaFX vẫn chạy trên máy tính và kết nối tới host/cổng TCP công khai của cloud.

## 1. Chọn dịch vụ

- Runtime: **Java 17+**
- Database: **MariaDB** (hoặc MySQL)
- Startup command: `java -jar dituvippro-server.jar`
- Cổng ứng dụng: dùng giá trị cloud cấp qua biến `PORT`; nếu không có thì mặc định `5000`.

> Cloud phải hỗ trợ công khai **raw TCP socket**. Nếu nền tảng chỉ cấp URL HTTP/HTTPS thì JavaFX client sẽ không kết nối được, dù server vẫn khởi động.

## 2. Biến môi trường

Ưu tiên đặt các biến sau từ thông tin MariaDB mà cloud cung cấp:

```text
PORT=5000
DB_HOST=<host MariaDB>
DB_PORT=3306
DB_NAME=<tên database cloud cấp>
DB_USER=<tài khoản database>
DB_PASSWORD=<mật khẩu database>
SERVER_MAX_THREADS=100
```

Server cũng tự nhận các tên phổ biến như `MARIADB_HOST`, `MARIADB_PORT`, `MARIADB_DATABASE`, `MARIADB_USER`, `MARIADB_PASSWORD` và `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD`.

## 3. Cơ sở dữ liệu

Khi server chạy lần đầu, nó tự tạo 14 bảng và dữ liệu mẫu trong **database do cloud cấp**. Không cần import SQL thủ công.

Nếu muốn nhập bằng trang quản trị MariaDB, dùng file `dituvippro.sql`. Hãy chọn database do cloud cấp trước, rồi chỉ chạy phần tạo bảng nếu tài khoản không có quyền `CREATE DATABASE`.

## 4. Kết nối client

Trong màn hình đăng nhập JavaFX:

- Server host: hostname/IP TCP công khai của dịch vụ Java.
- Port: cổng TCP công khai mà cloud ánh xạ tới `PORT`.

Không nhập host MariaDB vào client. Client chỉ kết nối tới Java server.

## File trong ZIP

- `dituvippro-server.jar`: server chạy được, đã kèm thư viện.
- `dituvippro.sql`: schema và dữ liệu mẫu dự phòng.
- `start.sh`: lệnh chạy trên Linux cloud.
- `Procfile`: cấu hình cho nền tảng hiểu kiểu process worker.
- `.env.example`: mẫu biến môi trường, không chứa mật khẩu thật.
