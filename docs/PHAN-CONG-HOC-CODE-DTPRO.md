# DTPRO Social · Phân công đọc code và ôn bảo vệ

**Đặng Công Tùng (24IT300)** phụ trách tin nhắn, nhóm và cuộc gọi. **Huỳnh Diệp (24IT039)** phụ trách tài khoản, mạng xã hội và livestream. Mỗi bạn học cả giao diện, đường truyền, xử lý tại máy chủ và dữ liệu của chức năng mình nhận.

Đây là phân công học và thuyết trình đề xuất. Số dòng chỉ giúp ước lượng lượng code cần đọc, không dùng để tính công sức đã đóng góp.

| Phạm vi | Tệp Java | Dòng | Thời gian đề xuất cho mỗi bạn |
|---|---:|---:|---|
| Tùng đọc chính | 48 | 5.092 | 4 buổi × 45 phút |
| Diệp đọc chính | 56 | 5.313 | 4 buổi × 45 phút |
| Cả hai cùng đọc | 27 | 3.880 | 45 phút nền tảng và 30 phút hỏi chéo |

## Cùng học trước khi chia phần

Mỗi bạn tự vẽ lại đường đi của một gói tin. Trong IntelliJ, nhấn **Ctrl+N** tìm lớp, **Ctrl+F** tìm tên hàm, **Ctrl+F8** đặt điểm dừng và **F9** chạy tiếp. Khi thử hai máy khách, chọn chế độ tạm dừng **Thread** để tránh dừng toàn bộ máy chủ.

