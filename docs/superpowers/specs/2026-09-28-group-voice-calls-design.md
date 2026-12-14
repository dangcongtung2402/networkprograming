# Thiết kế gọi thoại nhóm và kick thành viên

## Mục tiêu

Bổ sung gọi thoại cho cuộc trò chuyện `GROUP` mà không thay đổi hành vi gọi 1–1 hiện có. Một thành viên có thể bắt đầu cuộc gọi từ phần đầu của khung chat nhóm; các thành viên khác đang trực tuyến nhận lời mời, tự quyết định tham gia hoặc từ chối, và có thể rời cuộc gọi riêng lẻ.

Tính năng hoàn tất khi:

- Chỉ thành viên của nhóm mới có thể bắt đầu hoặc tham gia cuộc gọi.
- Tất cả thành viên nhóm đang trực tuyến, trừ người gọi, nhận được một lời mời.
- Người chấp nhận nghe và nói được với tất cả người đã tham gia.
- Người từ chối hoặc rời đi không làm kết thúc phiên của người khác.
- Cuộc gọi kết thúc khi không còn người tham gia.
- Giao diện thể hiện tên nhóm, trạng thái cuộc gọi, thời lượng và số người đang tham gia.
- Chỉ chủ nhóm có thể kick thành viên; người bị kick mất quyền chat và bị loại khỏi cuộc gọi nhóm ngay lập tức.
- Gọi 1–1 tiếp tục hoạt động như trước.

## Phạm vi

### Có trong phiên bản này

- Gọi thoại nhóm trong một cuộc trò chuyện nhóm đã tồn tại.
- Mời các thành viên đang trực tuyến tại thời điểm bắt đầu cuộc gọi.
- Chấp nhận, từ chối, tham gia, rời cuộc gọi và kết thúc tự động.
- Micro, loa, thời lượng và số người tham gia.
- Trộn nhiều luồng PCM ở phía client để người dùng nghe được nhiều người nói đồng thời.
- Xử lý thành viên mất kết nối và dọn phiên gọi trên server.
- Phân quyền `OWNER`/`MEMBER`, xem danh sách thành viên và kick thành viên khỏi nhóm.
- Nâng cấp an toàn những nhóm đã tồn tại để thành viên được thêm đầu tiên trở thành chủ nhóm.

### Không thuộc phạm vi

- Gọi video, chia sẻ màn hình hoặc ghi âm cuộc gọi.
- Mời người không thuộc nhóm.
- Thêm thành viên vào lời mời sau khi cuộc gọi đã bắt đầu.
- Lưu lịch sử cuộc gọi nhóm vào cơ sở dữ liệu.
- Tham gia lại một cuộc gọi sau khi đã từ chối hoặc rời đi.
- Chuyển quyền chủ nhóm, nhiều quản trị viên hoặc thành viên tự rời nhóm.

## Kiến trúc

Server là điểm điều phối trung tâm. `GroupCallRegistry` giữ các phiên gọi đang hoạt động trong bộ nhớ theo `callId`, kèm `conversationId`, người khởi tạo, người được mời và người đã tham gia. Dữ liệu phiên là tạm thời và được xóa khi không còn người tham gia; bảng `calls` dành cho gọi 1–1 không thay đổi.

Âm thanh dùng mô hình fan-out: client gửi một khung PCM lên server với `callId`; server xác thực người gửi đang tham gia rồi chuyển khung đó đến tất cả người tham gia khác đang trực tuyến. Mỗi khung chuyển tiếp chứa `senderId` để client giữ hàng đợi riêng cho từng người nói và trộn mẫu PCM 16-bit trước khi phát.

Luồng gọi nhóm được tách khỏi gọi trực tiếp bằng DTO, loại packet và controller riêng. Cách tách này tránh làm thay đổi các điều kiện `receiverId`, trạng thái và lịch sử của gọi 1–1.

