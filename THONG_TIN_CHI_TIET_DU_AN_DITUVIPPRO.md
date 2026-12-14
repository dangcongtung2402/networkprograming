# TÀI LIỆU TOÀN DIỆN VỀ DỰ ÁN: LTM-MXH-DiTuVippro
## SỬ DỤNG GIAO THỨC TCP/UDP VÀ MÔ HÌNH CLIENT-SERVER ĐỂ XÂY DỰNG ỨNG DỤNG MẠNG XÃ HỘI CHIA SẺ HÌNH ẢNH, NHẮN TIN VÀ GỌI THOẠI TRỰC TUYẾN DITUVIPPRO
*(Tài liệu tổng hợp toàn bộ mã nguồn, kiến trúc, giao thức mạng, cơ sở dữ liệu và kịch bản hoạt động dùng để cấp dữ liệu cho AI viết báo cáo đồ án Lập trình mạng)*

---

## MỤC LỤC TÀI LIỆU
1. **THÔNG TIN CHUNG VỀ ĐỀ TÀI & HỌC PHẦN**
2. **BẢN CHẤT LẬP TRÌNH MẠNG & NGUYÊN LÝ KIẾN TRÚC HỆ THỐNG**
3. **CẤU TRÚC THƯ MỤC DỰ ÁN & PHÂN CHIA TRÁCH NHIỆM MÃ NGUỒN**
4. **THIẾT KẾ CƠ SỞ DỮ LIỆU CHI TIẾT (MYSQL SCHEMA - 14 BẢNG)**
5. **GIAO THỨC TRUYỀN THÔNG TẦNG ỨNG DỤNG (PACKET JSON SPECIFICATION)**
6. **CHI TIẾT CÁC MODULE VÀ LUỒNG XỬ LÝ NGHIỆP VỤ (BUSINESS LOGIC FLOWS)**
7. **CƠ CHẾ ĐÀM THOẠI THỜI GIAN THỰC (VOIP PCM AUDIO STREAMING & MIXER)**
8. **THUẬT TOÁN CỐT LÕI (CORE ALGORITHMS & THREADING MODEL)**
9. **KỊCH BẢN KIỂM THỬ THỰC TẾ TRÊN MẠNG LAN (3 MÁY) & KẾT QUẢ AUTOMATION TEST**
10. **HƯỚNG DẪN CÀI ĐẶT, CẤU HÌNH VÀ VẬN HÀNH TOÀN DIỆN**

---

## 1. THÔNG TIN CHUNG VỀ ĐỀ TÀI & HỌC PHẦN
- **Tên đề tài chính thức**: SỬ DỤNG GIAO THỨC TCP/UDP VÀ MÔ HÌNH CLIENT–SERVER ĐỂ XÂY DỰNG ỨNG DỤNG MẠNG XÃ HỘI CHIA SẺ HÌNH ẢNH, NHẮN TIN VÀ GỌI THOẠI TRỰC TUYẾN DITUVIPPRO.
- **Tên dự án trong mã nguồn (Project Name)**: `LTM-MXH-DiTuVippro`
- **Mã định danh Maven**: `groupId: com.dituvippro`, `artifactId: LTM-MXH-DiTuVippro`, `version: 1.0.0`
- **Học phần**: Lập trình mạng (Network Programming)
- **Đơn vị đào tạo**: Khoa Khoa học máy tính – Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn (VKU), Đại học Đà Nẵng.
- **Giảng viên hướng dẫn**: ThS. Nguyễn Thanh Cẩm
- **Nhóm sinh viên thực hiện**:
  1. **Đặng Công Tùng** – Mã SV: `24IT300` – Lớp: `24JIT`
  2. **Huỳnh Diệp** – Mã SV: `24IT039` – Lớp: `24SE1`
- **Ngăn xếp công nghệ (Technology Stack)**:
  - **Ngôn ngữ lập trình**: Java 17 LTS (Amazon Corretto / OpenJDK 17).
  - **Giao diện người dùng (Frontend)**: JavaFX 17 (FXML, Scene Builder, CSS tùy biến giao diện phẳng, thanh lịch lấy cảm hứng từ Instagram và Facebook Messenger).
  - **Giao thức & Mạng (Networking)**: Java Socket API thuần (`java.net.Socket`, `java.net.ServerSocket`), kết nối TCP Socket hai chiều (Full-Duplex) tại cổng mặc định `5000`.
  - **Đa luồng & Đồng thời (Concurrency)**: `ExecutorService` (Cached Thread Pool / Fixed Thread Pool), `ConcurrentHashMap` lưu trữ phiên, xử lý bất đồng bộ giao diện người dùng qua `Platform.runLater()`.
  - **Cơ sở dữ liệu (Database)**: MySQL Server 8.0, cấu hình UTF-8 (`utf8mb4_unicode_ci`), kết nối qua JDBC Driver `com.mysql:mysql-connector-j:8.3.0`.
  - **Quản lý kết nối CSDL**: `com.zaxxer:HikariCP:5.1.0` (Connection Pooling hiệu năng cao).
  - **Tuần tự hóa dữ liệu (Serialization)**: Google Gson `com.google.code.gson:gson:2.10.1`.
  - **Bảo mật & Mã hóa**: `org.mindrot:jbcrypt:0.4` (băm mật khẩu bằng thuật toán Blowfish với salt ngẫu nhiên).
  - **Icon & UI Icons**: `org.kordamp.ikonli:ikonli-javafx:12.3.1` và `ikonli-feather-pack`.
  - **Quản lý dự án & Build**: Apache Maven 3.8+.
  - **Kiểm thử tự động**: JUnit 5 Jupiter (`5.10.2`) và Maven Surefire Plugin (`3.2.5`) với 30 Test Suites và 73 Test Cases đạt 100%.

---

## 2. BẢN CHẤT LẬP TRÌNH MẠNG & NGUYÊN LÝ KIẾN TRÚC HỆ THỐNG

### 2.1. Công thức nền tảng của Lập trình mạng (Giáo trình Thầy Huỳnh Công Pháp - VKU)
Hệ thống DiTuVippro được phát triển dựa trên công thức cốt lõi:
$$\text{LTM} = \text{KTM} + \text{MH} + \text{NN}$$
- **KTM (Kiến thức mạng)**: Nắm vững bộ giao thức TCP/IP, địa chỉ IP (IPv4), số hiệu cổng (Port 5000), Socket End-point `(IP, Port)`, cơ chế bắt tay 3 bước của TCP (SYN -> SYN-ACK -> ACK), cơ chế giải phóng 4 bước (FIN -> ACK -> FIN -> ACK), kiểm soát luồng (Flow Control qua Sliding Window), kiểm soát tắc nghẽn (Congestion Control).
- **MH (Mô hình phân tán)**: Mô hình Khách - Chủ (Client - Server) kết hợp tô pô mạng hình sao (Star Topology) trong mạng cục bộ LAN.
- **NN (Ngôn ngữ lập trình)**: Sử dụng ngôn ngữ Java với Java Network API, Java I/O Streams (`BufferedReader`, `PrintWriter`), Java Sound API (`TargetDataLine`, `SourceDataLine`), Java Concurrency (`ExecutorService`, `Future`, `CountDownLatch`).

