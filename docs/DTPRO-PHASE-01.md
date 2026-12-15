# DTPRO Social · Bản cập nhật ngày 14/12/2026

## 1. Bố cục và luồng sử dụng

```text
DT  DTPRO     |       Tìm người dùng, bài viết, nhóm       | Sáng/tối · Thông báo · Hồ sơ
Trang chủ     | Tin 24 giờ                   | Hồ sơ        | Tin nhắn nhanh
Khám phá      | Bạn đang nghĩ gì?            | Số liệu      | Tìm và lọc
Tìm kiếm      | Ảnh · Video            Đăng bài              | Cá nhân, nhóm
Tin nhắn      | Bài viết, video, quyền xem     | Gợi ý        | Hội thoại
Thông báo     | Thích, bình luận, chia sẻ    | Theo dõi     |
Nhóm, bạn bè  | Lưu, chỉnh sửa, xóa          | Nhóm của bạn |
Tạo bài viết  |                              |              |
Đã lưu        |                              |              |
Hồ sơ, cài đặt và đăng xuất
```

Nhập máy chủ → Kiểm tra → Đăng nhập hoặc Đăng ký → Trang chủ. Từ bảng tin, chọn tên tác giả để xem hồ sơ hoặc theo dõi. Chọn ô soạn bài để thêm ảnh, sắp xếp và chọn phạm vi xem hoặc đăng một video MP4. Nhấn vào ảnh để mở lớn. Liên kết nội bộ dạng `dtpro://post/123` có thể dán vào thanh tìm kiếm.

Trong Tin nhắn, chọn cuộc trò chuyện rồi dùng nút thông tin để tìm trong các tin đã tải và xem tệp. Nhấp phải vào tin để sao chép hoặc trả lời bằng trích dẫn. Vào Nhóm → mở cuộc trò chuyện → Thành viên để quản lý nhóm. Chủ nhóm có thể chuyển quyền trước khi rời nhóm.

| Thao tác | Phím |
|---|---|
| Chuyển giữa các điều khiển | Tab, Shift + Tab |
| Tìm kiếm | Ctrl + K |
| Tạo bài | Ctrl + N |
| Đăng trong trình soạn | Ctrl + Enter |
| Gửi tin, xuống dòng | Enter, Shift + Enter |
| Đóng hộp thoại, thoát tìm kiếm | Esc |

[Đăng nhập](dtpro/login.png) · [Trang chủ](dtpro/wide.png) · [Giao diện tối](dtpro/dark.png) · [Cửa sổ hẹp](dtpro/compact.png) · [Khám phá](dtpro/Explore.png) · [Tin nhắn](dtpro/details.png) · [Cài đặt](dtpro/Settings.png)

## 2. Chạy ứng dụng và mã nguồn

### Chạy thử trên Windows

Mở [run-demo.bat](../run-demo.bat). Trình chạy dùng Java 21, MariaDB đi kèm XAMPP trong `C:\xampp\mysql\bin` và hai cổng chỉ lắng nghe trên máy này. Có thể đặt `DTPRO_MYSQL_BIN` nếu thư mục MariaDB khác. Máy chưa có JAR cần thêm Maven để đóng gói. Lần đầu tạo 12 tài khoản, 24 bài, 7 tin có hạn 24 giờ, 3 nhóm cùng quan hệ theo dõi, bạn bè, tương tác và các hội thoại. Khi đóng ứng dụng theo cách thông thường, trình chạy dừng hai tiến trình con. Dữ liệu thử còn lại trong `.dtpro-demo` để lần sau dùng tiếp.

| Máy chủ thử | Tài khoản thử | Mật khẩu thử |
|---|---|---|
| 127.0.0.1:53838 | hoangnam | DtDemo21! |
| 127.0.0.1:53838 | minhanh | DtDemo21! |
| 127.0.0.1:53838 | quanghuy | DtDemo21! |