Quyền quản lý nhóm được lưu trên `conversation_members.role`. Người tạo nhóm nhận `OWNER`; người được thêm nhận `MEMBER`. Chủ nhóm là người duy nhất có thể kick và không thể kick chính mình.

## Giao thức mạng

Thêm các loại packet:

- `GROUP_CALL_START`: yêu cầu bắt đầu cuộc gọi với `conversationId`.
- `GROUP_CALL_INCOMING`: server gửi lời mời chứa thông tin phiên và nhóm.
- `GROUP_CALL_JOIN`: thành viên chấp nhận lời mời.
- `GROUP_CALL_REJECT`: thành viên từ chối lời mời.
- `GROUP_CALL_LEAVE`: một người rời phiên.
- `GROUP_CALL_STATE`: server phát trạng thái và danh sách ID đang tham gia.
- `GROUP_CALL_ENDED`: server báo phiên không còn hoạt động.
- `GROUP_CALL_AUDIO_FRAME`: vận chuyển khung PCM Base64.
- `GET_GROUP_MEMBERS`: trả danh sách thành viên cùng vai trò để hiển thị trong giao diện quản lý nhóm.
- `REMOVE_GROUP_MEMBER`: chủ nhóm yêu cầu kick một thành viên.
- `GROUP_MEMBER_REMOVED`: thông báo thời gian thực rằng một thành viên đã bị loại.

`GroupCallSignalRequest` chứa `callId` và `conversationId`. Với yêu cầu bắt đầu, `callId` bằng `0`; với các yêu cầu còn lại, cả hai giá trị phải dương.

`GroupCallSession` chứa:

- `callId`
- `conversationId`
- `groupName`
- `initiatorId`
- `participantIds`

`GroupCallAudioFrame` chứa `callId`, `senderId` và `audioBase64`. Client chỉ đặt `callId` và âm thanh; server luôn ghi đè `senderId` bằng ID đã xác thực trước khi chuyển tiếp. Khung sau khi giải mã phải có kích thước từ 1 đến 8.192 byte.

Tất cả packet phản hồi yêu cầu sử dụng `requestId` hiện có. Các packet cập nhật thời gian thực dùng `Packet.createEvent`.

`RemoveGroupMemberRequest` chứa `conversationId` và `userId`. Server lấy người thực hiện từ phiên đăng nhập, không nhận ID người thực hiện từ client.

`GroupMember` trả về từ `GET_GROUP_MEMBERS` chứa `userId`, `fullName`, `username`, `avatarPath`, `role` và `online`. Client quyết định hiển thị thao tác từ `role`, nhưng server vẫn kiểm tra lại quyền khi nhận yêu cầu.

## Vòng đời phiên gọi

### Bắt đầu

1. Client gửi `GROUP_CALL_START` với ID cuộc trò chuyện đang mở.
2. Server xác nhận cuộc trò chuyện là nhóm và người gửi là thành viên.
3. Nếu nhóm đã có phiên hoạt động, server trả về phiên đó để người gửi tham gia thay vì tạo phiên trùng.
4. Nếu chưa có, server tạo `callId`, thêm người gọi vào danh sách tham gia và gửi `GROUP_CALL_INCOMING` cho các thành viên khác đang trực tuyến.
5. Client người gọi mở giao diện và bắt đầu âm thanh ngay. Nếu đang một mình, trạng thái là “Đang chờ thành viên tham gia”.

### Tham gia và từ chối

- `GROUP_CALL_JOIN` chỉ thành công khi người dùng thuộc danh sách được mời, vẫn là thành viên nhóm và phiên còn hoạt động.
- Sau khi tham gia, server gửi `GROUP_CALL_STATE` cho toàn bộ người tham gia.
- `GROUP_CALL_REJECT` chỉ bỏ lời mời của người đó. Những người khác không bị ảnh hưởng.

### Truyền âm thanh