### 2.2. Kiến trúc mạng vật lý và logic: Star Topology trong mạng LAN
- **Tô pô hình sao (Star Topology)**:
  - Máy chủ Java TCP Server (Máy A - IP LAN: ví dụ `192.168.1.10`) đóng vai trò Nút trung tâm (Central Node), lắng nghe tại cổng `5000`.
  - Các máy trạm JavaFX Client (Máy B, Máy C...) kết nối điểm - điểm độc lập đến Máy chủ thông qua Switch mạng LAN hoặc Router Wi-Fi.
  - **Ưu điểm vượt trội**: Khả năng cách ly sự cố (Fault Isolation). Nếu một client bị đứt cáp, treo tiến trình hoặc ngắt kết nối đột ngột, Server tự động dọn phiên mà hoàn toàn không ảnh hưởng tới các kết nối của các client khác. Độ trễ truyền thông là hằng số $O(1)$.
  - **Đối chiếu với Ring Topology (Hình vòng)**: Ring Topology truyền theo chuỗi tiếp sức (Token Ring), độ trễ tích lũy $O(N)$ và nếu một máy hỏng thì toàn bộ mạng bị gián đoạn, hoàn toàn không phù hợp cho ứng dụng tương tác thời gian thực.

```
       [MÁY B: Client 1] (IP: 192.168.1.20)
               │ (Kênh TCP Socket 1 - Full-Duplex)
               ▼
     ┌────────────────────────────────────────────────────────┐
     │         MÁY A: JAVA TCP SERVER (Port 5000)             │
     │                 (IP: 192.168.1.10)                     │
     │  - ServerSocket: lắng nghe và accept kết nối mới       │
     │  - ThreadPool (ExecutorService): điều phối ClientHandler│
     │  - OnlineUserManager: Map<UserId, ClientHandler>       │
     │  - FileService: lưu trữ nhị phân server-data/          │
     │  - DAOs + HikariCP Connection Pool: truy vấn MySQL     │
     └────────────────────────────────────────────────────────┘
               ▲
               │ (Kênh TCP Socket 2 - Full-Duplex)
       [MÁY C: Client 2] (IP: 192.168.1.30)
```

### 2.3. Nguyên tắc bảo mật kiến trúc (Security Principles)
1. **Client tuyệt đối không kết nối trực tiếp CSDL MySQL**: Mọi truy vấn CSDL, lưu trữ thông tin đều phải thông qua máy chủ Server bằng các gói tin nghiệp vụ đã được định nghĩa.
2. **Server-Side Identity Verification**: Khi Client gửi yêu cầu, Server không bao giờ tin tưởng `userId` do Client tự khai báo trong payload. Server luôn định danh bằng `authenticatedUserId` gắn chặt với phiên kết nối `Socket` của `ClientHandler` ngay sau khi đăng nhập thành công.
3. **Mã hóa mật khẩu an toàn**: Sử dụng thuật toán băm BCrypt với salt tự sinh, chống tấn công từ điển (Dictionary attack) và bảng cầu vồng (Rainbow table).

### 2.4. Bản chất dòng byte TCP & Kỹ thuật Framing (Newline Delimited JSON Framing)
- **Vấn đề cốt lõi của TCP**: TCP là giao thức hướng luồng byte liên tục (Stream-oriented), không duy trì ranh giới thông điệp logic (No Message Boundary). Do đó xảy ra 2 hiện tượng kinh điển:
  1. **Hiện tượng dính gói (Sticky Packets / Packet Coalescing)**: Thuật toán Nagle gom nhiều gói nhỏ gửi liên tiếp thành một gói TCP lớn.
  2. **Hiện tượng phân mảnh gói (Packet Fragmentation)**: Thông điệp lớn (chứa ảnh hoặc tệp) bị tách thành nhiều gói IP nhỏ do giới hạn MTU (1500 bytes) và MSS (1460 bytes).
- **Giải pháp Framing của DiTuVippro**:
  - Quy ước mỗi gói tin `Packet` logic sau khi tuần tự hóa thành chuỗi JSON UTF-8 sẽ được kết thúc bằng đúng một ký tự ngắt dòng chuẩn: `\n` (ASCII `0x0A`).
  - Bên gửi sử dụng: `PrintWriter.println(jsonString)` kết hợp phương thức `flush()` để đẩy ngay dữ liệu ra luồng mạng. Nếu bên trong nội dung văn bản có ký tự xuống dòng, Gson sẽ tự động chuyển thành ký tự thoát (escape sequence: `\n`), do đó ký tự `\n` thực tế ở cuối dòng là duy nhất và đóng vai trò ranh giới tuyệt đối.
  - Bên nhận sử dụng: `BufferedReader.readLine()`. Phương thức này sẽ đọc liên tục trên luồng byte cho đến khi bắt gặp `\n`, đảm bảo tái tạo chính xác 100% nguyên vẹn từng bản tin JSON mà không bao giờ bị dính gói hay phân mảnh.

### 2.5. Cơ chế bất đồng bộ Request-Response Matching qua `requestId`
- Trên một kết nối TCP Socket song công toàn phần (Full-Duplex), một socket đồng thời phải làm 2 nhiệm vụ:
  1. Nhận phản hồi cho các yêu cầu mà Client vừa gửi đi (đồng bộ theo luồng người dùng).
  2. Tiếp nhận các sự kiện đẩy chủ động (Realtime Server Push Events) do Server phát tới bất kỳ lúc nào (tin nhắn mới từ người khác, lời mời kết bạn, thông báo like, cuộc gọi đến).
- **Giải pháp**:
  - Mỗi khi Client gửi Request, nó tự sinh một `requestId` duy nhất (chuỗi UUID: `UUID.randomUUID().toString()`) và tạo một đối tượng chờ `CompletableFuture<Packet>` lưu vào bảng băm `ConcurrentHashMap<String, CompletableFuture<Packet>> responseFutures`.
  - Luồng nền đọc socket (`NetworkClient` background listener thread) liên tục chạy `readLine()`. Khi nhận được một gói tin:
    - Nếu gói tin có `requestId` nằm trong bảng `responseFutures`: Hoàn tất đối tượng chờ `future.complete(packet)`. Luồng gọi hàm nhận được kết quả ngay lập tức.
    - Nếu gói tin không có `requestId` hoặc không khớp (là sự kiện đẩy thời gian thực như `NEW_MESSAGE`, `CALL_INCOMING`): Gói tin được chuyển cho `ClientEventDispatcher` để phát tán tới các bộ lắng nghe sự kiện (EventListeners) của giao diện JavaFX.

