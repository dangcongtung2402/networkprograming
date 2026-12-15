# DTPRO Social · Tra cứu chức năng theo file

Trong IntelliJ, nhấn **Ctrl + N** để tìm lớp Java, **Ctrl + Shift + N** để tìm file và **Ctrl + G** để đến dòng. Tên ứng dụng là DTPRO Social, còn tên gói Java trong dự án vẫn là `com.dituvippro`.

**Chạy thử** bằng [ServerMain](../src/main/java/com/dituvippro/server/ServerMain.java) trước, sau đó chạy [ClientApplication](../src/main/java/com/dituvippro/client/ClientApplication.java). Muốn xem cách chia phần học giữa Tùng và Diệp, mở [phân công ôn bảo vệ](PHAN-CONG-HOC-CODE-DTPRO.md).

## Chọn chức năng cần xem

| Chức năng | Giao diện và máy khách | Máy chủ và nơi xử lý dữ liệu |
|---|---|---|
| Khởi động, TCP và TLS | [DiTuVipproApplication](../src/main/java/com/dituvippro/client/DiTuVipproApplication.java), [NetworkClient](../src/main/java/com/dituvippro/client/NetworkClient.java), [SecureTransport](../src/main/java/com/dituvippro/protocol/SecureTransport.java) | [ServerManager](../src/main/java/com/dituvippro/server/ServerManager.java), [ClientHandler dòng 110](../src/main/java/com/dituvippro/server/ClientHandler.java#L110) |
| Đăng nhập, đăng ký, ghi nhớ phiên | [LoginController dòng 118](../src/main/java/com/dituvippro/controller/LoginController.java#L118), [RegisterController](../src/main/java/com/dituvippro/controller/RegisterController.java), [AuthViewModel](../src/main/java/com/dituvippro/viewmodel/AuthViewModel.java) | [ClientHandler dòng 430](../src/main/java/com/dituvippro/server/ClientHandler.java#L430), [AuthService](../src/main/java/com/dituvippro/service/AuthService.java), [UserDAO](../src/main/java/com/dituvippro/database/UserDAO.java), [SessionDAO](../src/main/java/com/dituvippro/database/SessionDAO.java) |
| Đổi hồ sơ, ảnh đại diện | [ProfileController](../src/main/java/com/dituvippro/controller/ProfileController.java), [AvatarView](../src/main/java/com/dituvippro/component/AvatarView.java) | [UserService](../src/main/java/com/dituvippro/service/UserService.java), [AvatarValidator](../src/main/java/com/dituvippro/service/AvatarValidator.java), [FileService](../src/main/java/com/dituvippro/service/FileService.java) |
| Kết bạn, hủy kết bạn | [FriendsController](../src/main/java/com/dituvippro/controller/FriendsController.java), [UserCard](../src/main/java/com/dituvippro/component/UserCard.java) | [FriendService](../src/main/java/com/dituvippro/service/FriendService.java), [FriendDAO](../src/main/java/com/dituvippro/database/FriendDAO.java) |
| Theo dõi, duyệt tài khoản riêng tư | [SettingsController](../src/main/java/com/dituvippro/controller/SettingsController.java), [FollowRequests](../src/main/java/com/dituvippro/controller/FollowRequests.java) | [SocialService](../src/main/java/com/dituvippro/service/SocialService.java), [FollowDAO](../src/main/java/com/dituvippro/database/FollowDAO.java) |
| Bảng tin, tìm kiếm, Khám phá | [FeedController](../src/main/java/com/dituvippro/controller/FeedController.java), [FeedViewModel](../src/main/java/com/dituvippro/viewmodel/FeedViewModel.java), [Hashtags](../src/main/java/com/dituvippro/util/Hashtags.java) | [ClientHandler dòng 199](../src/main/java/com/dituvippro/server/ClientHandler.java#L199), [PostDAO](../src/main/java/com/dituvippro/database/PostDAO.java) |
| Đăng bài, ảnh và video | [Composer](../src/main/java/com/dituvippro/controller/Composer.java), [VideoFiles](../src/main/java/com/dituvippro/util/VideoFiles.java), [VideoView](../src/main/java/com/dituvippro/component/VideoView.java) | [ClientHandler dòng 626](../src/main/java/com/dituvippro/server/ClientHandler.java#L626), [PostService](../src/main/java/com/dituvippro/service/PostService.java), [PostDAO](../src/main/java/com/dituvippro/database/PostDAO.java) |
| Thích, bình luận, lưu, chia sẻ và đăng lại | [PostCard](../src/main/java/com/dituvippro/component/PostCard.java) | [PostService](../src/main/java/com/dituvippro/service/PostService.java), [CommentDAO](../src/main/java/com/dituvippro/database/CommentDAO.java), [SocialService](../src/main/java/com/dituvippro/service/SocialService.java), [ClientHandler dòng 202](../src/main/java/com/dituvippro/server/ClientHandler.java#L202) |
| Story 24 giờ | [StoryBar](../src/main/java/com/dituvippro/component/StoryBar.java) | [ClientHandler dòng 187](../src/main/java/com/dituvippro/server/ClientHandler.java#L187), [SocialService](../src/main/java/com/dituvippro/service/SocialService.java), [SocialDAO](../src/main/java/com/dituvippro/database/SocialDAO.java) |
| Gửi, nhận, đang nhập, đã xem | [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java), [MessageBubble](../src/main/java/com/dituvippro/component/MessageBubble.java), [RealtimePackets](../src/main/java/com/dituvippro/protocol/RealtimePackets.java) | [ClientHandler dòng 725](../src/main/java/com/dituvippro/server/ClientHandler.java#L725), [ChatService](../src/main/java/com/dituvippro/service/ChatService.java), [MessageDAO](../src/main/java/com/dituvippro/database/MessageDAO.java), [ChatExtras](../src/main/java/com/dituvippro/database/ChatExtras.java) |
| Sửa, thu hồi, thả cảm xúc, ghim, chặn | [ChatTools](../src/main/java/com/dituvippro/controller/ChatTools.java), [MessageBubble](../src/main/java/com/dituvippro/component/MessageBubble.java) | [ClientHandler dòng 239](../src/main/java/com/dituvippro/server/ClientHandler.java#L239), [ChatExtras](../src/main/java/com/dituvippro/database/ChatExtras.java) |
| Ảnh, file, tin thoại | [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java), [VoiceRecorder](../src/main/java/com/dituvippro/audio/VoiceRecorder.java), [VoicePlayer](../src/main/java/com/dituvippro/audio/VoicePlayer.java), [MediaDownloadClient](../src/main/java/com/dituvippro/client/MediaDownloadClient.java) | [FileService](../src/main/java/com/dituvippro/service/FileService.java), [FileDAO](../src/main/java/com/dituvippro/database/FileDAO.java), [ClientHandler dòng 840](../src/main/java/com/dituvippro/server/ClientHandler.java#L840) |
| Đổi tên, ảnh, phân quyền, xóa nhóm | [ChatTools](../src/main/java/com/dituvippro/controller/ChatTools.java), [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java) | [ClientHandler dòng 321](../src/main/java/com/dituvippro/server/ClientHandler.java#L321), [GroupManagement](../src/main/java/com/dituvippro/database/GroupManagement.java) |
| Mời vào, mời ra, tắt thông báo, kho chung | [ChatTools](../src/main/java/com/dituvippro/controller/ChatTools.java), [GroupMemberActions](../src/main/java/com/dituvippro/controller/GroupMemberActions.java) | [ChatExtras](../src/main/java/com/dituvippro/database/ChatExtras.java), [ChatService](../src/main/java/com/dituvippro/service/ChatService.java), [ClientHandler dòng 972](../src/main/java/com/dituvippro/server/ClientHandler.java#L972) |
| Gọi riêng, gọi video | [CallController](../src/main/java/com/dituvippro/controller/CallController.java), [CallVideoPane](../src/main/java/com/dituvippro/component/CallVideoPane.java), [AudioCallEngine](../src/main/java/com/dituvippro/audio/AudioCallEngine.java) | [ClientHandler dòng 890](../src/main/java/com/dituvippro/server/ClientHandler.java#L890), [DirectCalls](../src/main/java/com/dituvippro/server/DirectCalls.java), [CallService](../src/main/java/com/dituvippro/service/CallService.java) |
| Gọi nhóm | [GroupCallController](../src/main/java/com/dituvippro/controller/GroupCallController.java), [GroupAudioCallEngine](../src/main/java/com/dituvippro/audio/GroupAudioCallEngine.java) | [GroupCallRegistry](../src/main/java/com/dituvippro/service/GroupCallRegistry.java), [GroupCallPacketRouter](../src/main/java/com/dituvippro/server/GroupCallPacketRouter.java) |
| Đề xuất live, bình luận, tim và mời | [LiveShelf](../src/main/java/com/dituvippro/controller/LiveShelf.java), [LiveController](../src/main/java/com/dituvippro/controller/LiveController.java), [LiveChatPane](../src/main/java/com/dituvippro/controller/LiveChatPane.java), [LiveShare](../src/main/java/com/dituvippro/controller/LiveShare.java) | [ClientHandler dòng 192](../src/main/java/com/dituvippro/server/ClientHandler.java#L192), [LiveRooms dòng 133](../src/main/java/com/dituvippro/server/LiveRooms.java#L133), [LiveAccess](../src/main/java/com/dituvippro/database/LiveAccess.java) |
| Thông báo và trạng thái trực tuyến | [MainController](../src/main/java/com/dituvippro/controller/MainController.java), [NotificationController](../src/main/java/com/dituvippro/controller/NotificationController.java), [AvatarView](../src/main/java/com/dituvippro/component/AvatarView.java) | [OnlineUserManager](../src/main/java/com/dituvippro/server/OnlineUserManager.java), [NotificationService](../src/main/java/com/dituvippro/service/NotificationService.java), [NotificationDAO](../src/main/java/com/dituvippro/database/NotificationDAO.java) |

## Ví dụ đọc code khi gửi một tin nhắn

1. **Người gửi** nhấn nút trong [chat.fxml](../src/main/resources/fxml/chat.fxml). [ChatController dòng 666](../src/main/java/com/dituvippro/controller/ChatController.java#L666) tạo gói `SEND_MESSAGE`. [NetworkClient dòng 133](../src/main/java/com/dituvippro/client/NetworkClient.java#L133) gửi yêu cầu và chờ kết quả theo `requestId`.
2. **Máy chủ** chọn nhánh xử lý tại [ClientHandler dòng 110](../src/main/java/com/dituvippro/server/ClientHandler.java#L110). Hàm `handleSendMessage` ở [ClientHandler dòng 725](../src/main/java/com/dituvippro/server/ClientHandler.java#L725) kiểm tra yêu cầu rồi gọi [ChatService dòng 94](../src/main/java/com/dituvippro/service/ChatService.java#L94). [MessageDAO dòng 393](../src/main/java/com/dituvippro/database/MessageDAO.java#L393) ghi tin vào cơ sở dữ liệu.
3. **Người gửi** nhận phản hồi `SEND_MESSAGE` từ [ClientHandler dòng 766](../src/main/java/com/dituvippro/server/ClientHandler.java#L766). [NetworkClient dòng 109](../src/main/java/com/dituvippro/client/NetworkClient.java#L109) ghép phản hồi với yêu cầu đã gửi.
4. **Người nhận trực tuyến** nhận sự kiện `NEW_MESSAGE` từ [ClientHandler dòng 774](../src/main/java/com/dituvippro/server/ClientHandler.java#L774) qua [OnlineUserManager](../src/main/java/com/dituvippro/server/OnlineUserManager.java). [ClientEventDispatcher dòng 46](../src/main/java/com/dituvippro/client/ClientEventDispatcher.java#L46) chuyển sự kiện tới nơi đã đăng ký ở [ChatController dòng 369](../src/main/java/com/dituvippro/controller/ChatController.java#L369). [MessageBubble](../src/main/java/com/dituvippro/component/MessageBubble.java) hiển thị nội dung và trạng thái của tin.

Để quan sát trực tiếp, đặt điểm dừng tại các hàm trên rồi gửi một tin giữa hai tài khoản. Nếu dừng ở máy chủ, chọn chế độ **Suspend Thread** trong IntelliJ để các luồng khác vẫn chạy.

## File ngoài thư mục Java

| File hoặc thư mục | Công dụng |
|---|---|
| [pom.xml](../pom.xml) | Khai báo Java, JavaFX, thư viện, kiểm thử và cách đóng gói bằng Maven. |
| [dependency-reduced-pom.xml](../dependency-reduced-pom.xml) | Bản cấu hình Maven tạo trong quá trình đóng gói. Chỉnh cấu hình chính trong pom.xml. |
| [server.properties](../server.properties) | Cấu hình cổng máy chủ, cơ sở dữ liệu và số luồng. Tránh chia sẻ mật khẩu trong file. |
| [run-server.bat](../run-server.bat) | Chạy máy chủ trên Windows. |
| [run-client.bat](../run-client.bat) | Chạy máy khách trên Windows. |
| [run-server.sh](../run-server.sh) | Chạy máy chủ bằng shell. |
| [run-client.sh](../run-client.sh) | Chạy máy khách bằng shell. |
| [run-demo.bat](../run-demo.bat) | Mở môi trường chạy thử với dữ liệu riêng. |
| [run-demo-peer.bat](../run-demo-peer.bat) | Mở máy khách thứ hai sau khi chạy bản demo. |
| [tools/dtpro-env.bat](../tools/dtpro-env.bat) | Chuẩn bị môi trường dùng chung cho các lệnh chạy trên Windows. |
| [get_page_count.ps1](../get_page_count.ps1) | Đếm trang một báo cáo Word cũ theo đường dẫn cố định. Ứng dụng không gọi script này khi khởi động. |
| [src/main/resources/database/dituvippro.sql](../src/main/resources/database/dituvippro.sql) | Định nghĩa bảng và dữ liệu khởi tạo. Xem thêm DatabaseSchemaInitializer.java cho phần cập nhật cấu trúc. |
| [src/main/resources/css/global.css](../src/main/resources/css/global.css) | Kiểu giao diện chung của ứng dụng. |
| [src/main/resources/css/auth.css](../src/main/resources/css/auth.css) | Kiểu giao diện đăng nhập và đăng ký. |
| [src/main/resources/assets/dt.png](../src/main/resources/assets/dt.png) | Logo ứng dụng. |

- `server-data/` chứa dữ liệu máy chủ, tệp người dùng và thông tin TLS. Phải sao lưu trước khi thay đổi.
- `.dtpro-demo/` chứa môi trường thử riêng. `target/` chứa kết quả biên dịch, JAR, báo cáo kiểm thử và cả một số tài liệu tạm.
- `deploy/` chứa cấu hình triển khai. `tools/` có công cụ đóng gói và PlantUML. `DiTuVippro-Railway.zip` là gói triển khai có sẵn, cần kiểm tra phiên bản trước khi dùng.
- `bao-cao/` chứa báo cáo, slide và sơ đồ. Hai file `test_tbl_move.docx` và `test_tbl_styled.docx` ở thư mục gốc là tài liệu Word thử bảng.
- `docs/`, `README.md` và các file `THONG_TIN_CHI_TIET_DU_AN_DITUVIPPRO.*` là tài liệu tham khảo. Tên và chức năng trong tài liệu cũ có thể khác mã hiện tại.

## Màn hình FXML và lớp điều khiển

| Bố cục | Lớp xử lý thao tác |
|---|---|
| [call.fxml](../src/main/resources/fxml/call.fxml) | [CallController](../src/main/java/com/dituvippro/controller/CallController.java) |
| [chat.fxml](../src/main/resources/fxml/chat.fxml) | [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java) |
| [feed.fxml](../src/main/resources/fxml/feed.fxml) | [FeedController](../src/main/java/com/dituvippro/controller/FeedController.java) |
| [friends.fxml](../src/main/resources/fxml/friends.fxml) | [FriendsController](../src/main/java/com/dituvippro/controller/FriendsController.java) |
| [group-call.fxml](../src/main/resources/fxml/group-call.fxml) | [GroupCallController](../src/main/java/com/dituvippro/controller/GroupCallController.java) |
| [login.fxml](../src/main/resources/fxml/login.fxml) | [LoginController](../src/main/java/com/dituvippro/controller/LoginController.java) |
| [main.fxml](../src/main/resources/fxml/main.fxml) | [MainController](../src/main/java/com/dituvippro/controller/MainController.java) |
| [notifications.fxml](../src/main/resources/fxml/notifications.fxml) | [NotificationController](../src/main/java/com/dituvippro/controller/NotificationController.java) |
| [profile.fxml](../src/main/resources/fxml/profile.fxml) | [ProfileController](../src/main/java/com/dituvippro/controller/ProfileController.java) |
| [register.fxml](../src/main/resources/fxml/register.fxml) | [RegisterController](../src/main/java/com/dituvippro/controller/RegisterController.java) |
| [settings.fxml](../src/main/resources/fxml/settings.fxml) | [SettingsController](../src/main/java/com/dituvippro/controller/SettingsController.java) |

Các phần như cửa sổ livestream, hộp tạo bài, thẻ bài viết và bong bóng tin nhắn có phần giao diện dựng trực tiếp bằng Java. Có thể tìm theo tên lớp trong bảng chức năng ở đầu tài liệu.

## Tra cứu từng file Java theo thư mục

### client · Máy khách

| File | Công dụng |
|---|---|
| [ClientApplication.java](../src/main/java/com/dituvippro/client/ClientApplication.java) | Khởi động JavaFX từ IntelliJ hoặc JAR máy khách. Chạy lớp này sau khi máy chủ đã sẵn sàng. |
| [DiTuVipproApplication.java](../src/main/java/com/dituvippro/client/DiTuVipproApplication.java) | Tạo cửa sổ, nạp logo và giao diện sáng/tối, mở màn hình đăng nhập. |
| [Launcher.java](../src/main/java/com/dituvippro/client/Launcher.java) | Điểm khởi chạy phụ gọi lại ClientApplication.main. |
| [NetworkClient.java](../src/main/java/com/dituvippro/client/NetworkClient.java) | Kết nối máy chủ, đọc từng dòng JSON, gửi gói và ghép phản hồi theo requestId. |
| [ClientEventDispatcher.java](../src/main/java/com/dituvippro/client/ClientEventDispatcher.java) | Chuyển sự kiện từ máy chủ cho các màn hình đã đăng ký nhận trên luồng JavaFX. |
| [ClientSession.java](../src/main/java/com/dituvippro/client/ClientSession.java) | Giữ người đang đăng nhập, địa chỉ máy chủ và trạng thái kết nối trên máy khách. |
| [SocialClient.java](../src/main/java/com/dituvippro/client/SocialClient.java) | Chạy yêu cầu mạng ở luồng nền, chuyển kết quả hoặc lỗi về giao diện. |
| [MediaDownloadClient.java](../src/main/java/com/dituvippro/client/MediaDownloadClient.java) | Tải dữ liệu tệp theo mã và quản lý dữ liệu đã tải trên máy khách. |

### server · Máy chủ

| File | Công dụng |
|---|---|
| [ServerMain.java](../src/main/java/com/dituvippro/server/ServerMain.java) | Điểm chạy máy chủ. Đọc cấu hình, khởi động dịch vụ và báo địa chỉ mạng hoặc lỗi khởi động. |
| [ServerManager.java](../src/main/java/com/dituvippro/server/ServerManager.java) | Mở cổng TLS, chờ accept(), giao kết nối cho nhóm luồng và dừng máy chủ. |
| [ServerConfig.java](../src/main/java/com/dituvippro/server/ServerConfig.java) | Đọc server.properties và các biến môi trường cho cổng, cơ sở dữ liệu và giới hạn luồng. |
| [ClientHandler.java](../src/main/java/com/dituvippro/server/ClientHandler.java) | Xử lý một kết nối. Đọc gói, kiểm tra tài khoản, chọn nhánh theo PacketType và gửi phản hồi hoặc sự kiện. |
| [OnlineUserManager.java](../src/main/java/com/dituvippro/server/OnlineUserManager.java) | Ánh xạ người đang trực tuyến tới kết nối, chuyển gói đến đúng người và báo thay đổi trạng thái. |
| [DirectCalls.java](../src/main/java/com/dituvippro/server/DirectCalls.java) | Ghép hai bên gọi riêng, kiểm tra quyền chuyển dữ liệu và dọn phiên khi ngắt. |
| [GroupCallPacketRouter.java](../src/main/java/com/dituvippro/server/GroupCallPacketRouter.java) | Tạo gói mời, gói cập nhật và chọn người nhận trong cuộc gọi nhóm. |
| [LiveRooms.java](../src/main/java/com/dituvippro/server/LiveRooms.java) | Quản lý buổi phát đang mở, người xem, lời mời, bình luận và tim. Chuyển hình, tiếng và đóng phòng. |

### protocol · Giao thức chung

| File | Công dụng |
|---|---|
| [Packet.java](../src/main/java/com/dituvippro/protocol/Packet.java) | Đóng gói loại thao tác, mã yêu cầu, dữ liệu, kết quả và thời gian. Chuyển giữa đối tượng Java và JSON. |
| [PacketType.java](../src/main/java/com/dituvippro/protocol/PacketType.java) | Danh sách tên gói. Tra tại đây khi muốn biết hai đầu mạng gọi một thao tác là gì. |
| [Request.java](../src/main/java/com/dituvippro/protocol/Request.java) | Các kiểu dữ liệu đầu vào như thông tin đăng nhập, tin nhắn, tệp và tín hiệu cuộc gọi. |
| [Response.java](../src/main/java/com/dituvippro/protocol/Response.java) | Các kiểu dữ liệu trả về như hồ sơ đăng nhập, kết quả tải tệp và số mục chưa đọc. |
| [SecureTransport.java](../src/main/java/com/dituvippro/protocol/SecureTransport.java) | Tạo đầu lắng nghe TLS, chuẩn bị chứng chỉ và xác minh máy chủ khi máy khách kết nối. |
| [ChatMessageRequests.java](../src/main/java/com/dituvippro/protocol/ChatMessageRequests.java) | Tạo nội dung yêu cầu gửi tin thoại. |
| [RealtimePackets.java](../src/main/java/com/dituvippro/protocol/RealtimePackets.java) | Tạo gói MESSAGE_SEEN theo mã hội thoại. |
| [VideoFrame.java](../src/main/java/com/dituvippro/protocol/VideoFrame.java) | Biểu diễn và giải mã khung hình video truyền qua mạng. |

### controller · Xử lý thao tác trên màn hình

| File | Công dụng |
|---|---|
| [MainController.java](../src/main/java/com/dituvippro/controller/MainController.java) | Điều hướng các màn hình, điều chỉnh bố cục cửa sổ, nhận sự kiện chung, cập nhật số chưa đọc và đăng xuất. |
| [LoginController.java](../src/main/java/com/dituvippro/controller/LoginController.java) | Kiểm tra địa chỉ, đăng nhập, khôi phục phiên và vào màn hình chính. |
| [RegisterController.java](../src/main/java/com/dituvippro/controller/RegisterController.java) | Kiểm tra ô nhập và gửi yêu cầu tạo tài khoản. |
| [SettingsController.java](../src/main/java/com/dituvippro/controller/SettingsController.java) | Quản lý tùy chọn tài khoản riêng tư và thiết bị âm thanh. |
| [ProfileController.java](../src/main/java/com/dituvippro/controller/ProfileController.java) | Nạp hồ sơ, thay ảnh đại diện và sửa thông tin cá nhân. |
| [FriendsController.java](../src/main/java/com/dituvippro/controller/FriendsController.java) | Quản lý các thẻ bạn bè, lời mời đến và đi, tìm người và mở hội thoại. |
| [FollowRequests.java](../src/main/java/com/dituvippro/controller/FollowRequests.java) | Mở danh sách yêu cầu theo dõi, xử lý duyệt hoặc từ chối. |
| [FeedController.java](../src/main/java/com/dituvippro/controller/FeedController.java) | Hiển thị bảng tin, Khám phá, tìm kiếm, hồ sơ, gợi ý và danh sách bài. |
| [Composer.java](../src/main/java/com/dituvippro/controller/Composer.java) | Mở hộp soạn bài, chọn ảnh hoặc video, xử lý chú thích và hashtag. |
| [NotificationController.java](../src/main/java/com/dituvippro/controller/NotificationController.java) | Nạp danh sách thông báo, đánh dấu đã đọc và cập nhật số chưa đọc. |
| [ChatController.java](../src/main/java/com/dituvippro/controller/ChatController.java) | Quản lý hội thoại, lịch sử, gửi tin, ảnh, tệp và ghi âm. Khởi tạo nhóm và cuộc gọi. |
| [ChatTargetResolver.java](../src/main/java/com/dituvippro/controller/ChatTargetResolver.java) | Xác định đúng hội thoại cần mở khi có mã hoặc người nhận. |
| [ChatTools.java](../src/main/java/com/dituvippro/controller/ChatTools.java) | Tạo menu thao tác tin nhắn, bảng thông tin nhóm, liên kết mời, chặn và kho tệp. |
| [GroupMemberActions.java](../src/main/java/com/dituvippro/controller/GroupMemberActions.java) | Quyết định khi nào giao diện cho phép mời một thành viên ra khỏi nhóm. |
| [CallController.java](../src/main/java/com/dituvippro/controller/CallController.java) | Điều khiển cuộc gọi riêng, nhận, từ chối, kết thúc, bật tắt thiết bị và gửi âm thanh. |
| [GroupCallController.java](../src/main/java/com/dituvippro/controller/GroupCallController.java) | Điều khiển cuộc gọi nhóm, tham gia, từ chối, rời cuộc gọi và cập nhật trạng thái. |
| [GroupCallStatus.java](../src/main/java/com/dituvippro/controller/GroupCallStatus.java) | Soạn dòng trạng thái và thông tin người tham gia cuộc gọi nhóm. |
| [LiveController.java](../src/main/java/com/dituvippro/controller/LiveController.java) | Mở phòng phát hoặc xem, điều khiển camera, âm thanh và đóng cửa sổ trực tiếp. |
| [LiveShelf.java](../src/main/java/com/dituvippro/controller/LiveShelf.java) | Hiển thị và cập nhật danh sách buổi phát được gợi ý trên Trang chủ. |
| [LiveChatPane.java](../src/main/java/com/dituvippro/controller/LiveChatPane.java) | Nhập, đọc và cập nhật bình luận, số người xem và lượt thả tim trong phòng. |
| [LiveShare.java](../src/main/java/com/dituvippro/controller/LiveShare.java) | Tìm người hoặc hội thoại để gửi lời mời và chia sẻ liên kết buổi phát. |
| [DisposableController.java](../src/main/java/com/dituvippro/controller/DisposableController.java) | Quy ước dispose() để màn hình giải phóng tài nguyên khi đóng. |

### viewmodel · Trạng thái giao diện

| File | Công dụng |
|---|---|
| [AuthViewModel.java](../src/main/java/com/dituvippro/viewmodel/AuthViewModel.java) | Tách địa chỉ và cổng, kiểm tra email, quản lý trạng thái khi thử kết nối và xác thực. |
| [FeedViewModel.java](../src/main/java/com/dituvippro/viewmodel/FeedViewModel.java) | Lưu danh sách bài, chống trùng, quản lý trạng thái đang tải, lỗi và khả năng tải thêm. |

### component · Thành phần giao diện dùng lại

| File | Công dụng |
|---|---|
| [MessageBubble.java](../src/main/java/com/dituvippro/component/MessageBubble.java) | Hiển thị bong bóng tin, ảnh, tệp, nút phát tin thoại và dấu đã nhận, đã xem. |
| [ConversationCell.java](../src/main/java/com/dituvippro/component/ConversationCell.java) | Hiển thị một dòng trong danh sách cuộc trò chuyện. |
| [NotificationCell.java](../src/main/java/com/dituvippro/component/NotificationCell.java) | Hiển thị từng thông báo và xử lý thao tác với lời mời. |
| [PostCard.java](../src/main/java/com/dituvippro/component/PostCard.java) | Hiển thị bài viết và xử lý thích, lưu, trả lời bình luận, đăng lại và chia sẻ. |
| [StoryBar.java](../src/main/java/com/dituvippro/component/StoryBar.java) | Nạp dãy tin 24 giờ, hiển thị từng tin và mở trình xem. |
| [AvatarView.java](../src/main/java/com/dituvippro/component/AvatarView.java) | Hiển thị ảnh đại diện và chấm trực tuyến, quản lý bộ nhớ đệm ảnh. |
| [UserCard.java](../src/main/java/com/dituvippro/component/UserCard.java) | Hiển thị người dùng và các nút gửi, nhận, từ chối lời mời hoặc hủy kết bạn. |
| [PhotoView.java](../src/main/java/com/dituvippro/component/PhotoView.java) | Tải và trình bày ảnh. |
| [VideoView.java](../src/main/java/com/dituvippro/component/VideoView.java) | Xem trước, phát lặp video bài viết, tạm dừng, tua, tắt tiếng và giải phóng trình phát. |
| [CallVideoPane.java](../src/main/java/com/dituvippro/component/CallVideoPane.java) | Bố trí khung hình của người tham gia, bật tắt camera và hiển thị hình nhận được. |
| [EmptyStateView.java](../src/main/java/com/dituvippro/component/EmptyStateView.java) | Hiển thị trạng thái chưa có dữ liệu. |
| [Ui.java](../src/main/java/com/dituvippro/component/Ui.java) | Tạo các nút, biểu tượng, nhãn, hộp thoại và hiệu ứng dùng chung. |

### service · Xử lý nghiệp vụ

| File | Công dụng |
|---|---|
| [AuthService.java](../src/main/java/com/dituvippro/service/AuthService.java) | Xác thực đăng nhập, đăng ký tài khoản và xử lý đăng xuất. |
| [UserService.java](../src/main/java/com/dituvippro/service/UserService.java) | Tìm người, lấy hoặc cập nhật hồ sơ và lọc thông tin riêng tư. |
| [AvatarValidator.java](../src/main/java/com/dituvippro/service/AvatarValidator.java) | Kiểm tra dữ liệu ảnh đại diện trước khi lưu. |
| [FriendService.java](../src/main/java/com/dituvippro/service/FriendService.java) | Xử lý gửi, duyệt, từ chối lời mời kết bạn và hủy kết bạn. |
| [PostService.java](../src/main/java/com/dituvippro/service/PostService.java) | Xử lý bảng tin, quyền đọc bài, tạo, xóa, thích bài và bình luận. |
| [SocialService.java](../src/main/java/com/dituvippro/service/SocialService.java) | Tiếp nhận các thao tác theo dõi, riêng tư, lưu và sửa bài, thích bình luận và tin 24 giờ. |
| [NotificationService.java](../src/main/java/com/dituvippro/service/NotificationService.java) | Đọc thông báo, đánh dấu đã đọc và tổng hợp số chưa đọc. |
| [ChatService.java](../src/main/java/com/dituvippro/service/ChatService.java) | Xử lý hội thoại, kiểm tra thành viên, lưu tin và ghi nhận đã xem. |
| [FileService.java](../src/main/java/com/dituvippro/service/FileService.java) | Đọc và ghi dữ liệu tệp trên đĩa, kể cả ảnh đại diện và ảnh bài viết. |
| [CallService.java](../src/main/java/com/dituvippro/service/CallService.java) | Tạo và cập nhật cuộc gọi, kiểm tra người tham gia. |
| [GroupCallRegistry.java](../src/main/java/com/dituvippro/service/GroupCallRegistry.java) | Quản lý phiên gọi nhóm đang diễn ra, người tham gia, người nhận âm thanh và kết thúc cuộc gọi. |
| [GroupConversationValidator.java](../src/main/java/com/dituvippro/service/GroupConversationValidator.java) | Kiểm tra tên và danh sách thành viên khi tạo nhóm. |
| [GroupMemberAdditionValidator.java](../src/main/java/com/dituvippro/service/GroupMemberAdditionValidator.java) | Kiểm tra yêu cầu thêm thành viên vào nhóm. |
| [GroupMemberRemovalPolicy.java](../src/main/java/com/dituvippro/service/GroupMemberRemovalPolicy.java) | Kiểm tra ai có quyền mời người khác ra khỏi nhóm. |

### database · Truy cập cơ sở dữ liệu

| File | Công dụng |
|---|---|
| [DBConnection.java](../src/main/java/com/dituvippro/database/DBConnection.java) | Khởi tạo kết nối JDBC, kiểm tra và tạo cơ sở dữ liệu khi cần. |
| [DatabaseSchemaInitializer.java](../src/main/java/com/dituvippro/database/DatabaseSchemaInitializer.java) | Đọc cấu trúc SQL và bổ sung bảng, cột hoặc chỉ mục khi nâng cấp. |
| [UserDAO.java](../src/main/java/com/dituvippro/database/UserDAO.java) | Truy vấn, đăng ký tài khoản, cập nhật trạng thái và hồ sơ. |
| [SessionDAO.java](../src/main/java/com/dituvippro/database/SessionDAO.java) | Cấp, băm, xác minh và thu hồi mã phiên ghi nhớ. Cập nhật mật khẩu. |
| [FriendDAO.java](../src/main/java/com/dituvippro/database/FriendDAO.java) | Lưu lời mời và quan hệ bạn bè hai chiều. |
| [FollowDAO.java](../src/main/java/com/dituvippro/database/FollowDAO.java) | Xử lý quan hệ theo dõi một chiều, yêu cầu chờ duyệt và kiểm tra hạn chế truy cập. |
| [PostDAO.java](../src/main/java/com/dituvippro/database/PostDAO.java) | Truy vấn bài theo quyền xem, phân trang, lấy chủ đề hashtag, đăng lại, lưu bài mới và xử lý lượt thích. |
| [CommentDAO.java](../src/main/java/com/dituvippro/database/CommentDAO.java) | Đọc, thêm và xóa bình luận của bài viết. |
| [SocialDAO.java](../src/main/java/com/dituvippro/database/SocialDAO.java) | Truy vấn người dùng, tin 24 giờ, hình ảnh và các dữ liệu xã hội liên quan. |
| [NotificationDAO.java](../src/main/java/com/dituvippro/database/NotificationDAO.java) | Lưu, đếm, truy vấn và cập nhật trạng thái đọc thông báo. |
| [MessageDAO.java](../src/main/java/com/dituvippro/database/MessageDAO.java) | Truy vấn hội thoại, thành viên, vai trò, lịch sử đọc và lưu từng tin nhắn. |
| [ChatExtras.java](../src/main/java/com/dituvippro/database/ChatExtras.java) | Chạy truy vấn cho sửa, thu hồi, cảm xúc, ghim, chặn, xác nhận nhận tin, lời mời và tắt thông báo nhóm. |
| [GroupManagement.java](../src/main/java/com/dituvippro/database/GroupManagement.java) | Ghi thay đổi tên, ảnh, vai trò và chủ nhóm. Xử lý rời nhóm hoặc xóa nhóm. |
| [FileDAO.java](../src/main/java/com/dituvippro/database/FileDAO.java) | Lưu thông tin mô tả tệp và tìm lại theo mã. Dữ liệu nhị phân do FileService xử lý. |
| [CallDAO.java](../src/main/java/com/dituvippro/database/CallDAO.java) | Ghi và cập nhật bản ghi cuộc gọi, kiểm tra người tham gia. |
| [LiveAccess.java](../src/main/java/com/dituvippro/database/LiveAccess.java) | Truy vấn quan hệ để xác định ai thuộc đối tượng có thể xem buổi phát. |

### audio · Âm thanh

| File | Công dụng |
|---|---|
| [AudioDevices.java](../src/main/java/com/dituvippro/audio/AudioDevices.java) | Liệt kê, chọn và mở micro, loa. Đo mức tín hiệu âm thanh. |
| [AudioFormats.java](../src/main/java/com/dituvippro/audio/AudioFormats.java) | Xác định định dạng PCM, tính thời lượng và đóng gói WAV. |
| [VoiceRecorder.java](../src/main/java/com/dituvippro/audio/VoiceRecorder.java) | Thu âm từ micro để tạo tin nhắn thoại. |
| [VoicePlayer.java](../src/main/java/com/dituvippro/audio/VoicePlayer.java) | Giải mã và phát lại bản ghi âm của hội thoại. |
| [IncomingRing.java](../src/main/java/com/dituvippro/audio/IncomingRing.java) | Phát chuông cuộc gọi đến và dừng chuông khi đóng. |
| [AudioCallEngine.java](../src/main/java/com/dituvippro/audio/AudioCallEngine.java) | Thu và phát âm thanh cuộc gọi cá nhân, điều khiển micro và loa. |
| [GroupAudioCallEngine.java](../src/main/java/com/dituvippro/audio/GroupAudioCallEngine.java) | Thu và phát âm thanh khi nhiều người cùng tham gia cuộc gọi. |
| [GroupPcmMixer.java](../src/main/java/com/dituvippro/audio/GroupPcmMixer.java) | Trộn các khung PCM của nhiều người trước khi phát ra loa. |
| [LiveAudio.java](../src/main/java/com/dituvippro/audio/LiveAudio.java) | Thu hoặc phát âm thanh của buổi trực tiếp. |

### video · Camera

| File | Công dụng |
|---|---|
| [CameraStream.java](../src/main/java/com/dituvippro/video/CameraStream.java) | Tìm camera, mở luồng ghi hình và đọc từng khung hình. |

### model · Đối tượng dữ liệu

| File | Công dụng |
|---|---|
| [User.java](../src/main/java/com/dituvippro/model/User.java) | Dữ liệu tài khoản và hồ sơ người dùng. |
| [Social.java](../src/main/java/com/dituvippro/model/Social.java) | Các kiểu dữ liệu dùng chung cho truy vấn và kết quả của chức năng mạng xã hội. |
| [FriendRequest.java](../src/main/java/com/dituvippro/model/FriendRequest.java) | Lời mời kết bạn giữa hai tài khoản. |
| [Friendship.java](../src/main/java/com/dituvippro/model/Friendship.java) | Quan hệ bạn bè đã xác lập. |
| [Post.java](../src/main/java/com/dituvippro/model/Post.java) | Nội dung bài đăng, tác giả và thông tin liên quan. |
| [Comment.java](../src/main/java/com/dituvippro/model/Comment.java) | Dữ liệu bình luận dưới bài viết. |
| [Like.java](../src/main/java/com/dituvippro/model/Like.java) | Dữ liệu lượt thích. |
| [Notification.java](../src/main/java/com/dituvippro/model/Notification.java) | Loại thông báo, người nhận và trạng thái đã đọc. |
| [Conversation.java](../src/main/java/com/dituvippro/model/Conversation.java) | Thông tin cuộc trò chuyện cá nhân hoặc nhóm, tên hiển thị và tin gần nhất. |
| [Message.java](../src/main/java/com/dituvippro/model/Message.java) | Dữ liệu từng tin, gồm người gửi, hội thoại, nội dung và loại tin. |
| [FileInfo.java](../src/main/java/com/dituvippro/model/FileInfo.java) | Mã, tên, đường dẫn và thông tin mô tả tệp. |
| [ChatState.java](../src/main/java/com/dituvippro/model/ChatState.java) | Trạng thái chặn, tắt thông báo, quyền quản lý, thông báo ghim và tin ghim. |
| [GroupMember.java](../src/main/java/com/dituvippro/model/GroupMember.java) | Thông tin một thành viên và vai trò trong nhóm. |
| [GroupMemberRemovedEvent.java](../src/main/java/com/dituvippro/model/GroupMemberRemovedEvent.java) | Dữ liệu sự kiện một người bị đưa ra khỏi nhóm. |
| [Call.java](../src/main/java/com/dituvippro/model/Call.java) | Thông tin cuộc gọi và trạng thái. |
| [GroupCallSession.java](../src/main/java/com/dituvippro/model/GroupCallSession.java) | Thông tin phiên gọi nhóm và danh sách người tham gia. |
| [LiveRoom.java](../src/main/java/com/dituvippro/model/LiveRoom.java) | Thông tin phòng phát, cập nhật tương tác và dữ liệu khi vào phòng. |

### util · Tiện ích

| File | Công dụng |
|---|---|
| [SceneManager.java](../src/main/java/com/dituvippro/util/SceneManager.java) | Quản lý cửa sổ JavaFX, chuyển màn hình và hiển thị thông báo ngắn. |
| [Theme.java](../src/main/java/com/dituvippro/util/Theme.java) | Nạp và đổi giao diện sáng hoặc tối. |
| [ResourceLocator.java](../src/main/java/com/dituvippro/util/ResourceLocator.java) | Tìm tài nguyên khi chạy từ IDE hoặc từ JAR. |
| [AsyncErrors.java](../src/main/java/com/dituvippro/util/AsyncErrors.java) | Lấy thông báo lỗi dễ đọc từ tác vụ bất đồng bộ. |
| [TimeUtils.java](../src/main/java/com/dituvippro/util/TimeUtils.java) | Định dạng giờ, thời gian tương đối và lần hoạt động gần nhất. |
| [ImageUtils.java](../src/main/java/com/dituvippro/util/ImageUtils.java) | Chuyển dữ liệu ảnh Base64 thành ảnh, tạo avatar tròn và chọn màu theo tên. |
| [FileUtils.java](../src/main/java/com/dituvippro/util/FileUtils.java) | Giới hạn tệp đính kèm, nhận dạng loại tệp, tạo tên lưu và hiển thị dung lượng. |
| [VideoFiles.java](../src/main/java/com/dituvippro/util/VideoFiles.java) | Tìm FFmpeg, kiểm tra và chuyển video trước khi gửi hoặc đăng. |
| [Hashtags.java](../src/main/java/com/dituvippro/util/Hashtags.java) | Tách và bổ sung hashtag trong nội dung. |
| [PasswordUtils.java](../src/main/java/com/dituvippro/util/PasswordUtils.java) | Băm và kiểm tra mật khẩu bằng BCrypt. |
| [ChatFeedback.java](../src/main/java/com/dituvippro/util/ChatFeedback.java) | Chọn nội dung phản hồi tùy loại tin, biểu tượng hoặc thao tác nhóm. |
| [NotificationDisplayPolicy.java](../src/main/java/com/dituvippro/util/NotificationDisplayPolicy.java) | Quyết định khi nào hiện thông báo ngắn và nhận biết thông báo trùng. |
| [NotificationIdentity.java](../src/main/java/com/dituvippro/util/NotificationIdentity.java) | Tạo khóa nhận diện thông báo và kiểm tra lời mời nào còn thao tác được. |
| [ToastQueuePolicy.java](../src/main/java/com/dituvippro/util/ToastQueuePolicy.java) | Xếp hàng các thông báo ngắn để hiển thị lần lượt. |

## Kiểm thử và chạy demo

Các file dưới `src/test/java` phục vụ kiểm thử. Có thể tìm lớp kiểm thử theo tên chức năng và hậu tố `Test`.

| File | Mục đích |
|---|---|
| [AudioPeer.java](../src/test/java/com/dituvippro/demo/AudioPeer.java) | Chạy một đầu gửi, nhận âm thanh khi thử thiết bị. |
| [CheckFlows.java](../src/test/java/com/dituvippro/demo/CheckFlows.java) | Thử các luồng nghiệp vụ với nhiều tài khoản. |
| [DemoLauncher.java](../src/test/java/com/dituvippro/demo/DemoLauncher.java) | Điều phối môi trường demo và các bước kiểm tra. |
| [DemoServer.java](../src/test/java/com/dituvippro/demo/DemoServer.java) | Chạy máy chủ với cấu hình thử. |
| [MediaCheck.java](../src/test/java/com/dituvippro/demo/MediaCheck.java) | Kiểm tra truyền thông, video, cuộc gọi và phòng trực tiếp. |

- **audio** gồm [AudioFormatsTest](../src/test/java/com/dituvippro/audio/AudioFormatsTest.java), [GroupPcmMixerTest](../src/test/java/com/dituvippro/audio/GroupPcmMixerTest.java), [VoicePlayerTest](../src/test/java/com/dituvippro/audio/VoicePlayerTest.java).
- **client** gồm [ClientApplicationLauncherTest](../src/test/java/com/dituvippro/client/ClientApplicationLauncherTest.java), [ClientEventDispatcherTest](../src/test/java/com/dituvippro/client/ClientEventDispatcherTest.java).
- **controller** gồm [ChatTargetResolverTest](../src/test/java/com/dituvippro/controller/ChatTargetResolverTest.java), [GroupCallStatusTest](../src/test/java/com/dituvippro/controller/GroupCallStatusTest.java), [GroupMemberActionsTest](../src/test/java/com/dituvippro/controller/GroupMemberActionsTest.java), [MainControllerResourceLoadingTest](../src/test/java/com/dituvippro/controller/MainControllerResourceLoadingTest.java).
- **database** gồm [DatabaseSchemaInitializerTest](../src/test/java/com/dituvippro/database/DatabaseSchemaInitializerTest.java), [DBConnectionTest](../src/test/java/com/dituvippro/database/DBConnectionTest.java).
- **model** gồm [ConversationDisplayTest](../src/test/java/com/dituvippro/model/ConversationDisplayTest.java).
- **protocol** gồm [CallAudioFrameTest](../src/test/java/com/dituvippro/protocol/CallAudioFrameTest.java), [GroupCallProtocolTest](../src/test/java/com/dituvippro/protocol/GroupCallProtocolTest.java), [GroupMemberProtocolTest](../src/test/java/com/dituvippro/protocol/GroupMemberProtocolTest.java), [RealtimePacketsTest](../src/test/java/com/dituvippro/protocol/RealtimePacketsTest.java), [UnreadCountsResponseTest](../src/test/java/com/dituvippro/protocol/UnreadCountsResponseTest.java), [VoiceMessageRequestTest](../src/test/java/com/dituvippro/protocol/VoiceMessageRequestTest.java).
- **server** gồm [DirectCallsTest](../src/test/java/com/dituvippro/server/DirectCallsTest.java), [GroupCallPacketRouterTest](../src/test/java/com/dituvippro/server/GroupCallPacketRouterTest.java), [ServerConfigTest](../src/test/java/com/dituvippro/server/ServerConfigTest.java), [ServerMainTest](../src/test/java/com/dituvippro/server/ServerMainTest.java).
- **service** gồm [AvatarValidatorTest](../src/test/java/com/dituvippro/service/AvatarValidatorTest.java), [GroupCallRegistryTest](../src/test/java/com/dituvippro/service/GroupCallRegistryTest.java), [GroupConversationValidatorTest](../src/test/java/com/dituvippro/service/GroupConversationValidatorTest.java), [GroupMemberAdditionValidatorTest](../src/test/java/com/dituvippro/service/GroupMemberAdditionValidatorTest.java), [GroupMemberRemovalPolicyTest](../src/test/java/com/dituvippro/service/GroupMemberRemovalPolicyTest.java), [PostImageResponseTest](../src/test/java/com/dituvippro/service/PostImageResponseTest.java).
- **util** gồm [AsyncErrorsTest](../src/test/java/com/dituvippro/util/AsyncErrorsTest.java), [AttachmentPolicyTest](../src/test/java/com/dituvippro/util/AttachmentPolicyTest.java), [ChatFeedbackTest](../src/test/java/com/dituvippro/util/ChatFeedbackTest.java), [NotificationDisplayPolicyTest](../src/test/java/com/dituvippro/util/NotificationDisplayPolicyTest.java), [NotificationIdentityTest](../src/test/java/com/dituvippro/util/NotificationIdentityTest.java), [ResourceLocatorTest](../src/test/java/com/dituvippro/util/ResourceLocatorTest.java), [ToastQueuePolicyTest](../src/test/java/com/dituvippro/util/ToastQueuePolicyTest.java).
- **viewmodel** gồm [AuthViewModelTest](../src/test/java/com/dituvippro/viewmodel/AuthViewModelTest.java).