Không dùng mật khẩu mẫu cho tài khoản thật. Để thử nhiều người đồng thời, giữ [run-demo.bat](../run-demo.bat) đang chạy với tài khoản hoangnam, mở [run-demo-peer.bat](../run-demo-peer.bat) rồi đăng nhập minhanh. Hai cửa sổ có vùng lưu phiên riêng. Đóng cửa sổ thứ hai trước khi đóng cửa sổ chính.

### Tin nhắn và âm thanh trong bản 1.0.1

- Chọn nút mặt cười để chèn biểu tượng vào ô nhập. Bấm Enter hoặc nút gửi để xác nhận. Các nút ảnh và kẹp giấy có bước xem trước. Sau khi máy chủ lưu thành công, thông báo cho biết bạn đã gửi ảnh, tệp, biểu tượng hay tin thoại. Người nhận thấy thông báo theo loại nội dung. Khi đổi ảnh hoặc tên nhóm, các thành viên khác nhận được thông báo kèm tên nhóm.
- Mở **Cài đặt → Âm thanh** để chọn micro và loa cho từng cửa sổ. Ứng dụng ưu tiên thiết bị vật lý khi chưa chọn. Trên máy thử, chọn Microphone Array và Speakers của Realtek. Khi thử hai tài khoản ở cùng một máy, dùng tai nghe để tránh vọng âm.
- Bấm micro để bắt đầu. Chọn **Gửi ghi âm** hoặc bấm lại nút hình vuông để gửi. Chọn **Hủy** nếu muốn bỏ. Chuyển cuộc trò chuyện hoặc kết nối cuộc gọi sẽ hủy bản ghi đang thu. Mỗi lần ghi tối đa 60 giây. Bản ghi thiếu tín hiệu sẽ được cảnh báo. Tạm dừng và phát tiếp bằng cùng một nút. Khi hết đoạn, nhấn phát để nghe lại từ đầu.
- Sau khi bấm phát, video bài viết tự lặp đến khi tạm dừng hoặc đóng bài viết. Story video chuyển sang tin tiếp theo khi phát xong.

[Bộ chọn biểu tượng](dtpro/emojis.png) · [Thông báo gửi emoji](dtpro/sent-emoji.png) · [Thiết bị âm thanh](dtpro/Settings.png)

### Video, cuộc gọi và quyền riêng tư

- **Bài viết và Story** — Chọn video MP4, MOV, M4V, WebM, MKV hoặc AVI tối đa 250 MB. Máy gửi dùng FFmpeg chuyển thành MP4 H.264/AAC tối đa 20 MB. Bài viết dài tối đa 3 phút, Story tối đa 60 giây. Trong **Tạo tin**, bạn cũng có thể viết tối đa 180 ký tự và đăng ngay. Người theo dõi xem tin trong 24 giờ.
- **Gọi video** — Trong Tin nhắn, chọn hội thoại cá nhân hoặc nhóm rồi bấm máy quay. Người nhận nghe chuông và có thể nhận hoặc từ chối. Khi đã tham gia, chọn thiết bị và bấm **Bật camera**. Nút **Kết thúc** của bất kỳ người tham gia nào đều ngắt cuộc gọi cho cả phòng. Từ chối lời mời chỉ từ chối phần của bạn.
- **Phát trực tiếp** — Chọn **Trang chủ → Trực tiếp**, nhập tiêu đề rồi bấm **Phát trực tiếp**. Bạn bè và người theo dõi sẽ thấy thẻ **Xem ngay** dưới dãy Story khi phòng mở. Thẻ tự biến mất khi kết thúc. Bật camera và micro riêng khi sẵn sàng.
- **Bình luận và thả tim** — Chủ phòng và người xem có thể nhập tối đa 300 ký tự, gửi bằng Enter và thả tim nhiều lần. Trong phòng hiển thị số người đang xem và tổng lượt tim. Người mới vào đọc được 60 bình luận gần nhất. Đang đọc phía trên thì bấm **Bình luận mới** để trở lại cuối danh sách.
- **Mời bạn bè** — Chọn **Mời bạn bè** trong cửa sổ live và tìm theo tên. Hệ thống gửi lời mời qua tin nhắn và ưu tiên phòng được mời trên Trang chủ. Mặc định chỉ bạn bè và người theo dõi của chủ phòng được xem. Nếu chủ phòng bật **Cho phép bạn bè và người theo dõi mời thêm bạn của họ** trước khi phát, người xem thuộc hai nhóm này có thể mời thêm bạn. Khách được mời không thể cấp quyền cho khách khác.
- **Chia sẻ** — Gửi vào hội thoại cá nhân hoặc nhóm, hoặc sao chép liên kết rồi dán vào thanh tìm kiếm DTPRO. Một liên kết tự nó không cấp quyền xem. Khi chủ phòng dừng phát, liên kết hết hiệu lực. Hệ thống không ghi lại video, âm thanh hay bình luận sau phiên. Tin nhắn mời vẫn nằm trong hội thoại.
- **Thiết bị** — trên Windows, cần FFmpeg trên máy dùng camera và ffprobe trên máy đăng video lẫn máy chủ. Thêm thư mục chứa hai chương trình vào PATH hoặc đặt biến môi trường `DTPRO_FFMPEG_BIN`. Có thể đặt `DTPRO_CAMERA` theo tên camera DirectShow.
- **Quyền riêng tư** — chọn Cài đặt → Tài khoản riêng tư. Người đang theo dõi được giữ lại. Duyệt hoặc từ chối người mới trong **Duyệt yêu cầu theo dõi**. Chọn **Đang theo dõi tôi** để gỡ quyền. Người chưa được duyệt vẫn có thể tìm tên và ảnh đại diện. Máy chủ kiểm tra quyền khi tải nội dung và khi tải tệp.