---

## 3. CẤU TRÚC THƯ MỤC DỰ ÁN & PHÂN CHIA TRÁCH NHIỆM MÃ NGUỒN

### 3.1. Cấu trúc cây thư mục (Project Tree)
```
E:\LTMDITU
├── pom.xml                                   # Cấu hình Maven build, dependencies, plugins
├── server.properties                         # Cấu hình IP, Port, CSDL của Server
├── README.md                                 # Hướng dẫn chi tiết triển khai & kịch bản 25 bước
├── run-server.bat / run-client.bat           # File kịch bản khởi chạy nhanh trên Windows
├── run-server.sh / run-client.sh             # File kịch bản khởi chạy trên Linux/macOS
├── server-data/                              # Thư mục lưu trữ tệp nhị phân trên Server
│   ├── avatars/                              # Ảnh đại diện người dùng
│   ├── posts/                                # Ảnh đính kèm bài viết bảng tin
│   └── chat/                                 # Tệp và ảnh đính kèm trong tin nhắn
├── src/main/resources/
│   ├── database/
│   │   └── dituvippro.sql                    # Script khởi tạo 14 bảng CSDL MySQL và seed data
│   ├── fxml/                                 # Các giao diện đồ họa JavaFX FXML
│   │   ├── login.fxml                        # Màn hình cấu hình IP, Port & Đăng nhập
│   │   ├── register.fxml                     # Màn hình đăng ký tài khoản
│   │   ├── main.fxml                         # Khung giao diện chính (Sidebar, Content area)
│   │   ├── feed.fxml                         # Bảng tin chia sẻ hình ảnh, like, comment
│   │   ├── chat.fxml                         # Nhắn tin cá nhân, nhóm, gửi ảnh, file, voice
│   │   ├── friends.fxml                      # Tìm bạn, danh sách bạn bè, lời mời kết bạn
│   │   ├── notifications.fxml                # Trung tâm thông báo hệ thống và tương tác
│   │   ├── profile.fxml                      # Trang cá nhân, đổi avatar, sửa bio
│   │   ├── call.fxml                         # Modal đàm thoại VoIP 1-1
│   │   └── group-call.fxml                   # Modal đàm thoại nhóm (Group Audio Call)
│   └── css/                                  # Stylesheet CSS hiện đại, màu sắc trực quan
└── src/main/java/com/dituvippro/
    ├── audio/                                # Module xử lý âm thanh PCM và trộn âm nhóm
    ├── client/                               # Module mạng phía máy trạm JavaFX
    ├── component/                            # Các Custom UI Component tái sử dụng
    ├── controller/                           # Các Controller điều khiển giao diện FXML
    ├── database/                             # Tầng truy xuất CSDL (DAO) & HikariCP
    ├── model/                                # Các đối tượng dữ liệu (POJO Entity)
    ├── protocol/                             # Giao thức mạng Packet & PacketType
    ├── server/                               # Module máy chủ ServerSocket đa luồng
    ├── service/                              # Tầng nghiệp vụ xử lý logic bài toán
    └── util/                                 # Các lớp tiện ích (FileUtils, ImageUtils, PasswordUtils...)
```

### 3.2. Phân chia trách nhiệm các package chính

#### A. Package `com.dituvippro.server` (Máy chủ TCP)
1. `ServerMain`: Điểm vào (Entry point) của Server; nạp cấu hình `server.properties`, kích hoạt `DatabaseSchemaInitializer`, khởi tạo thư mục `server-data/`, và chạy `ServerManager`.
2. `ServerManager`: Khởi tạo `ServerSocket(port, backlog)`, quản lý nhóm luồng `ExecutorService threadPool` (mặc định 100 luồng); chạy vòng lặp vô tận `accept()` đón nhận client và bàn giao cho `ClientHandler`.
3. `ClientHandler`: Lớp implements `Runnable`, chạy trên một luồng riêng phục vụ một Socket Client. Chịu trách nhiệm:
   - Giữ luồng nhập xuất `BufferedReader reader`, `PrintWriter writer`.
   - Vòng lặp `while ((line = reader.readLine()) != null)` nhận gói tin.
   - Bóc tách gói tin JSON thành `Packet`, định tuyến tới Service tương ứng.
   - Quản lý định danh `authenticatedUserId` của phiên.
   - Khi socket đóng: Tự động gọi `OnlineUserManager.removeUser()`, thông báo broadcast `USER_OFFLINE`, và giải phóng tài nguyên.
4. `OnlineUserManager`: Lớp quản lý phiên trực tuyến tập trung. Sử dụng `ConcurrentHashMap<Long, ClientHandler> onlineUsers`. Cung cấp phương thức `pushToUser(userId, packet)`, `broadcast(packet)`, `isUserOnline(userId)`.
5. `GroupCallPacketRouter`: Điều phối gói tin báo hiệu và âm thanh cho các cuộc gọi thoại nhóm.
6. `ServerConfig`: Đọc và lưu các tham số máy chủ (`db.host`, `db.port`, `db.user`, `db.password`, `db.name`, `server.port`, `server.maxThreads`).

#### B. Package `com.dituvippro.client` (Máy trạm JavaFX)
1. `ClientApplication` & `Launcher`: Khởi chạy ứng dụng JavaFX, tải màn hình đăng nhập đầu tiên.
2. `NetworkClient`: Trái tim mạng của Client; quản lý kết nối `Socket`, luồng gửi dữ liệu đồng bộ `sendRequest(packet)` trả về `CompletableFuture<Packet>`, luồng nền lắng nghe liên tục `readLoop()` và chuyển giao sự kiện cho `ClientEventDispatcher`.
3. `ClientSession`: Lưu trữ thông tin phiên làm việc hiện tại của người dùng đã đăng nhập (User profile, Token, IP máy chủ kết nối).
4. `ClientEventDispatcher`: Quản lý danh sách các Listener đăng ký nhận sự kiện mạng theo từng loại `PacketType` (tin nhắn mới, thông báo, bạn bè, trạng thái online, cuộc gọi...).
5. `MediaDownloadClient`: Tải dữ liệu ảnh/tệp qua kết nối TCP riêng biệt để tránh nghẽn kênh điều khiển chính.

#### C. Package `com.dituvippro.protocol` (Giao thức mạng)
1. `Packet`: Lớp mô hình hóa gói tin mạng gồm các trường:
   - `type`: Thuộc enum `PacketType` (xác định hành vi/loại thông điệp).
   - `requestId`: Chuỗi UUID định danh yêu cầu để ghép cặp phản hồi.
   - `success`: Boolean (true: thành công, false: thất bại).
   - `message`: Chuỗi thông báo trạng thái hoặc mã lỗi (`OK`, `INVALID_CREDENTIALS`...).
   - `data`: Đối tượng `JsonElement` chứa dữ liệu chi tiết của payload.
   - `timestamp`: Dấu thời gian Unix millisecond.