1. **Máy chủ khởi động.** Từ [ServerMain](../src/main/java/com/dituvippro/server/ServerMain.java) sang [ServerManager.start](../src/main/java/com/dituvippro/server/ServerManager.java#L25), tìm lệnh khởi tạo MySQL, mở socket TLS, chờ kết nối bằng `accept()` và giao mỗi kết nối cho `ClientHandler` qua nhóm luồng.
2. **Máy khách kết nối.** Đọc [NetworkClient.connect](../src/main/java/com/dituvippro/client/NetworkClient.java#L53) và [SecureTransport.connect](../src/main/java/com/dituvippro/protocol/SecureTransport.java#L69). Chỉ ra chỗ kiểm tra chứng chỉ máy chủ và giải thích vì sao kết nối thành công vẫn cần đăng nhập.
3. **Máy chủ xử lý.** Mở [ClientHandler.run](../src/main/java/com/dituvippro/server/ClientHandler.java#L59). Mỗi dòng UTF-8 chứa một gói JSON. Theo `handleRawJsonPacket` đến `dispatchPacket`. Tìm chỗ kiểm tra `authenticatedUserId` và chọn nhánh theo [PacketType](../src/main/java/com/dituvippro/protocol/PacketType.java).
4. **Giao diện nhận kết quả.** Tại [NetworkClient.handleIncomingPacket](../src/main/java/com/dituvippro/client/NetworkClient.java#L109), đối chiếu `requestId` với `pendingRequests`. Phản hồi hoàn tất yêu cầu đang chờ. Sự kiện từ máy chủ đi qua [ClientEventDispatcher.dispatch](../src/main/java/com/dituvippro/client/ClientEventDispatcher.java#L46) và được đưa lên luồng JavaFX.

**Bài chung.** Tùng gửi một tin cho Diệp. Tùng chỉ ra phản hồi `SEND_MESSAGE` trên máy mình. Diệp chỉ ra sự kiện `NEW_MESSAGE` trên máy nhận. Đổi vai rồi giải thích vì sao TCP cần quy ước tách từng gói JSON.

## Đặng Công Tùng · Tin nhắn, nhóm và cuộc gọi

Bắt đầu từ [chat.fxml](../src/main/resources/fxml/chat.fxml). Với [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java), đọc từng hàm theo bảng dưới. Mỗi buổi dành 20 phút lần theo code, 15 phút thử hai tài khoản và 10 phút tự giải thích.

| Buổi | Lần theo code theo thứ tự | Bài thực hành và kết quả cần giải thích |
|---|---|---|
| 1. Chat cá nhân | [onSendMessage](../src/main/java/com/dituvippro/controller/ChatController.java#L666) → [handleSendMessage](../src/main/java/com/dituvippro/server/ClientHandler.java#L725) → `ChatService.sendMessage` → `MessageDAO.saveMessage` → `OnlineUserManager` → `MessageBubble` | Gửi khi người nhận ngoại tuyến, cho họ đăng nhập rồi mở hội thoại. Phân biệt **đã gửi**, **đã nhận**, **đã xem**. Tìm các gói `CHAT_TYPING`, `MESSAGE_DELIVERED`, `MESSAGE_SEEN`. |
| 2. Thao tác trên tin và nhóm | `ChatTools.menu` → [CHAT_ACTION](../src/main/java/com/dituvippro/server/ClientHandler.java#L239) → `ChatExtras.action`. Sau đó đọc `GroupManagement.apply` và [handleRemoveGroupMember](../src/main/java/com/dituvippro/server/ClientHandler.java#L972). | Sửa, thả cảm xúc, ghim rồi thu hồi. So sánh quyền chủ nhóm, quản trị viên, thành viên. Giải thích vì sao mời một người ra làm mất hiệu lực liên kết cũ, còn xóa nhóm ảnh hưởng tất cả. |
| 3. Tệp và ghi âm | `onAttachFile` / `onSendVoice` → `sendFileMessage` / `sendRecording` → `FileService` → `FileDAO` → [handleDownloadFile](../src/main/java/com/dituvippro/server/ClientHandler.java#L840) → `MediaDownloadClient` / `VoicePlayer` | Gửi ảnh hoặc tệp và một tin thoại. Xác định nơi lưu tệp, nơi lưu mã tệp, cách kiểm tra quyền tải. Phân biệt bản ghi WAV với khung âm thanh đang gọi. |
| 4. Gọi thoại và video | [initiate](../src/main/java/com/dituvippro/controller/ChatController.java#L927) → [handleCallSignaling](../src/main/java/com/dituvippro/server/ClientHandler.java#L890) → `DirectCalls.signal/allowed`. Với nhóm, đọc `handleGroupCallSignal` → `GroupCallRegistry.end`. Xem thêm `CallVideoPane`, `CameraStream`, `GroupPcmMixer`. | Thử từ chối và nhận cuộc gọi. Khi gọi nhóm, một người đã tham gia bấm kết thúc. Chỉ ra chỗ máy chủ dừng chuyển khung hình và thông báo tới các thành viên khác. |

**Bảng cần nắm** gồm `conversations`, `conversation_members`, `messages`, `conversation_reads`, `message_reactions`, `files`, `calls` và `user_blocks`. Giải thích được quan hệ giữa `conversation_id`, `sender_id`, `file_id` và quyền xem tin.

**Câu hỏi tự kiểm tra**

- Vì sao người nhận có thể nhận tin khi chưa mở màn hình chat? Tìm listener trong `MainController` và phần cập nhật của `ChatController`.
- Nếu người dùng sửa giao diện để hiện nút quản trị, máy chủ còn kiểm tra gì? Đọc `GroupMemberRemovalPolicy` và câu SQL trong `MessageDAO.removeGroupMemberAsOwner`.
- Tại sao một người từ chối lời mời khác với một người đang tham gia bấm kết thúc? So sánh `GroupCallRegistry.reject` và `end`.

## Huỳnh Diệp · Tài khoản, mạng xã hội và livestream

Bắt đầu từ [login.fxml](../src/main/resources/fxml/login.fxml), sau đó mở [feed.fxml](../src/main/resources/fxml/feed.fxml). Mỗi buổi cũng dành 20 phút đọc, 15 phút thực hành và 10 phút tự giải thích.

| Buổi | Lần theo code theo thứ tự | Bài thực hành và kết quả cần giải thích |
|---|---|---|
| 1. Đăng nhập và hồ sơ | [LoginController.onLogin](../src/main/java/com/dituvippro/controller/LoginController.java#L118) → [handleLogin](../src/main/java/com/dituvippro/server/ClientHandler.java#L430) → `AuthService.login` → `UserDAO`, `SessionDAO` → `ClientSession`. Xem thêm `ProfileController`. | Kiểm tra kết nối, đăng nhập sai rồi đúng. Giải thích sự khác nhau giữa tài khoản, phiên đăng nhập và trạng thái trực tuyến. Tìm chỗ cấp lại hoặc thu hồi phiên. |
| 2. Bạn bè và quyền riêng tư | `FriendsController` → `FriendService` → `FriendDAO`. Với theo dõi, đọc `FollowRequests` → [SocialService.handle](../src/main/java/com/dituvippro/service/SocialService.java#L62) → `FollowDAO` → `NotificationDAO`. | Bật tài khoản riêng tư, yêu cầu theo dõi rồi duyệt. So sánh quan hệ bạn bè và theo dõi. Giải thích khi nào người còn lại được thấy bài và nhận thông báo. |
| 3. Bài viết, hashtag và Story | [Composer.showForm](../src/main/java/com/dituvippro/controller/Composer.java#L60) → `Hashtags` / `VideoFiles.prepare` → [handleCreatePost](../src/main/java/com/dituvippro/server/ClientHandler.java#L626) → `PostDAO.page/visible/topics` → `FeedController` → `PostCard`. Xem `StoryBar`, `SocialDAO.stories`. | Đăng bài có hashtag tiếng Việt, tìm trong Khám phá, bình luận và đăng lại. So sánh bài công khai với bài giới hạn. Chỉ ra điều kiện 24 giờ của Story và quyền xem khi mở liên kết. |
| 4. Livestream | `LiveController`, `LiveShelf` → [LIVE_CONTROL](../src/main/java/com/dituvippro/server/ClientHandler.java#L192) → [LiveRooms](../src/main/java/com/dituvippro/server/LiveRooms.java) → `LiveAccess.audience` → `LiveChatPane`, `LiveShare`. Theo riêng `relay` để hiểu đường đi của hình và âm thanh. | Mở live, xem thẻ trên Trang chủ, gửi bình luận, thả tim và mời bạn. Chỉ ra ai được xem, khi nào lời mời cấp quyền và điều gì xảy ra khi chủ phòng ngắt kết nối. |

**Bảng cần nắm** gồm `users`, `dt_sessions`, `friend_requests`, `friendships`, `follows`, `follow_requests`, `posts`, `post_media`, `comments`, các bảng lượt thích, `saved_posts`, `stories`, `story_views` và `notifications`. Trạng thái phòng live và tối đa 60 bình luận gần nhất nằm trong bộ nhớ máy chủ.

**Câu hỏi tự kiểm tra**

- Vì sao biết mã bài viết vẫn có thể tải ảnh thất bại? Theo `handleGetPostImage` và `PostDAO.visible`.
- Vì sao người theo dõi thấy live khi đang mở Trang chủ? Theo `LIVE_FEED` → `LiveShelf.refresh` → yêu cầu danh sách phòng.
- Chia sẻ liên kết khác mời khách thế nào? So sánh `LiveRooms.verifyShare`, `guestAllowed` và `invited`.

## Ôn chéo và demo chung trong 30 phút

| Thời gian | Tùng | Diệp |
|---|---|---|
| 0–10 phút | Gửi tin và giải thích máy chủ lưu tin, báo nhận | Mở hội thoại, giải thích sự kiện cập nhật giao diện phía nhận |
| 10–20 phút | Nhận lời mời qua chat, mở live, bình luận và thả tim | Phát live, gửi lời mời, trả lời bình luận rồi kết thúc phòng |
| 20–30 phút | Tự trình bày lại quyền xem live của Diệp | Tự trình bày lại luồng gửi tin và kết thúc cuộc gọi của Tùng |

**Tiêu chí hoàn thành.** Mỗi bạn có thể tự mở đúng hàm trong IntelliJ, nêu loại gói tin, chỉ ra điểm kiểm tra quyền, cho biết dữ liệu được lưu ở đâu và làm thử một tình huống bị từ chối.

Dùng [hướng dẫn chạy thử riêng](DTPRO-PHASE-01.md) khi thực hành thay đổi quyền, chặn hoặc xóa nhóm. Đọc [CheckFlows](../src/test/java/com/dituvippro/demo/CheckFlows.java) cho đăng nhập, quyền xem và hội thoại. Đọc [MediaCheck](../src/test/java/com/dituvippro/demo/MediaCheck.java) cho cuộc gọi, video, nhóm và livestream. Đối chiếu [lược đồ SQL](../src/main/resources/database/dituvippro.sql) với [DatabaseSchemaInitializer](../src/main/java/com/dituvippro/database/DatabaseSchemaInitializer.java) để thấy các cột được thêm khi khởi động.

## Tra cứu toàn bộ tệp Java

Danh sách bên dưới bao phủ `src/main/java`. Phần chung được chia theo luồng khi thuyết trình. Ví dụ Tùng đọc nhánh `SEND_MESSAGE` trong `ClientHandler`, Diệp đọc nhánh `LIVE_CONTROL`. Hai bạn cùng nắm cách máy chủ đọc và phân phối gói tin.

### Tùng · 48 tệp

- **audio** [AudioCallEngine](../src/main/java/com/dituvippro/audio/AudioCallEngine.java), [AudioDevices](../src/main/java/com/dituvippro/audio/AudioDevices.java), [AudioFormats](../src/main/java/com/dituvippro/audio/AudioFormats.java), [GroupAudioCallEngine](../src/main/java/com/dituvippro/audio/GroupAudioCallEngine.java), [GroupPcmMixer](../src/main/java/com/dituvippro/audio/GroupPcmMixer.java), [IncomingRing](../src/main/java/com/dituvippro/audio/IncomingRing.java), [VoicePlayer](../src/main/java/com/dituvippro/audio/VoicePlayer.java), [VoiceRecorder](../src/main/java/com/dituvippro/audio/VoiceRecorder.java)
- **client** [MediaDownloadClient](../src/main/java/com/dituvippro/client/MediaDownloadClient.java)
- **component** [CallVideoPane](../src/main/java/com/dituvippro/component/CallVideoPane.java), [ConversationCell](../src/main/java/com/dituvippro/component/ConversationCell.java), [MessageBubble](../src/main/java/com/dituvippro/component/MessageBubble.java)
- **controller** [CallController](../src/main/java/com/dituvippro/controller/CallController.java), [ChatController](../src/main/java/com/dituvippro/controller/ChatController.java), [ChatTargetResolver](../src/main/java/com/dituvippro/controller/ChatTargetResolver.java), [ChatTools](../src/main/java/com/dituvippro/controller/ChatTools.java), [GroupCallController](../src/main/java/com/dituvippro/controller/GroupCallController.java), [GroupCallStatus](../src/main/java/com/dituvippro/controller/GroupCallStatus.java), [GroupMemberActions](../src/main/java/com/dituvippro/controller/GroupMemberActions.java)
- **database** [CallDAO](../src/main/java/com/dituvippro/database/CallDAO.java), [ChatExtras](../src/main/java/com/dituvippro/database/ChatExtras.java), [FileDAO](../src/main/java/com/dituvippro/database/FileDAO.java), [GroupManagement](../src/main/java/com/dituvippro/database/GroupManagement.java), [MessageDAO](../src/main/java/com/dituvippro/database/MessageDAO.java)
- **model** [Call](../src/main/java/com/dituvippro/model/Call.java), [ChatState](../src/main/java/com/dituvippro/model/ChatState.java), [Conversation](../src/main/java/com/dituvippro/model/Conversation.java), [FileInfo](../src/main/java/com/dituvippro/model/FileInfo.java), [GroupCallSession](../src/main/java/com/dituvippro/model/GroupCallSession.java), [GroupMember](../src/main/java/com/dituvippro/model/GroupMember.java), [GroupMemberRemovedEvent](../src/main/java/com/dituvippro/model/GroupMemberRemovedEvent.java), [Message](../src/main/java/com/dituvippro/model/Message.java)
- **protocol** [ChatMessageRequests](../src/main/java/com/dituvippro/protocol/ChatMessageRequests.java), [RealtimePackets](../src/main/java/com/dituvippro/protocol/RealtimePackets.java), [VideoFrame](../src/main/java/com/dituvippro/protocol/VideoFrame.java)
- **server** [DirectCalls](../src/main/java/com/dituvippro/server/DirectCalls.java), [GroupCallPacketRouter](../src/main/java/com/dituvippro/server/GroupCallPacketRouter.java), [OnlineUserManager](../src/main/java/com/dituvippro/server/OnlineUserManager.java)
- **service** [CallService](../src/main/java/com/dituvippro/service/CallService.java), [ChatService](../src/main/java/com/dituvippro/service/ChatService.java), [FileService](../src/main/java/com/dituvippro/service/FileService.java), [GroupCallRegistry](../src/main/java/com/dituvippro/service/GroupCallRegistry.java), [GroupConversationValidator](../src/main/java/com/dituvippro/service/GroupConversationValidator.java), [GroupMemberAdditionValidator](../src/main/java/com/dituvippro/service/GroupMemberAdditionValidator.java), [GroupMemberRemovalPolicy](../src/main/java/com/dituvippro/service/GroupMemberRemovalPolicy.java)
- **util** [ChatFeedback](../src/main/java/com/dituvippro/util/ChatFeedback.java), [FileUtils](../src/main/java/com/dituvippro/util/FileUtils.java)
- **video** [CameraStream](../src/main/java/com/dituvippro/video/CameraStream.java)

### Diệp · 56 tệp

- **audio** [LiveAudio](../src/main/java/com/dituvippro/audio/LiveAudio.java)
- **component** [AvatarView](../src/main/java/com/dituvippro/component/AvatarView.java), [NotificationCell](../src/main/java/com/dituvippro/component/NotificationCell.java), [PhotoView](../src/main/java/com/dituvippro/component/PhotoView.java), [PostCard](../src/main/java/com/dituvippro/component/PostCard.java), [StoryBar](../src/main/java/com/dituvippro/component/StoryBar.java), [UserCard](../src/main/java/com/dituvippro/component/UserCard.java), [VideoView](../src/main/java/com/dituvippro/component/VideoView.java)
- **controller** [Composer](../src/main/java/com/dituvippro/controller/Composer.java), [FeedController](../src/main/java/com/dituvippro/controller/FeedController.java), [FollowRequests](../src/main/java/com/dituvippro/controller/FollowRequests.java), [FriendsController](../src/main/java/com/dituvippro/controller/FriendsController.java), [LiveChatPane](../src/main/java/com/dituvippro/controller/LiveChatPane.java), [LiveController](../src/main/java/com/dituvippro/controller/LiveController.java), [LiveShare](../src/main/java/com/dituvippro/controller/LiveShare.java), [LiveShelf](../src/main/java/com/dituvippro/controller/LiveShelf.java), [LoginController](../src/main/java/com/dituvippro/controller/LoginController.java), [NotificationController](../src/main/java/com/dituvippro/controller/NotificationController.java), [ProfileController](../src/main/java/com/dituvippro/controller/ProfileController.java), [RegisterController](../src/main/java/com/dituvippro/controller/RegisterController.java), [SettingsController](../src/main/java/com/dituvippro/controller/SettingsController.java)
- **database** [CommentDAO](../src/main/java/com/dituvippro/database/CommentDAO.java), [FollowDAO](../src/main/java/com/dituvippro/database/FollowDAO.java), [FriendDAO](../src/main/java/com/dituvippro/database/FriendDAO.java), [LiveAccess](../src/main/java/com/dituvippro/database/LiveAccess.java), [NotificationDAO](../src/main/java/com/dituvippro/database/NotificationDAO.java), [PostDAO](../src/main/java/com/dituvippro/database/PostDAO.java), [SessionDAO](../src/main/java/com/dituvippro/database/SessionDAO.java), [SocialDAO](../src/main/java/com/dituvippro/database/SocialDAO.java), [UserDAO](../src/main/java/com/dituvippro/database/UserDAO.java)
- **model** [Comment](../src/main/java/com/dituvippro/model/Comment.java), [FriendRequest](../src/main/java/com/dituvippro/model/FriendRequest.java), [Friendship](../src/main/java/com/dituvippro/model/Friendship.java), [Like](../src/main/java/com/dituvippro/model/Like.java), [LiveRoom](../src/main/java/com/dituvippro/model/LiveRoom.java), [Notification](../src/main/java/com/dituvippro/model/Notification.java), [Post](../src/main/java/com/dituvippro/model/Post.java), [Social](../src/main/java/com/dituvippro/model/Social.java), [User](../src/main/java/com/dituvippro/model/User.java)
- **server** [LiveRooms](../src/main/java/com/dituvippro/server/LiveRooms.java)
- **service** [AuthService](../src/main/java/com/dituvippro/service/AuthService.java), [AvatarValidator](../src/main/java/com/dituvippro/service/AvatarValidator.java), [FriendService](../src/main/java/com/dituvippro/service/FriendService.java), [NotificationService](../src/main/java/com/dituvippro/service/NotificationService.java), [PostService](../src/main/java/com/dituvippro/service/PostService.java), [SocialService](../src/main/java/com/dituvippro/service/SocialService.java), [UserService](../src/main/java/com/dituvippro/service/UserService.java)
- **util** [Hashtags](../src/main/java/com/dituvippro/util/Hashtags.java), [ImageUtils](../src/main/java/com/dituvippro/util/ImageUtils.java), [NotificationDisplayPolicy](../src/main/java/com/dituvippro/util/NotificationDisplayPolicy.java), [NotificationIdentity](../src/main/java/com/dituvippro/util/NotificationIdentity.java), [PasswordUtils](../src/main/java/com/dituvippro/util/PasswordUtils.java), [ToastQueuePolicy](../src/main/java/com/dituvippro/util/ToastQueuePolicy.java), [VideoFiles](../src/main/java/com/dituvippro/util/VideoFiles.java)
- **viewmodel** [AuthViewModel](../src/main/java/com/dituvippro/viewmodel/AuthViewModel.java), [FeedViewModel](../src/main/java/com/dituvippro/viewmodel/FeedViewModel.java)

### Cả hai · 27 tệp

- **client** [ClientApplication](../src/main/java/com/dituvippro/client/ClientApplication.java), [ClientEventDispatcher](../src/main/java/com/dituvippro/client/ClientEventDispatcher.java), [ClientSession](../src/main/java/com/dituvippro/client/ClientSession.java), [DiTuVipproApplication](../src/main/java/com/dituvippro/client/DiTuVipproApplication.java), [Launcher](../src/main/java/com/dituvippro/client/Launcher.java), [NetworkClient](../src/main/java/com/dituvippro/client/NetworkClient.java), [SocialClient](../src/main/java/com/dituvippro/client/SocialClient.java)
- **component** [EmptyStateView](../src/main/java/com/dituvippro/component/EmptyStateView.java), [Ui](../src/main/java/com/dituvippro/component/Ui.java)
- **controller** [DisposableController](../src/main/java/com/dituvippro/controller/DisposableController.java), [MainController](../src/main/java/com/dituvippro/controller/MainController.java)
- **database** [DBConnection](../src/main/java/com/dituvippro/database/DBConnection.java), [DatabaseSchemaInitializer](../src/main/java/com/dituvippro/database/DatabaseSchemaInitializer.java)
- **protocol** [Packet](../src/main/java/com/dituvippro/protocol/Packet.java), [PacketType](../src/main/java/com/dituvippro/protocol/PacketType.java), [Request](../src/main/java/com/dituvippro/protocol/Request.java), [Response](../src/main/java/com/dituvippro/protocol/Response.java), [SecureTransport](../src/main/java/com/dituvippro/protocol/SecureTransport.java)
- **server** [ClientHandler](../src/main/java/com/dituvippro/server/ClientHandler.java), [ServerConfig](../src/main/java/com/dituvippro/server/ServerConfig.java), [ServerMain](../src/main/java/com/dituvippro/server/ServerMain.java), [ServerManager](../src/main/java/com/dituvippro/server/ServerManager.java)
- **util** [AsyncErrors](../src/main/java/com/dituvippro/util/AsyncErrors.java), [ResourceLocator](../src/main/java/com/dituvippro/util/ResourceLocator.java), [SceneManager](../src/main/java/com/dituvippro/util/SceneManager.java), [Theme](../src/main/java/com/dituvippro/util/Theme.java), [TimeUtils](../src/main/java/com/dituvippro/util/TimeUtils.java)
