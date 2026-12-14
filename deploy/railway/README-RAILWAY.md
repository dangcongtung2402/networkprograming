# Demo DiTuVippro trên Railway

Railway chạy server Java. MySQL lưu dữ liệu trong cùng project. Người tham gia mở client JavaFX trên máy của họ và kết nối qua địa chỉ TCP Railway cấp.

## 1. Tạo project và database

1. Đăng nhập [Railway](https://railway.com/). Chọn **Free** hoặc dùng khoản tín dụng Trial. Nếu Trial bị giới hạn mạng, Railway có bước [xác minh bằng GitHub](https://railway.com/verify).
2. Tạo project. Thêm database bằng **New → Database → MySQL**. Đặt tên service là `MySQL` để dùng trực tiếp cấu hình bên dưới.
3. Thêm một **Empty Service** tên `DiTuVippro` trong cùng project và environment. MySQL có thể giữ kết nối riêng trong project. TCP Proxy dành cho service `DiTuVippro`.

[Gói Free](https://docs.railway.com/pricing/free-plan) có hạn mức chung cho Java và MySQL. Khi hết hạn mức, dịch vụ dừng. Thử đăng nhập trước buổi trình bày để phát hiện giới hạn TCP hoặc thời gian khởi động lại sau khi ngủ.

## 2. Cấu hình server Java

Trong **DiTuVippro → Variables → RAW Editor**, dán cấu hình sau. Nếu tên service database khác `MySQL`, sửa tên trong các tham chiếu cho trùng.

```dotenv
PORT=5000
DB_HOST=${{MySQL.MYSQLHOST}}
DB_PORT=${{MySQL.MYSQLPORT}}
DB_NAME=${{MySQL.MYSQLDATABASE}}
DB_USER=${{MySQL.MYSQLUSER}}
DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}
DB_SEED_DEMO=false
```

Ứng dụng tự tạo bảng trong MySQL khi khởi động. Dùng nút **Đăng ký** trong JavaFX để tạo một tài khoản riêng cho mỗi người tham gia demo.

## 3. Đẩy thư mục đã giải nén

Trên máy có Node.js, mở PowerShell ngay trong thư mục chứa Dockerfile và JAR. Cài Railway CLI rồi chọn đúng project và environment đã tạo.

```powershell
npm install -g @railway/cli
railway login
railway link
railway up --service DiTuVippro
```

Railway dùng Dockerfile để chạy JAR. Trong log server, kiểm tra đã kết nối CSDL thành công và đang lắng nghe cổng `5000`.

## 4. Kết nối client

Trong **DiTuVippro → Settings → Networking → TCP Proxy**, nhập cổng nội bộ `5000`. Railway trả về một hostname và một cổng công khai. Điền hai giá trị đó vào màn hình đăng nhập JavaFX. Ví dụ nếu Railway cấp `example.proxy.rlwy.net:15140`, nhập host `example.proxy.rlwy.net` và cổng `15140`.

Demo trên TCP công khai nên dùng tài khoản thử và mật khẩu riêng cho đồ án. File ảnh và voice nằm trên ổ đĩa của service Java, vì vậy bản demo mặc định có thể mất các file đã tải lên sau khi redeploy.

Tài liệu Railway về [MySQL](https://docs.railway.com/databases/mysql), [biến tham chiếu](https://docs.railway.com/variables), [deploy thư mục](https://docs.railway.com/cli/deploying) và [TCP Proxy](https://docs.railway.com/networking/tcp-proxy).