2. `PacketType`: Liệt kê hơn 50 hành vi mạng được hỗ trợ.

#### D. Package `com.dituvippro.audio` (Xử lý âm thanh & VoIP)
1. `AudioFormats`: Định nghĩa chuẩn âm thanh dùng chung: Linear PCM 16-bit, tần số lấy mẫu 16,000 Hz (16 kHz), 1 kênh Mono, Signed, Little-Endian (kích thước khung mặc định 640 bytes = 20ms audio).
2. `AudioCallEngine`: Động cơ gọi thoại trực tiếp 1-1. Thu âm từ Micro (`TargetDataLine`), đóng gói Base64 gửi `CALL_AUDIO_FRAME` qua Socket TCP; bên nhận giải mã Base64 và phát ra loa (`SourceDataLine`).
3. `GroupAudioCallEngine`: Động cơ gọi thoại nhóm.
4. `GroupPcmMixer`: Thuật toán trộn nhiều luồng âm thanh PCM từ các thành viên khác nhau trong phòng gọi thành một luồng âm thanh duy nhất để phát ra loa (tránh méo tiếng / clipping).
5. `VoiceRecorder`: Thu âm tin nhắn thoại và lưu thành tệp âm thanh gửi qua chat.

#### E. Package `com.dituvippro.database` (Tầng dữ liệu - DAO)
Bao gồm các lớp DAO thực thi các câu lệnh SQL an toàn (PreparedStatement): `UserDAO`, `FriendDAO`, `PostDAO`, `CommentDAO`, `MessageDAO`, `NotificationDAO`, `CallDAO`, `FileDAO`. Mọi kết nối đều được cấp phát từ `DBConnection` sử dụng `HikariDataSource`.

---

## 4. THIẾT KẾ CƠ SỞ DỮ LIỆU CHI TIẾT (MYSQL SCHEMA - 14 BẢNG)

Cơ sở dữ liệu `dituvippro` bao gồm 14 bảng quan hệ được thiết kế chuẩn hóa:

| STT | Tên bảng (Table) | Chức năng nghiệp vụ chính | Khóa chính & Khóa ngoại then chốt |
|---|---|---|---|
| 1 | `users` | Lưu trữ tài khoản, mật khẩu băm BCrypt, họ tên, bio, avatar, vai trò và trạng thái online. | PK: `id`. Unique: `username`. |
| 2 | `files` | Quản lý siêu dữ liệu các tệp tin/ảnh upload qua TCP (tên gốc, tên lưu trữ, đường dẫn, dung lượng, mime_type). | PK: `id`. FK: `uploader_id` -> `users(id)`. |
| 3 | `friend_requests` | Quản lý lời mời kết bạn giữa 2 người dùng (`PENDING`, `ACCEPTED`, `REJECTED`). | PK: `id`. Unique: `(sender_id, receiver_id)`. FK -> `users(id)`. |
| 4 | `friendships` | Lưu trữ quan hệ bạn bè 2 chiều chính thức (`FRIENDS`, `BLOCKED`). | PK: `id`. Unique: `(user1_id, user2_id)`. FK -> `users(id)`. |
| 5 | `posts` | Lưu bài viết bảng tin kèm đường dẫn ảnh hoặc nội dung mô tả. | PK: `id`. FK: `user_id` -> `users(id)`. |
| 6 | `post_likes` | Lưu trữ tương tác thích (like) bài viết, chống like trùng lặp. | PK: `id`. Unique: `(post_id, user_id)`. FK -> `posts`, `users`. |
| 7 | `comments` | Lưu trữ bình luận bài viết của bạn bè theo thời gian. | PK: `id`. FK: `post_id` -> `posts`, `user_id` -> `users`. |
| 8 | `conversations` | Lưu thông tin cuộc trò chuyện: loại hội thoại (`DIRECT` - cá nhân hoặc `GROUP` - nhóm), tên nhóm. | PK: `id`. Lưu `last_message_id`. |
| 9 | `conversation_members` | Lưu thành viên tham gia hội thoại và vai trò (`OWNER` - trưởng nhóm, `MEMBER`). | PK: `id`. Unique: `(conversation_id, user_id)`. FK -> `conversations`, `users`. |
| 10 | `messages` | Lưu chi tiết từng tin nhắn: loại tin (`TEXT`, `IMAGE`, `FILE`, `VOICE`), nội dung, liên kết tệp `file_id`. | PK: `id`. FK: `conversation_id`, `sender_id`, `file_id`. |
| 11 | `conversation_reads` | Theo dõi `last_read_message_id` của từng người dùng trong hội thoại để tính badge tin chưa đọc và hiển thị tick xanh Seen. | PK: `(conversation_id, user_id)`. FK -> `conversations`, `users`. |
| 12 | `notifications` | Trung tâm thông báo tương tác (`FRIEND_REQUEST`, `POST_LIKE`, `POST_COMMENT`, `NEW_MESSAGE`, `MISSED_CALL`...). | PK: `id`. FK: `user_id`, `sender_id`. |
| 13 | `calls` | Lưu lịch sử cuộc gọi thoại (`CALLING`, `CONNECTED`, `REJECTED`, `MISSED`, `ENDED`), thời lượng cuộc gọi. | PK: `id`. FK: `caller_id`, `receiver_id`. |
| 14 | `system_logs` | Ghi log hệ thống máy chủ phục vụ kiểm tra và bảo mật mạng (sự kiện, IP, thời gian). | PK: `id`. |

---

## 5. GIAO THỨC TRUYỀN THÔNG TẦNG ỨNG DỤNG (PACKET JSON SPECIFICATION)

### 5.1. Cấu trúc chuẩn của một gói tin (JSON Packet Format)
Mỗi thông điệp trao đổi qua Socket có cấu trúc:
```json
{
  "type": "TÊN_LOẠI_GÓI_TIN",
  "requestId": "chuỗi-uuid-duy-nhất",
  "success": true,
  "message": "Thông điệp phản hồi hoặc mã lỗi",
  "data": { ... payload dữ liệu cụ thể ... },
  "timestamp": 1727318000000
}
```

### 5.2. Danh sách toàn bộ các loại PacketType (theo nhóm chức năng)
1. **Xác thực (Authentication)**:
   - `REGISTER`: Đăng ký tài khoản mới.
   - `LOGIN`: Đăng nhập hệ thống.
   - `LOGIN_SUCCESS`: Server báo đăng nhập thành công.
   - `LOGIN_FAILED`: Server báo đăng nhập thất bại.
   - `LOGOUT`: Đăng xuất khỏi hệ thống.