### Chạy trên cơ sở dữ liệu của dự án

Cập nhật đồng thời client và server. Dùng JDK 21, Maven, MySQL hoặc MariaDB. Sao lưu dữ liệu và thư mục `server-data` trước lần nâng cấp đầu. Tài khoản DB cần quyền tạo bảng, thêm cột và chỉ mục. Với CSDL đã có dữ liệu, đặt biến môi trường `DB_SEED_DEMO=false` để tắt seed cũ. Máy chủ đọc các biến DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD và SERVER_PORT hoặc cấu hình trong server.properties.

1. Chạy `mvn package` khi thay đổi mã nguồn.
2. Mở [run-server.bat](../run-server.bat) trên máy chủ đã cấu hình.
3. Nếu chạy cùng máy, dùng `127.0.0.1:5000`. Khi đổi Wi-Fi hoặc IP, chạy lại `ServerMain`. Máy chủ tự bổ sung IPv4 còn thiếu vào chứng chỉ tự ký DTPRO trong `server-data/tls` và giữ nguyên cặp khóa. Có thể đặt `DTPRO_TLS_DNS` trước khi chạy để thêm tên miền. Khi chứng chỉ thay đổi, chuyển riêng `dtpro.cer` mới qua kênh tin cậy tới các máy khách khác, thay bản cũ trong `server-data/tls` hoặc tại đường dẫn `DTPRO_TLS_CERT`, rồi bấm **Kiểm tra**. Giữ `store.key` và `server.p12` trên máy chủ. Hai trình chạy demo tự cấu hình chứng chỉ.
4. Mở [run-client.bat](../run-client.bat), nhập IP hoặc hostname và cổng TCP, ví dụ `localhost:5000`. Chọn **Kiểm tra** rồi đăng nhập.

Tên JAR và package Java cũ được giữ để tương thích với dự án. Hai JAR trong target dùng Java 21. Các tệp ZIP triển khai cũ chưa được tạo lại.

### Các tệp quan trọng

