# DTPRO Social · Java 21 và JavaFX 21

Xem [hướng dẫn chạy bản cập nhật, ảnh giao diện và kết quả kiểm thử](docs/DTPRO-PHASE-01.md). Trên Windows, mở `run-demo.bat` để dùng dữ liệu mẫu riêng. Khi chạy trên dữ liệu thật, cập nhật cả máy chủ và máy khách. Cần JDK 21, Maven và MySQL hoặc MariaDB.

Phần bên dưới lưu tài liệu của phiên bản DiTuVippro trước khi nâng cấp. Hướng dẫn Java 17 trong phần cũ đã được thay thế.

---

# ĐỒ ÁN LẬP TRÌNH MẠNG: MẠNG XÃ HỘI MINI DESKTOP JAVAFX
## PROJECT: `LTM-MXH-DiTuVippro`
**Mô hình Client/Server TCP Socket Đa Luồng trong Mạng LAN**

---

## 1. TỔNG QUAN KIẾN TRÚC HỆ THỐNG

Ứng dụng mạng xã hội desktop hiện đại được xây dựng hoàn toàn bằng **Java 17**, giao diện **JavaFX** (lấy cảm hứng từ Instagram + Messenger), kết nối qua giao thức hướng nối **TCP Socket** trong mạng cục bộ (LAN / Wi-Fi):

```
       MÁY B (JavaFX Client)                 MÁY C (JavaFX Client)
      (IP: 192.168.1.20)                    (IP: 192.168.1.30)
              │                                      │
              │ TCP Socket                           │ TCP Socket
              ▼                                      ▼
     ┌────────────────────────────────────────────────────────┐
     │           MÁY A: JAVA TCP SERVER (PORT 5000)           │
     │                   (IP: 192.168.1.10)                   │
     │                                                        │
     │  - ServerSocket lắng nghe port 5000                    │
     │  - ExecutorService Thread Pool quản lý ClientHandler   │
     │  - OnlineUserManager định tuyến Push Realtime Event     │
     │  - FileService quản lý file nhị phân server-data/      │
     └───────────────────────────┬────────────────────────────┘
                                 │ JDBC Pool (HikariCP)
                                 ▼
                     ┌───────────────────────┐
                     │     MySQL DATABASE    │
                     │     ("dituvippro")    │
                     └───────────────────────┘
```

> **Nguyên tắc bảo mật:**
> - JavaFX Client **tuyệt đối không kết nối trực tiếp** tới MySQL.
> - Mọi thao tác đọc ghi dữ liệu, upload file đều gửi qua gói tin JSON TCP tới Server.
> - Server luôn định danh `authenticatedUserId` của Socket, không bao giờ tin tưởng ID do client tự khai báo.
> - Mật khẩu được mã hóa an toàn bằng thuật toán **BCrypt** trước khi lưu vào CSDL.

---

## 2. YÊU CẦU MÔI TRƯỜNG & PHẦN MỀM

- **Java Development Kit (JDK):** Java 17 trở lên
- **Apache Maven:** 3.8.0 trở lên
- **Hệ quản trị CSDL:** MySQL Server 8.0 trở lên (hoặc XAMPP / MariaDB)
- **Mạng:** Các máy tính (Máy A, Máy B, Máy C) kết nối chung một mạng Wi-Fi hoặc switch LAN.

---

## 3. CÁC BƯỚC THIẾT LẬP CHI TIẾT

### Bước 1: Thiết lập Cơ Sở Dữ Liệu MySQL trên Máy A

1. Khởi động dịch vụ MySQL trên Máy A.
2. Mở MySQL Workbench hoặc terminal dòng lệnh và thực thi file script tạo database:
   ```bash
   mysql -u root -p < src/main/resources/database/dituvippro.sql
   ```
   *(Nếu dùng XAMPP / phpMyAdmin: Tạo CSDL `dituvippro` rồi chọn thẻ **Import** file `dituvippro.sql`)*.
3. Database `dituvippro` đã được tạo sẵn 14 bảng và 2 tài khoản mẫu:
   - **Tài khoản 1:** `DangCongTung` - Mật khẩu: `123456`
   - **Tài khoản 2:** `DangCongVac` - Mật khẩu: `123456`

### Bước 2: Kiểm tra Địa Chỉ IP LAN của Máy A

Trên Máy A (máy chạy Server), mở Terminal / CMD:
- **Trên Windows:**
  ```cmd
  ipconfig
  ```
  Tìm dòng `IPv4 Address` thuộc card mạng **Wireless LAN adapter Wi-Fi** hoặc **Ethernet** (ví dụ: `192.168.1.10`).