2. **Hồ sơ cá nhân & Tìm kiếm**:
   - `SEARCH_USERS`: Tìm kiếm người dùng theo username/họ tên.
   - `GET_PROFILE`: Lấy thông tin trang cá nhân.
   - `UPDATE_PROFILE`: Cập nhật bio, họ tên, avatar.
   - `GET_AVATAR_IMAGE`: Tải ảnh đại diện qua TCP.
3. **Quan hệ bạn bè (Friend System)**:
   - `SEND_FRIEND_REQUEST`: Gửi lời mời kết bạn.
   - `GET_FRIEND_REQUESTS`: Lấy danh sách lời mời nhận được.
   - `GET_SENT_FRIEND_REQUESTS`: Lấy danh sách lời mời đã gửi.
   - `ACCEPT_FRIEND_REQUEST`: Chấp nhận kết bạn.
   - `REJECT_FRIEND_REQUEST`: Từ chối kết bạn.
   - `REMOVE_FRIEND`: Hủy kết bạn.
   - `GET_FRIENDS`: Lấy danh sách bạn bè hiện tại.
   - `FRIEND_REQUEST_RECEIVED` *(Realtime Push)*: Server đẩy thông báo tới người nhận khi có lời mời mới.
   - `FRIEND_ACCEPTED` *(Realtime Push)*: Server đẩy thông báo tới người gửi khi lời mời được chấp nhận.
4. **Bảng tin & Tương tác (Post & Feed)**:
   - `GET_FEED`: Tải danh sách bài viết từ bạn bè và chính mình.
   - `CREATE_POST`: Đăng bài viết mới (kèm ảnh Base64).
   - `DELETE_POST`: Xóa bài viết của mình.
   - `LIKE_POST`: Thích bài viết.
   - `UNLIKE_POST`: Bỏ thích bài viết.
   - `GET_POST_IMAGE`: Tải dữ liệu ảnh của bài viết qua TCP.
   - `GET_COMMENTS`: Lấy danh sách bình luận của bài viết.
   - `ADD_COMMENT`: Gửi bình luận vào bài viết.
   - `DELETE_COMMENT`: Xóa bình luận.
5. **Nhắn tin trò chuyện (Chat & Messaging)**:
   - `GET_CONVERSATIONS`: Lấy danh sách các cuộc hội thoại (1-1 và nhóm).
   - `GET_MESSAGES`: Lấy lịch sử tin nhắn trong một hội thoại.
   - `SEND_MESSAGE`: Gửi tin nhắn mới (văn bản, ảnh, file, voice).
   - `NEW_MESSAGE` *(Realtime Push)*: Server chuyển tiếp tin nhắn tức thì tới các thành viên đang online.
   - `MESSAGE_SEEN` *(Realtime Push)*: Báo cho bên gửi biết người nhận đã đọc tin (chuyển tick xanh).
   - `CREATE_GROUP_CONVERSATION`: Tạo nhóm chat mới.
   - `ADD_GROUP_MEMBER`: Thêm thành viên vào nhóm chat.
   - `GET_GROUP_MEMBERS`: Xem danh sách thành viên nhóm.
   - `REMOVE_GROUP_MEMBER`: Chủ nhóm xóa thành viên hoặc thành viên rời nhóm.
   - `GROUP_MEMBER_REMOVED` *(Realtime Push)*: Báo cho thành viên bị xóa biết họ không còn trong nhóm.
   - `CONVERSATION_UPDATED`: Cập nhật trạng thái hội thoại.
6. **Truyền tệp & Dữ liệu nhị phân (File & Media Transfer)**:
   - `UPLOAD_FILE`: Gửi tệp nhị phân mã hóa Base64 lên Server.
   - `DOWNLOAD_FILE`: Tải tệp từ Server về Client qua TCP.
7. **Thông báo (Notifications)**:
   - `GET_NOTIFICATIONS`: Lấy danh sách thông báo.
   - `GET_UNREAD_COUNTS`: Lấy số lượng tin nhắn và thông báo chưa đọc.
   - `NEW_NOTIFICATION` *(Realtime Push)*: Đẩy thông báo tương tác tức thời.
   - `MARK_NOTIFICATION_READ`: Đánh dấu đã đọc một thông báo.
   - `MARK_ALL_NOTIFICATIONS_READ`: Đánh dấu đã đọc tất cả.
8. **Trạng thái trực tuyến (User Presence)**:
   - `USER_ONLINE` *(Broadcast Push)*: Server báo cho bạn bè biết một người vừa đăng nhập.
   - `USER_OFFLINE` *(Broadcast Push)*: Server báo cho bạn bè biết một người vừa ngắt kết nối/đăng xuất.
9. **Báo hiệu cuộc gọi thoại 1-1 (VoIP Call Signaling)**:
   - `CALL_REQUEST`: Người gọi khởi tạo cuộc gọi.
   - `CALL_INCOMING` *(Realtime Push)*: Server rung chuông bên máy người nhận.
   - `CALL_ACCEPT`: Người nhận bấm nghe.
   - `CALL_REJECT`: Người nhận từ chối cuộc gọi.
   - `CALL_END`: Một trong 2 bên dập máy kết thúc cuộc gọi.
   - `CALL_MISSED`: Cuộc gọi nhỡ do timeout hoặc không bắt máy.
   - `CALL_AUDIO_FRAME`: Gói tin truyền khung âm thanh PCM 16kHz đóng gói Base64.
10. **Báo hiệu cuộc gọi nhóm (Group Call Signaling)**:
    - `GROUP_CALL_START`: Khởi tạo cuộc gọi trong nhóm chat.
    - `GROUP_CALL_INCOMING`: Rung chuông các thành viên khác trong nhóm.
    - `GROUP_CALL_JOIN`: Tham gia vào cuộc gọi nhóm.
    - `GROUP_CALL_LEAVE`: Rời khỏi cuộc gọi nhóm.
    - `GROUP_CALL_STATE`: Đồng bộ danh sách những người đang trong phòng gọi.
    - `GROUP_CALL_ENDED`: Cuộc gọi nhóm kết thúc khi tất cả rời phòng.
    - `GROUP_CALL_AUDIO_FRAME`: Khung âm thanh gửi trong cuộc gọi nhóm (Server tiếp sức hoặc trộn âm).
11. **Giữ kết nối (Heartbeat)**:
    - `PING`: Client gửi kiểm tra kết nối định kỳ.
    - `PONG`: Server phản hồi xác nhận tiến trình vẫn sống.

---

## 6. CHI TIẾT CÁC MODULE VÀ LUỒNG XỬ LÝ NGHIỆP VỤ

### 6.1. Luồng Xác thực (Đăng ký & Đăng nhập)
1. **Đăng ký (Register)**:
   - Client gửi Packet `REGISTER` kèm username, password thuần, họ tên.
   - Server tiếp nhận trong `AuthService`: Kiểm tra username không chứa ký tự đặc biệt, độ dài tối thiểu, kiểm tra trùng lặp trong CSDL (`UserDAO.isUsernameExists`).
   - Sử dụng `PasswordUtils.hashPassword(password)` để tạo mã băm BCrypt.
   - Lưu người dùng mới vào bảng `users`. Trả về `Packet` thành công.