| Phần | Vị trí trong dự án |
|---|---|
| Bố cục và màu | [main.fxml](../src/main/resources/fxml/main.fxml), [feed.fxml](../src/main/resources/fxml/feed.fxml), [chat.fxml](../src/main/resources/fxml/chat.fxml), [global.css](../src/main/resources/css/global.css) |
| Trạng thái và dữ liệu | [AuthViewModel](../src/main/java/com/dituvippro/viewmodel/AuthViewModel.java), [FeedViewModel](../src/main/java/com/dituvippro/viewmodel/FeedViewModel.java), [Social](../src/main/java/com/dituvippro/model/Social.java) |
| Điều hướng và thao tác | [MainController](../src/main/java/com/dituvippro/controller/MainController.java), [FeedController](../src/main/java/com/dituvippro/controller/FeedController.java), [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java), [Composer](../src/main/java/com/dituvippro/controller/Composer.java) |
| Thành phần | [PostCard](../src/main/java/com/dituvippro/component/PostCard.java), [StoryBar](../src/main/java/com/dituvippro/component/StoryBar.java), [Ui](../src/main/java/com/dituvippro/component/Ui.java) |
| TCP và lưu trữ | [ClientHandler](../src/main/java/com/dituvippro/server/ClientHandler.java), [SocialService](../src/main/java/com/dituvippro/service/SocialService.java), [SQL](../src/main/resources/database/dituvippro.sql), [Nâng cấp schema](../src/main/java/com/dituvippro/database/DatabaseSchemaInitializer.java) |

Máy chủ bổ sung các bảng dt_sessions, follows, follow_requests, saved_posts, post_media, stories, story_views, comment_likes. Các cột bổ sung gồm email duy nhất cho tài khoản, phạm vi bài viết, bình luận cha, ảnh nhóm và quyền quản trị. Tài khoản cũ được phép để trống email. Bài cũ mặc định giới hạn bạn bè. Bài mới có thể công khai, dành cho người theo dõi, bạn bè hoặc chỉ mình tôi.

### Kiểm thử đã chạy

- Maven đóng gói thành công. 93 kiểm thử tự động qua.
- `run-demo.bat --verify` dùng cơ sở dữ liệu thử riêng trong target, kết nối loopback, trình xử lý TCP và DAO thật. Đã kiểm tra đăng nhập, email trùng, đổi mật khẩu, khôi phục và thu hồi phiên, theo dõi, hai ảnh, sửa, xóa, thích, lưu, trả lời bình luận, Story, quyền xem, nhắn tin, tệp, nhóm, phân quyền và thông báo. Chạy lại lệnh này sẽ tạo thêm tương tác trong môi trường kiểm thử.
- JavaFX đã chạy từ JAR, thử địa chỉ sai, kiểm tra PONG, mở đăng ký, đăng nhập, đổi giao diện, chuyển trang, mở chi tiết chat và đăng xuất. Đã chụp các kích thước cửa sổ 730 × 650, 910 × 660, 1366 × 768 và 1920 × 1080. Đã nạp FXML gọi cá nhân, gọi nhóm và chỉnh sửa hồ sơ. Bản JAR dùng classpath nên JavaFX ghi cảnh báo unnamed module khi khởi động.

## 3. Quyết định giao diện và giới hạn

Màu tím dành cho điều hướng đang chọn, tương tác và thao tác chính. AtlantaFX Primer Light/Dark dùng chung bảng màu JavaFX. Ikonli Feather được giữ từ dự án gốc. Bảng tin rộng tối đa 720 px. Khi thiếu chỗ, khung tin nhắn nhanh và cột gợi ý lần lượt ẩn. Thanh bên rút thành biểu tượng rồi chuyển xuống đáy cửa sổ. Các controller cũ tiếp tục xử lý bạn bè, chat và gọi thoại. Đăng nhập và bảng tin dùng ViewModel riêng.