- **Trên Linux/macOS:**
  ```bash
  ip a   # hoặc: ifconfig
  ```

### Bước 3: Mở Cổng Firewall Port 5000 trên Máy A

Để các máy Client (Máy B, Máy C) có thể kết nối được tới Máy A qua cổng 5000:
- **Trên Windows:**
  1. Mở **Windows Defender Firewall with Advanced Security**.
  2. Chọn **Inbound Rules** -> **New Rule...**
  3. Chọn **Port** -> Chọn **TCP** -> Nhập cổng `5000`.
  4. Chọn **Allow the connection** -> Đặt tên rule là `DiTuVippro Server Port 5000` -> Nhấn **Finish**.
  *(Hoặc chạy lệnh CMD với quyền Administrator)*:
  ```cmd
  netsh advfirewall firewall add rule name="DiTuVippro Port 5000" dir=in action=allow protocol=TCP localport=5000
  ```
- **Trên Linux (Ubuntu):**
  ```bash
  sudo ufw allow 5000/tcp
  ```

### Bước 4: Cấu hình thông số Server

File cấu hình tự động sinh `server.properties` tại thư mục gốc:
```properties
server.port=5000
db.host=localhost
db.port=3306
db.name=dituvippro
db.user=root
db.password=
server.maxThreads=100
```
*(Thay đổi user/password MySQL nếu bạn có đặt mật khẩu cho tài khoản root)*.

---

## 4. HƯỚNG DẪN KHỞI CHẠY THỰC TẾ

### 1. Khởi chạy Server trên MÁY A:
- **Bằng script (Windows):** Nháy đúp vào `run-server.bat`
- **Bằng script (Linux/macOS):**
  ```bash
  chmod +x run-server.sh
  ./run-server.sh
  ```
- **Hoặc bằng lệnh Maven:**
  ```bash
  mvn clean compile exec:java -Dexec.mainClass="com.dituvippro.server.ServerMain"
  ```
Terminal sẽ hiển thị danh sách các IP LAN và thông báo lắng nghe trên cổng 5000.

### 2. Khởi chạy JavaFX Client trên MÁY B & MÁY C:
- **Bằng script (Windows):** Nháy đúp vào `run-client.bat`
- **Bằng script (Linux/macOS):**
  ```bash
  chmod +x run-client.sh
  ./run-client.sh
  ```
- **Hoặc bằng lệnh Maven:**
  ```bash
  mvn javafx:run
  ```

### 3. Đăng nhập và Kết nối:
- Trên màn hình Login của Máy B:
  - Nhập **Server IP**: `192.168.1.10` (IP thật của Máy A)
  - Nhập **Port**: `5000`
  - Nhấn nút **Kiểm tra kết nối** -> Sẽ hiện chấm xanh `● Server Online`
  - Đăng nhập: Username `DangCongVac`, Mật khẩu `123456`
- Trên màn hình Login của Máy C:
  - Nhập cùng IP và Port của Máy A.
  - Đăng nhập: Username `DangCongTung`, Mật khẩu `123456`

---

## 5. KỊCH BẢN KIỂM THỬ THỰC TẾ (29 BƯỚC)