2. **Đăng nhập (Login)**:
   - Client gửi Packet `LOGIN` kèm username và password.
   - Server lấy thông tin người dùng từ `users`. Dùng `PasswordUtils.checkPassword(password, hash)` để so khớp.
   - Nếu đúng: Cập nhật trạng thái `status = 'ONLINE'`, `last_seen = NOW()`.
   - Gắn kết `authenticatedUserId` vào đối tượng `ClientHandler` hiện tại.
   - Đưa phiên vào `OnlineUserManager.addUser(userId, clientHandler)`.
   - Trả về Packet `LOGIN_SUCCESS` chứa thông tin user và profile.
   - Server chủ động phát sự kiện `USER_ONLINE` tới tất cả bạn bè đang trực tuyến của tài khoản này.

### 6.2. Luồng Bảng tin & Chia sẻ hình ảnh (Feed & Post)
1. **Đăng bài (Create Post)**:
   - Người dùng chọn ảnh (PNG, JPG) từ máy tính, nhập nội dung text.
   - Client đọc tệp ảnh thành mảng `byte[]`, mã hóa chuỗi `Base64`, đóng gói vào trường `data` của Packet `CREATE_POST`.
   - Server tiếp nhận: Kiểm tra kích thước không vượt quá giới hạn (mặc định 10MB). Giải mã Base64 thành mảng byte.
   - Sinh tên tệp duy nhất (dùng timestamp + UUID ngẫu nhiên để chống trùng tên), ghi tệp xuống đĩa cứng máy chủ tại thư mục `server-data/posts/<filename>`.
   - Lưu bài viết vào bảng `posts` trong MySQL với `image_path = <filename>`.
   - Phản hồi `Packet` tạo bài viết thành công.
2. **Tải bảng tin (Get Feed)**:
   - Client gửi Packet `GET_FEED`.
   - Server truy vấn danh sách bài viết từ chính tác giả và các tài khoản có quan hệ `FRIENDS` trong bảng `friendships`, sắp xếp theo thời gian mới nhất `created_at DESC`.
   - Dữ liệu bài viết trả về kèm theo số lượt like, số comment, trạng thái người dùng hiện tại đã like bài viết đó hay chưa (`isLiked`).
   - Client khi hiển thị danh sách bài viết sẽ gọi Packet `GET_POST_IMAGE` kèm `postId` để tải dữ liệu ảnh về bộ đệm và render mượt mà lên thẻ `PostCard`.

### 6.3. Luồng Nhắn tin thời gian thực & Quản lý hội thoại (Chat System)
1. **Mô hình Hội thoại (Conversations)**:
   - Hệ thống hỗ trợ 2 loại hội thoại trong bảng `conversations`: `DIRECT` (chat riêng 1-1) và `GROUP` (chat nhóm nhiều người).
   - Khi hai người dùng kết bạn, hội thoại `DIRECT` có thể chưa được tạo cho đến khi tin nhắn đầu tiên được gửi đi.
2. **Gửi tin nhắn (Send Message)**:
   - Client gửi Packet `SEND_MESSAGE` chứa `conversationId`, `receiverId` (nếu là chat 1-1 mới), `type` (`TEXT`, `IMAGE`, `FILE`, `VOICE`), `content`.
   - Nếu tin nhắn có đính kèm tệp/ảnh/voice: Dữ liệu nhị phân được đính kèm dạng Base64. Server lưu file vào thư mục `server-data/chat/`, tạo bản ghi trong bảng `files`, gán `file_id` vào tin nhắn trong bảng `messages`.
   - Server cập nhật `last_message_id` và `updated_at` của hội thoại.
   - **Định tuyến Realtime (Server Push)**:
     - Server lấy danh sách các thành viên trong hội thoại từ `conversation_members`.
     - Với mỗi thành viên: Kiểm tra xem thành viên đó có đang online trong `OnlineUserManager` hay không.
     - Nếu có: Lấy đối tượng `ClientHandler` của thành viên đó và gửi ngay lập tức Packet `NEW_MESSAGE` xuống Socket.
     - Client bên nhận bắt được sự kiện qua `ClientEventDispatcher`, cập nhật bong bóng chat `MessageBubble`, tăng huy hiệu số tin chưa đọc (Unread Badge) và phát âm thanh thông báo.
3. **Trạng thái Đã xem (Message Seen / Blue Ticks)**:
   - Khi người nhận đang mở đúng màn hình chat của cuộc trò chuyện đó (hoặc bấm vào xem), Client tự động gửi Packet `MESSAGE_SEEN` kèm `conversationId` và `lastMessageId`.
   - Server cập nhật bảng `conversation_reads` (`last_read_message_id = lastMessageId`).
   - Server phát sự kiện `MESSAGE_SEEN` ngược lại tới người gửi tin để giao diện bên gửi tự động chuyển icon tick xám `✓` thành tick đôi màu xanh `✓✓`.

### 6.4. Luồng Quản lý nhóm chat & Quyền chủ nhóm (Group Management)
- **Tạo nhóm chat**: Người dùng chọn danh sách bạn bè, đặt tên nhóm, gửi Packet `CREATE_GROUP_CONVERSATION`. Server tạo bản ghi `conversations` loại `GROUP`, thêm người tạo với vai trò `OWNER`, thêm các bạn bè được chọn với vai trò `MEMBER`.
- **Thêm thành viên**: Thành viên trong nhóm có thể mời thêm bạn bè của mình vào nhóm qua Packet `ADD_GROUP_MEMBER`.
- **Quyền hạn chủ nhóm (Kick Member)**: Chỉ thành viên có vai trò `OWNER` mới có quyền kích thành viên khác ra khỏi nhóm (Packet `REMOVE_GROUP_MEMBER`). Khi bị kích, Server xóa bản ghi trong `conversation_members` và đẩy sự kiện `GROUP_MEMBER_REMOVED` tới thành viên bị kích để đóng cửa sổ chat của nhóm đó.

---

## 7. CƠ CHẾ ĐÀM THOẠI THỜI GIAN THỰC (VOIP PCM AUDIO STREAMING & MIXER)

### 7.1. Định dạng âm thanh chuẩn hóa (Audio Format)
Được cấu hình trong lớp `com.dituvippro.audio.AudioFormats`:
- **Encoding**: Linear PCM (Pulse Code Modulation).
- **Sample Rate**: `16000.0 Hz` (16 kHz - băng thông giọng nói tối ưu cho truyền mạng độ trễ thấp).
- **Sample Size**: `16-bit` per sample.
- **Channels**: `1` (Mono).
- **Signed**: `true`.
- **Big Endian**: `false` (Little-Endian).
- **Frame Size**: 640 bytes (tương đương khoảng 20ms dữ liệu âm thanh trên mỗi khung truyền).