Bản này dùng logo DT người dùng gửi, ảnh mẫu [Unsplash](https://unsplash.com/license) lưu cục bộ với [danh sách mã ảnh](../src/main/resources/assets/unsplash.txt) và Be Vietnam Pro [theo giấy phép OFL](../src/main/resources/assets/OFL.txt).

- Giao thức TCP giữa ứng dụng và máy chủ dùng TLS 1.3 hoặc 1.2. Máy khách kiểm tra địa chỉ và chứng chỉ đã cấp. Truyền hình và âm thanh đi qua máy chủ. Cấu hình kết nối cơ sở dữ liệu độc lập với TLS của ứng dụng.
- Kiểm thử tích hợp đã xác nhận TLS 1.3, từ chối TCP thuần và chứng chỉ khác, kiểm soát quyền trước và sau khi duyệt, tải lại đúng MP4, loại tệp sai, truyền hình mẫu và âm thanh hai chiều. JavaFX đã phát hết video thử tải từ máy chủ.
- Thử riêng micro và loa Realtek bằng hai tài khoản trên cùng một máy qua loopback. Hai tiến trình Java dùng cùng loại thiết bị với ứng dụng. Mỗi bên gửi 12 gói PCM qua TLS và xác minh luồng phát hoạt động. Để thử lại, đặt biến môi trường `DTPRO_HARDWARE_CHECK=1` khi chạy `run-demo.bat --verify`. Chế độ này thu khoảng 1,2 giây trên mỗi tiến trình và phát lại ở mức giảm âm, không lưu âm thanh. Mặc định chỉ dùng dữ liệu tổng hợp. Chưa đo tiếng vọng, độ trễ giữa hai máy hoặc thử camera thật.
- Story mở trong hộp thoại. Chia sẻ vào chat dành cho bài công khai. Tìm trong hội thoại áp dụng cho tin đã tải. Mỗi truy vấn tài khoản trả tối đa 40 bản ghi. Phiên ghi nhớ kéo dài 7 ngày. Server lưu bản băm, client lưu mã trong Java Preferences.


### Thao tác trong phiên bản cập nhật

Chạy lại ServerMain trước, sau đó chạy ClientApplication trên mọi máy bằng cùng phiên bản. Máy chủ cập nhật cấu trúc bảng khi khởi động. Giữ nguyên cấu hình kết nối hiện tại.

- **Tin nhắn** — Nhấn nút ba chấm hoặc chuột phải để thả cảm xúc, ghim hoặc bỏ ghim. Bạn có thể sửa tin văn bản và thu hồi tin của mình. Dòng trạng thái chuyển từ Đã gửi sang Đã nhận rồi Đã xem. Trong nhóm, trạng thái này phản ánh người nhận đầu tiên. Tên người đang nhập hiện tạm thời trong cuộc trò chuyện.
- **Thông tin nhóm** — Nhấn nút ⓘ để mở kho chung, bật hoặc tắt thông báo. Chủ nhóm và quản trị viên có thể đổi tên và ảnh, ghim thông báo, ghim một tin nhắn và tạo liên kết mời. Mỗi nhóm có một liên kết còn hiệu lực tối đa 7 ngày. Tạo liên kết mới, thu hồi hoặc mời thành viên ra đều vô hiệu hóa liên kết cũ. Người nhận bấm biểu tượng liên kết cạnh tiêu đề Tin nhắn rồi dán liên kết.
- **Phân quyền** — Chủ nhóm có thể bổ nhiệm, gỡ quản trị viên, chuyển quyền chủ nhóm và xóa nhóm. Quản trị viên chỉ được mời thành viên thường ra. Chọn **Quản lý nhóm** để xem vai trò từng người.
- **Chặn** — Trong hồ sơ hoặc phần thông tin hội thoại riêng, chọn **Chặn người dùng**. Thao tác này ngắt theo dõi hai chiều, ngăn tin nhắn và cuộc gọi riêng. Bỏ chặn không khôi phục theo dõi. Hai người vẫn có thể cùng là thành viên nhóm.
- **Khám phá** — Viết hashtag trong nội dung hoặc điền ô hashtag. Nhấp vào hashtag trên bài viết hay nhập ở Khám phá. Danh sách gợi ý xếp hạng tối đa 24 hashtag từ 1.000 bài gắn thẻ gần nhất mà bạn có quyền xem.
- **Chia sẻ** — Chọn một hội thoại để gửi liên kết. Người nhận cần có quyền đọc bài gốc. Nút **Đăng lại** cho phép đăng công khai kèm lời nhắn khi bài gốc và tài khoản tác giả đều công khai.