- Server chỉ chấp nhận khung âm thanh của người có mặt trong `participantIds`.
- Mỗi khung được gửi đến mọi người tham gia khác; người gửi không nhận lại tiếng của chính mình.
- Client bỏ qua khung sai `callId`, khung quá kích thước hoặc khung không giải mã được.
- Hàng đợi của một người nói có giới hạn; khi đầy, khung cũ nhất bị bỏ để độ trễ không tăng dần.
- Bộ trộn cộng các mẫu PCM 16-bit theo từng chu kỳ và chặn giá trị về khoảng `[-32768, 32767]` để tránh tràn số.

### Rời và mất kết nối

- `GROUP_CALL_LEAVE` xóa riêng người gửi khỏi danh sách tham gia rồi phát `GROUP_CALL_STATE`.
- Khi client ngắt kết nối, server thực hiện cùng thao tác rời cho mọi phiên của người đó.
- Nếu `participantIds` rỗng, server xóa phiên và gửi `GROUP_CALL_ENDED` cho các lời mời còn lại đang trực tuyến.
- Người khởi tạo không có quyền kết thúc cuộc gọi của người khác; họ rời đi giống một thành viên bình thường.

## Quyền nhóm và kick thành viên

### Dữ liệu và nâng cấp nhóm cũ

`conversation_members` bổ sung cột:

```sql
role ENUM('OWNER', 'MEMBER') NOT NULL DEFAULT 'MEMBER'
```

Khi tạo nhóm, bản ghi của người tạo có vai trò `OWNER`; các bản ghi còn lại là `MEMBER`. Server có bước nâng cấp idempotent khi khởi động DAO:

1. Thêm cột `role` nếu cơ sở dữ liệu cũ chưa có.
2. Với mỗi nhóm chưa có `OWNER`, chọn bản ghi `conversation_members` có `joined_at` sớm nhất; nếu bằng nhau thì chọn `id` nhỏ nhất.
3. Gán đúng một người đó thành `OWNER`.

Tệp SQL khởi tạo mới cũng chứa cột và vai trò tương ứng. Nâng cấp không xóa nhóm, tin nhắn hoặc thành viên hiện có.

### Luồng kick

1. Client chủ nhóm mở danh sách thành viên và chọn “Xóa khỏi nhóm”.
2. Client gửi `REMOVE_GROUP_MEMBER` với `conversationId` và `userId` mục tiêu.
3. Server xác nhận cuộc trò chuyện là nhóm, người thực hiện còn là `OWNER`, mục tiêu là `MEMBER`, mục tiêu khác người thực hiện và vẫn thuộc nhóm.
4. DAO xóa mục tiêu khỏi `conversation_members` trong transaction và dọn trạng thái đọc của họ trong `conversation_reads`.
5. Nếu mục tiêu đang ở cuộc gọi nhóm của cuộc trò chuyện đó, registry loại họ khỏi `invitedUserIds` và `participantIds`.
6. Server gửi `GROUP_MEMBER_REMOVED` cho toàn bộ thành viên còn lại và cho người bị kick. Packet dành cho người bị kick chứa `removedUserId` và `conversationId`, khiến client đóng chat/call của nhóm ngay lập tức.
7. Nếu cuộc gọi không còn người tham gia, áp dụng quy tắc kết thúc phiên bình thường; nếu vẫn còn người, phát `GROUP_CALL_STATE` mới.

Chủ nhóm không xuất hiện nút kick trên chính hàng của mình. Thành viên thường được xem danh sách nhưng không thấy thao tác kick.

## Server

`GroupCallRegistry` là thành phần thread-safe chịu trách nhiệm:

- Chỉ cho phép một phiên hoạt động trên mỗi `conversationId`.
- Sinh `callId` dương độc lập với bảng gọi trực tiếp.
- Theo dõi người được mời và người đã tham gia.
- Kiểm tra quyền gửi tín hiệu hoặc âm thanh.
- Trả về các ảnh chụp bất biến để `ClientHandler` phát packet mà không giữ khóa registry.
- Dọn người dùng khi mất kết nối.