### 7.2. Luồng Báo hiệu cuộc gọi 1-1 (Direct Call Signaling)
1. **Khởi tạo**: Máy B nhấn biểu tượng Gọi thoại. Client B gửi Packet `CALL_REQUEST` chứa `receiverId`.
2. **Rung chuông**: Server kiểm tra xem User C có đang online không. Nếu đang rảnh: Tạo bản ghi cuộc gọi trong bảng `calls` với trạng thái `CALLING`, đẩy Packet `CALL_INCOMING` tới Socket của Máy C.
3. **Phản hồi**:
   - Nếu Máy C nhấn `Từ chối`: Client C gửi `CALL_REJECT`. Server cập nhật CSDL `REJECTED`, thông báo cho B đóng modal gọi.
   - Nếu Máy C nhấn `Chấp nhận`: Client C gửi `CALL_ACCEPT`. Server cập nhật trạng thái `CONNECTED`, thông báo `CALL_ACCEPT` cho cả 2 máy trạm, bắt đầu tính thời lượng cuộc gọi.
4. **Truyền luồng âm thanh (Audio Streaming)**:
   - Cả 2 máy kích hoạt `AudioCallEngine`.
   - Một luồng nền đọc liên tục từ Micro qua `TargetDataLine.read(buffer, 0, 640)`.
   - Khung âm thanh 640 bytes được mã hóa Base64 và đóng gói thành Packet `CALL_AUDIO_FRAME` gửi qua Socket TCP.
   - Server tiếp nhận và chuyển tiếp ngay lập tức khung âm thanh sang Socket của bên đối thoại.
   - Bên nhận nhận được Packet `CALL_AUDIO_FRAME`, giải mã Base64 thành byte[] và ghi trực tiếp vào `SourceDataLine.write()` để phát ra loa.
5. **Dập máy**: Khi một bên bấm `Kết thúc cuộc gọi`, gửi Packet `CALL_END`. Cả 2 bên dừng luồng thu/phát âm thanh, đóng Line và tính thời gian đàm thoại lưu vào CSDL.

### 7.3. Cuộc gọi thoại nhóm & Bộ trộn âm (Group Voice Call & Pcm Mixer)
- Khi nhiều thành viên cùng tham gia vào một cuộc gọi nhóm (`GROUP_CALL_JOIN`), nhiều người có thể nói cùng lúc.
- Lớp `GroupPcmMixer` thực hiện thuật toán trộn nhiều mẫu âm thanh 16-bit Linear PCM từ nhiều nguồn khác nhau thành một tín hiệu duy nhất:
  - Chuyển đổi từng mẫu 2-byte little-endian thành giá trị số nguyên 16-bit có dấu `short`.
  - Cộng tổng các mẫu âm thanh từ các nguồn nói.
  - Sử dụng giải thuật nén động (Hard Limiting / Soft Clipping) để giới hạn giá trị trong khoảng $[-32768, 32767]$, chống hiện tượng méo tiếng và vỡ âm (audio distortion).
  - Chuyển ngược lại thành mảng byte để phát ra thiết bị loa của các thành viên trong nhóm.

---

## 8. THUẬT TOÁN CỐT LÕI (CORE ALGORITHMS & THREADING MODEL)

### 8.1. Thuật toán xây dựng chương trình Server (6 bước chuẩn theo Giáo trình Thầy Huỳnh Công Pháp)
1. **Bước 1 - Khởi tạo ServerSocket**: Tạo đối tượng `ServerSocket` và gắn kết với cổng xác định:
   ```java
   ServerSocket serverSocket = new ServerSocket(port, 50);
   ```
2. **Bước 2 - Lắng nghe kết nối**: Chờ và tiếp nhận kết nối từ Client bằng phương thức chặn `accept()`:
   ```java
   Socket clientSocket = serverSocket.accept();
   ```
3. **Bước 3 - Lấy các luồng I/O**: Thiết lập bộ đệm nhập xuất dòng văn bản UTF-8:
   ```java
   BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
   PrintWriter writer = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8), true);
   ```
4. **Bước 4 - Xử lý đa luồng (Thread Pool Hand-off)**: Bàn giao socket cho một `ClientHandler` trong nhóm luồng `ExecutorService`:
   ```java
   threadPool.execute(new ClientHandler(clientSocket, this));
   ```
5. **Bước 5 - Trao đổi thông điệp & Điều phối sự kiện**: Trong `ClientHandler.run()`, liên tục đọc gói tin bằng `reader.readLine()`, xử lý logic nghiệp vụ, truy vấn MySQL qua DAO, phản hồi cho Client hoặc đẩy sự kiện qua `OnlineUserManager`.
6. **Bước 6 - Đóng kết nối & Giải phóng tài nguyên**: Khi ngắt kết nối (hoặc `readLine() == null`), khối `finally` đóng luồng I/O, đóng socket và gỡ người dùng khỏi danh sách trực tuyến:
   ```java
   clientSocket.close();
   ```

### 8.2. Thuật toán xây dựng chương trình Client (4 bước chuẩn theo Giáo trình Thầy Huỳnh Công Pháp)
1. **Bước 1 - Mở kết nối Socket**: Kết nối tới địa chỉ IP và cổng của Server:
   ```java
   Socket socket = new Socket(serverIp, serverPort);
   ```
2. **Bước 2 - Thiết lập luồng I/O**: Tạo `BufferedReader` và `PrintWriter` UTF-8.
3. **Bước 3 - Giao tiếp hai chiều bất đồng bộ**:
   - Gửi yêu cầu qua `writer.println(packet.toJson())`.
   - Khởi chạy luồng nền `readLoop()` liên tục chờ đọc bản tin từ Server, phân phối cho các bộ xử lý giao diện JavaFX thông qua `Platform.runLater(() -> { ... })` để đảm bảo an toàn luồng (UI Thread-safety).
4. **Bước 4 - Đóng socket**: Đóng kết nối khi người dùng đăng xuất hoặc tắt cửa sổ:
   ```java
   socket.close();
   ```

---

## 9. KỊCH BẢN KIỂM THỬ THỰC TẾ TRÊN MẠNG LAN & KẾT QUẢ AUTOMATION TEST

### 9.1. Kịch bản kiểm thử tích hợp thực tế trên 3 máy tính trong mạng LAN
Môi trường:
- **Máy A (192.168.1.10)**: Chạy Server Java Socket + MySQL Server.
- **Máy B (192.168.1.20)**: Chạy Client 1 (Tài khoản: `DangCongVac`).
- **Máy C (192.168.1.30)**: Chạy Client 2 (Tài khoản: `DangCongTung`).