1. **Đăng nhập 2 Client:** Máy B đăng nhập `DangCongVac`, Máy C đăng nhập `DangCongTung`.
2. **Kiểm tra Trạng thái Online:** Cả 2 máy đều hiển thị chấm tròn màu xanh lá cây `● Đang hoạt động`.
3. **Tìm kiếm:** Máy B vào **Bạn bè → Tìm bạn**, gõ "Tùng" -> hiển thị `Đặng Công Tùng (@DangCongTung)`.
4. **Gửi Lời Mời:** Máy B nhấn `+ Kết bạn`.
5. **Realtime Push:** Máy C lập tức nhận được Toast thông báo và badge đỏ ở tab Bạn bè.
6. **Chấp nhận Kết bạn:** Máy C vào tab **Bạn bè** -> **Lời mời nhận được** -> nhấn `Chấp nhận`.
7. **Đồng bộ Bạn bè:** Cả 2 bên hiển thị đối phương trong danh sách Bạn bè và mở khóa chức năng nhắn tin.
8. **Đăng bài Viết:** Máy B vào **Bảng tin**, gõ text và nhấn `📷 Chọn ảnh` -> nhấn `Đăng bài`.
9. **Nhận bài Feed:** Máy C nhấn Làm mới hoặc vào Bảng tin -> thấy bài viết mới nhất của Vác kèm ảnh.
10. **Thả Tim (Like):** Máy C nhấn `♡ Thích` -> chuyển thành `♥ Đã thích` và số like tăng lên.
11. **Realtime Notification Like:** Máy B nhận thông báo: *"Đặng Công Tùng đã thích bài viết của bạn"*.
12. **Bình Luận (Comment):** Máy C mở phần bình luận, viết "Tuyệt vời quá ông ơi!" -> nhấn `Gửi`.
13. **Realtime Notification Comment:** Máy B nhận thông báo kèm nội dung bình luận.
14. **Nhắn tin Realtime (Chat):** Máy B mở tab **Tin nhắn**, chọn Đặng Công Tùng, gửi: *"Alo ông Tùng ơi"*.
15. **Tin nhắn Realtime:** Máy C nhận tin nhắn tức thì dạng bong bóng xám bên trái màn hình.
16. **Gửi Ảnh qua Socket:** Máy B nhấn icon 📷 trong đoạn chat, chọn file ảnh -> Server nhận luồng bytes, lưu vào `server-data/chat/` -> Máy C xem và tải được ảnh.
17. **Gửi File Tài Liệu (PDF/DOCX):** Máy B gửi tệp `BaoCao.docx` -> Máy C nhấn `Tải xuống` -> FileChooser lưu file vào máy C an toàn.
18. **Tin nhắn Thoại (Voice):** Máy B gửi tin nhắn thoại -> Máy C thấy trình phát âm thanh với nút Play/Pause.
19. **Trạng thái Đã xem (Seen):** Khi Máy C mở đoạn chat, Máy B lập tức chuyển dấu tick từ `✓` thành `✓✓` (màu xanh dương).
20. **Tín hiệu Gọi thoại (Call Signaling):** Máy B nhấn `📞 Gọi thoại` -> Máy C bật modal: *"Đặng Công Vác đang gọi cho bạn..."*.
21. **Chấp nhận Cuộc gọi:** Máy C nhấn `Chấp nhận` -> Đồng hồ đếm thời gian bắt đầu chạy.
22. **Kết thúc Cuộc gọi:** Máy B nhấn `Kết thúc cuộc gọi` -> Modal đóng lại ở cả 2 máy.
23. **Đăng xuất (Logout):** Máy C nhấn `Đăng xuất` -> Máy B lập tức thấy trạng thái của Tùng chuyển sang `Ngoại tuyến`.
24. **Gửi tin nhắn khi Offline:** Máy B gửi tin nhắn cho Tùng khi Tùng đang Offline.
25. **Lưu trữ & Khôi phục khi Login lại:** Máy C đăng nhập lại -> Huy hiệu (Badge) hiển thị số tin nhắn chưa đọc!

---

## 6. CHI TIẾT GIAO THỨC TCP PACKET

### Trạng thái các luồng đã triển khai

- Ảnh bài viết được tải lên và tải về qua TCP; client không cần HTTP server phụ.
- Nút **Nhắn tin** từ danh sách bạn bè/khám phá mở đúng cuộc trò chuyện; cuộc trò chuyện mới được tạo khi gửi tin đầu tiên.
- Badge tin nhắn và thông báo lấy số chưa đọc từ server. Toast realtime được xếp hàng, chống lặp và không hiện khi người dùng đang ở đúng màn hình đích.
- Listener realtime của màn hình chat được gỡ khi chuyển trang để tránh xử lý một sự kiện nhiều lần.
- Cuộc gọi thoại truyền PCM 16 kHz mono qua TCP, có tắt/bật micro và loa; yêu cầu hai máy có thiết bị âm thanh hoạt động.
- Chat nhóm hỗ trợ tạo nhóm từ danh sách bạn bè và gửi text, ảnh, file, tin nhắn thoại realtime.

Mỗi gói tin được gửi trên đường truyền TCP dưới dạng chuỗi JSON UTF-8 kết thúc bằng ký tự ngắt dòng `\n`:

```json
{
  "type": "SEND_MESSAGE",
  "requestId": "f81d4fae-7dec-11d0-a765-00a0c91e6bf6",
  "success": true,
  "message": "OK",
  "data": {
    "conversationId": 1,
    "receiverId": 2,
    "type": "TEXT",
    "content": "Alo ông ơi!"
  },
  "timestamp": 1727318000000
}
```

Mọi dữ liệu nhị phân (Ảnh, File, Âm thanh) được đóng gói Base64 an toàn trong phần tử `data`, sau đó Server bóc tách và ghi file trực tiếp bằng luồng `FileOutputStream` xuống thư mục cục bộ của Server, bảo đảm cách ly hoàn toàn môi trường mạng LAN.
#   n e t w o r k p r o g r a m i n g  
 