`ClientHandler` xử lý các packet mới, dùng `ChatService` để kiểm tra nhóm và lấy danh sách thành viên, và dùng `OnlineUserManager` để fan-out tín hiệu/âm thanh. Không thực hiện ghi cơ sở dữ liệu cho phiên gọi nhóm.

`ChatService` và `MessageDAO` cung cấp thao tác lấy danh sách thành viên, đọc vai trò và xóa thành viên theo transaction. Quyền được kiểm tra lại ở service/DAO trong cùng luồng xử lý; trạng thái hiển thị trên client không được dùng làm bằng chứng phân quyền.

Để tránh xung đột ID với gọi trực tiếp trong cùng client, registry sinh ID từ vùng số dương bắt đầu ở `1_000_000_000`. Loại packet riêng là lớp phân biệt chính; vùng ID cao là lớp bảo vệ bổ sung.

## Client

### Khởi tạo từ chat

Nút gọi thoại luôn hiển thị khi đã chọn cuộc trò chuyện. Với `DIRECT`, controller giữ nguyên luồng `CALL_REQUEST`; với `GROUP`, controller gửi `GROUP_CALL_START` và chuyển `GroupCallSession` cho `MainController`.

### Hiển thị

Thêm `group-call.fxml` và `GroupCallController`. Giao diện dùng lớp phủ hiện tại, gồm:

- Tên nhóm.
- Dòng trạng thái/thời lượng.
- Nhãn số người đang tham gia.
- Nút tắt/bật micro, tắt/bật loa và rời cuộc gọi.
- Hai nút chấp nhận/từ chối khi là lời mời đến.

`MainController` lắng nghe `GROUP_CALL_INCOMING`. Nếu đang có cuộc gọi trực tiếp hoặc nhóm khác, client tự động gửi từ chối và hiện thông báo “Bạn đang trong một cuộc gọi khác”. Một thời điểm client chỉ mở một engine âm thanh.

### Quản lý thành viên

Phần đầu chat nhóm có nút “Thành viên”. Nút mở hộp thoại hiển thị avatar, tên, username và nhãn “Chủ nhóm”. Nếu người dùng hiện tại là chủ nhóm, mỗi `MEMBER` có nút “Xóa”; thao tác yêu cầu xác nhận trước khi gửi.

Khi nhận `GROUP_MEMBER_REMOVED`:

- Thành viên còn lại tải lại danh sách nhóm và số thành viên.
- Người bị kick xóa nhóm khỏi danh sách hội thoại, đóng phần chat nếu đang mở và hiện thông báo “Bạn đã bị xóa khỏi nhóm”.
- Nếu người bị kick đang ở cuộc gọi đó, client đóng engine âm thanh và lớp phủ cuộc gọi mà không gửi thêm yêu cầu rời.

### Âm thanh

`GroupAudioCallEngine` sở hữu micro, loa và `GroupPcmMixer`. Phần ghi âm dùng cùng định dạng `AudioFormats.callFormat()` và kích thước khung 3.200 byte như gọi trực tiếp. `GroupPcmMixer` giữ hàng đợi theo `senderId`, trộn theo chu kỳ phát và xóa hàng đợi khi tắt loa hoặc đóng cuộc gọi.

Các thao tác UI và cập nhật nhãn chạy trên JavaFX Application Thread. Việc bắt/phát âm thanh tiếp tục chạy trên daemon thread.

## Xử lý lỗi