Quy trình 25 bước kiểm thử quan sát thành công 100%:
1. Cấu hình IP máy chủ và kết nối thành công từ 2 máy trạm.
2. Đăng ký tài khoản mới trên Máy B (`DangCongVac`).
3. Đăng nhập thành công trên Máy B.
4. Đăng nhập tài khoản trên Máy C (`DangCongTung`).
5. Máy B và Máy C tự động thấy trạng thái Online của nhau (chấm tròn xanh).
6. Máy B tìm kiếm tài khoản `DangCongTung` qua chức năng Search.
7. Máy B bấm Gửi lời mời kết bạn tới Tùng.
8. Máy C nhận Realtime Notification và Toast thông báo lời mời kết bạn ngay lập tức.
9. Máy C bấm Chấp nhận kết bạn -> Cả hai máy lập tức hiển thị đối phương trong danh sách Bạn bè.
10. Máy B đăng bài viết có ảnh chụp sơ đồ mạng (tệp 4MB) lên Bảng tin.
11. Máy C truy cập Bảng tin, thấy bài viết của Máy B và tải hiển thị trọn vẹn ảnh từ Server.
12. Máy C bấm Like bài viết -> Máy B nhận thông báo Realtime Like và số lượt like nhảy số tức thì.
13. Máy C viết bình luận "Sơ đồ mạng đẹp quá!" -> Máy B nhận thông báo Realtime Comment.
14. Máy B mở hội thoại chat riêng với Tùng, gửi tin nhắn văn bản "Alo ông ơi".
15. Máy C nhận tin nhắn tức thì dạng bong bóng chat.
16. Máy B gửi ảnh qua chat -> Server lưu vào `server-data/chat/` -> Máy C xem và tải được ảnh.
17. Máy B gửi file tài liệu Word/PDF -> Máy C bấm Tải xuống, lưu file an toàn vào ổ đĩa.
18. Máy B gửi tin nhắn thoại (Voice Message) -> Máy C nghe phát lại âm thanh chuẩn xác.
19. Trạng thái Đã xem (Seen): Khi Máy C xem tin nhắn, bên Máy B đổi tick xám thành tick đôi xanh.
20. Máy B bấm icon Gọi thoại -> Máy C rung chuông bật modal cuộc gọi đến.
21. Máy C bấm Trả lời -> Cả hai máy kích hoạt microphone và loa, đàm thoại thoại rõ ràng, mượt mà.
22. Máy B bấm Kết thúc cuộc gọi -> Modal đóng ở cả hai máy, thời gian gọi được ghi vào CSDL.
23. Tạo nhóm chat 3 người, gửi tin nhắn văn bản và tệp đa phương tiện tới mọi thành viên cùng lúc.
24. Chủ nhóm kick một thành viên ra khỏi nhóm -> Thành viên bị kick tự động mất quyền truy cập hội thoại.
25. Đăng xuất và Offline: Khi Máy C đăng xuất, Máy B thấy Tùng chuyển sang Offline. Máy B gửi tin nhắn cho Tùng; khi Tùng đăng nhập lại, tin nhắn và badge chưa đọc hiển thị đầy đủ, không thất thoát dữ liệu.

### 9.2. Kết quả kiểm thử tự động với Maven Surefire
- **Tổng số bộ kiểm thử (Test Suites)**: 30 lớp kiểm thử đơn vị và tích hợp.
- **Tổng số ca kiểm thử (Test Cases)**: 73 ca kiểm thử bao quát toàn bộ các module:
  - `AudioFormatsTest`, `GroupPcmMixerTest`: Kiểm thử chuẩn âm thanh và giải thuật trộn PCM.
  - `DatabaseSchemaInitializerTest`, `DBConnectionTest`: Kiểm thử khởi tạo CSDL và connection pool.
  - `RealtimePacketsTest`, `ChatMessageRequestsTest`: Kiểm thử đóng gói và bóc tách gói tin JSON.
  - `GroupCallRegistryTest`, `GroupCallPacketRouterTest`: Kiểm thử định tuyến cuộc gọi nhóm.
  - `GroupMemberRemovalPolicyTest`, `GroupMemberAdditionValidatorTest`: Kiểm thử phân quyền nhóm.
  - `ToastQueuePolicyTest`, `NotificationDisplayPolicyTest`: Kiểm thử chính sách thông báo UI.
- **Kết quả thực thi**: `Tests run: 73, Failures: 0, Errors: 0, Skipped: 0` (Đạt 100%).

---

## 10. HƯỚNG DẪN CÀI ĐẶT, CẤU HÌNH VÀ VẬN HÀNH TOÀN DIỆN

### 10.1. Yêu cầu môi trường
- Hệ điều hành: Windows 10/11, macOS hoặc Linux.
- JDK: Java 17 trở lên (đã cấu hình `JAVA_HOME` và thêm vào `PATH`).
- Apache Maven: 3.8+ (đã có lệnh `mvn`).
- MySQL Server: 8.0+ đang chạy dịch vụ tại cổng `3306`.
- Mạng: Các máy tính kết nối chung mạng LAN/Wi-Fi và mở cổng firewall `5000` trên máy chủ.

### 10.2. Các bước triển khai chi tiết
1. **Khởi tạo Cơ sở dữ liệu trên Máy chủ (Máy A)**:
   - Mở terminal tại thư mục dự án và chạy:
     ```bash
     mysql -u root -p < src/main/resources/database/dituvippro.sql
     ```
   - Script tự động tạo database `dituvippro` với 14 bảng và các tài khoản mẫu (`DangCongTung`, `DangCongVac`, `Admin` với mật khẩu mặc định: `123456`).
2. **Cấu hình file `server.properties`**:
   - Mở file `server.properties` tại thư mục gốc và kiểm tra:
     ```properties
     server.port=5000
     server.maxThreads=100
     db.host=localhost
     db.port=3306
     db.name=dituvippro
     db.user=root
     db.password=
     ```
3. **Khởi chạy Máy chủ (Server)**:
   - Cách 1: Chạy file kịch bản `run-server.bat` (trên Windows) hoặc `./run-server.sh` (trên Linux).
   - Cách 2: Dùng lệnh Maven:
     ```bash
     mvn compile exec:java -Dexec.mainClass="com.dituvippro.server.ServerMain"
     ```
   - Server in thông báo: `[SERVER] TCP Server started on port 5000... Database connected successfully.`
4. **Khởi chạy Máy trạm (Client)**:
   - Trên Máy B và Máy C (hoặc mở nhiều tab trên cùng một máy):
   - Cách 1: Chạy file `run-client.bat` hoặc `./run-client.sh`.
   - Cách 2: Dùng lệnh Maven:
     ```bash
     mvn javafx:run
     ```
   - Tại màn hình đăng nhập: Nhập địa chỉ IP của Máy A (ví dụ `192.168.1.10`) và cổng `5000`, sau đó đăng nhập bằng các tài khoản mẫu hoặc đăng ký tài khoản mới để trải nghiệm đầy đủ các tính năng.