- Không phải thành viên nhóm: server trả lỗi và không tạo phiên.
- Nhóm không tồn tại hoặc là chat trực tiếp: server trả lỗi rõ ràng.
- Không có thành viên khác trực tuyến: vẫn tạo phiên cho người gọi và hiển thị trạng thái chờ; người gọi có thể rời.
- Phiên đã kết thúc: thao tác tham gia/âm thanh bị từ chối; client đóng lớp phủ khi nhận `GROUP_CALL_ENDED`.
- Không mở được micro/loa: client gửi `GROUP_CALL_LEAVE`, đóng engine và hiển thị lỗi.
- Packet hoặc Base64 không hợp lệ: server bỏ packet, không làm ngắt kết nối của các thành viên khác.
- Lỗi gửi tới một client: server tiếp tục fan-out cho các client còn lại.
- Người không phải chủ nhóm gửi yêu cầu kick: server trả lỗi “Chỉ chủ nhóm mới có quyền xóa thành viên”.
- Chủ nhóm cố kick chính mình hoặc kick người không còn trong nhóm: server từ chối và không thay đổi dữ liệu.
- Người bị kick gửi tin nhắn, tham gia hoặc gửi âm thanh bằng dữ liệu cũ: kiểm tra thành viên/registry ở server từ chối yêu cầu.

## Bảo mật và giới hạn

- Không tin `senderId` do client gửi; server lấy ID từ phiên đăng nhập.
- Các thao tác bắt đầu, tham gia, từ chối và rời đều xác thực tư cách thành viên nhóm tại thời điểm xử lý; khung âm thanh được xác thực bằng danh sách người đã tham gia của registry để không truy vấn cơ sở dữ liệu theo từng khung.
- Chỉ người đã tham gia mới được gửi và nhận âm thanh.
- Giữ giới hạn 8.192 byte cho mỗi khung âm thanh để tránh packet quá lớn.
- Registry không giữ đối tượng `ClientHandler`, nhờ đó không giữ kết nối đã đóng trong bộ nhớ.
- Server không tin vai trò do client gửi; vai trò luôn được đọc từ cơ sở dữ liệu.

## Kiểm thử

### Đơn vị

- Registry tạo một phiên duy nhất cho cùng cuộc trò chuyện.
- Thành viên được mời tham gia, từ chối và rời đúng trạng thái.
- Người ngoài nhóm không thể tham gia hoặc gửi âm thanh.
- Mất kết nối xóa người dùng và kết thúc phiên khi người cuối cùng rời.
- DTO tín hiệu và khung âm thanh round-trip qua JSON.
- Khung rỗng, Base64 lỗi hoặc lớn hơn 8.192 byte bị từ chối.
- Bộ trộn PCM trộn đúng hai luồng, chặn tràn số và bỏ khung cũ khi hàng đợi đầy.
- Schema upgrader gán đúng một `OWNER` cho nhóm cũ và chạy lại không làm thay đổi kết quả.
- Chỉ `OWNER` kick được `MEMBER`; chủ nhóm không thể tự kick và thành viên thường không thể kick.
- Kick xóa tư cách thành viên, trạng thái đọc và quyền tham gia cuộc gọi.

### Tích hợp

- Hai client trong một nhóm bắt đầu, chấp nhận, trao đổi âm thanh và rời cuộc gọi.
- Ba client nhận cập nhật số người tham gia nhất quán.
- Thành viên từ chối không làm dừng phiên của người khác.
- Client ngắt mạng được loại khỏi phiên.
- Người bị kick trong lúc gọi bị đóng chat/call; những người còn lại tiếp tục gọi và nhận đúng số người tham gia.
- Người bị kick không thể đọc tin nhắn mới, gửi tin nhắn hoặc tham gia lại cuộc gọi bằng packet cũ.
- Gọi trực tiếp vẫn qua toàn bộ kiểm thử hiện có.

### Xác minh giao diện

- Nút gọi xuất hiện ở cả chat trực tiếp và nhóm.
- Lời mời đến hiển thị đúng tên nhóm.
- Trạng thái chờ, đang gọi và thời lượng chuyển đúng.
- Đóng lớp phủ giải phóng micro, loa và tất cả subscription thời gian thực.
- Danh sách thành viên chỉ hiển thị nút kick cho chủ nhóm và không hiển thị trên chính chủ nhóm.

