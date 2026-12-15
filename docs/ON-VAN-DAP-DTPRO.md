# DTPRO Social · Ôn vấn đáp Lập trình mạng

**Mở đầu 20 giây** — “Nhóm em xây dựng mạng xã hội desktop bằng JavaFX theo mô hình Client–Server. Mỗi client kết nối tới server bằng TCP có TLS. Server xác thực, kiểm tra quyền rồi lưu dữ liệu hoặc chuyển tiếp tới người nhận. Điểm khác nhau giữa chat, gọi nhóm và Live là ai được gửi, ai được nhận và dữ liệu nào cần lưu.”

| Tình huống | Ai gửi và ai nhận? | Server giữ gì? |
|---|---|---|
| Chat nhóm | Thành viên gửi, các thành viên khác đang online nhận ngay | Tin nhắn trong CSDL để người offline đọc sau |
| Gọi 1–1 | Hai người trong phiên đã chấp nhận gửi cho nhau | Phiên trong RAM và lịch sử cuộc gọi trong CSDL |
| Gọi nhóm | Mỗi người đã vào gửi cho những người còn lại đã vào | Danh sách được mời và đang tham gia tách riêng |
| Live | Chủ phòng phát hình và tiếng, người xem có thể bình luận và thả tim | Phòng, lượt tim và tối đa 60 bình luận gần nhất trong RAM |

## 1. Live xuất hiện trên Trang chủ như thế nào?

1. A bấm phát. Client gửi `LIVE_CONTROL` với thao tác `start`. Server tạo phòng và xác định người được xem từ bạn bè, người theo dõi, loại trừ quan hệ chặn.
2. Server gửi `LIVE_FEED` để các máy liên quan tải lại danh sách phòng. B thấy thẻ Live trên Trang chủ. **B chưa nhận video ở bước này.**
3. B bấm xem, gửi `join`. Server kiểm tra quyền, thêm B vào `viewers`. B lấy lịch sử bình luận qua `history`.
4. A gửi ảnh JPEG qua `LIVE_FRAME` và âm thanh PCM qua `LIVE_AUDIO`. Server kiểm tra A là chủ phòng và gửi từng bản đến những người đang xem.
5. B gửi `comment` hoặc `heart`. Server cập nhật trạng thái rồi đẩy `LIVE_UPDATE` cho A và người xem. Chia sẻ qua hội thoại có kiểm tra quyền mời.
6. B rời thì A vẫn phát. A dừng hoặc mất kết nối thì server đóng phòng, gửi `LIVE_ENDED` và làm mới danh sách.

**Ví dụ** — Có 100 người đủ quyền, 5 người bấm xem. Server chỉ chuyển mỗi khung hình tới 5 người. Nếu luồng vào là 1 Mb/s thì đầu ra xấp xỉ 5 Mb/s, bỏ qua phần phụ trội của giao thức.

Đọc [quyền xem](../src/main/java/com/dituvippro/database/LiveAccess.java#L8) · [điều khiển phòng](../src/main/java/com/dituvippro/server/LiveRooms.java#L133) · [chuyển tiếp](../src/main/java/com/dituvippro/server/LiveRooms.java#L212).

## 2. Cuộc gọi thoại và video 1–1

**Thiết lập** — A gửi `CALL_REQUEST`. Server kiểm tra người nhận và quan hệ chặn, tạo `callId`. B offline thì ghi nhận cuộc gọi nhỡ. B online thì nhận `CALL_INCOMING` và đổ chuông. Chỉ B có quyền chấp nhận hoặc từ chối lời gọi này.

**Truyền hai chiều** — Sau `CALL_ACCEPT`, mic thu PCM → chia khối → mã hóa biểu diễn Base64 trong JSON → `CALL_AUDIO_FRAME` → server kiểm tra phiên và cặp người dùng → B giải mã, phát ra loa. B nói thì luồng đi ngược lại. Cuộc gọi video thêm camera → FFmpeg → JPEG → `CALL_VIDEO_FRAME` → màn hình bên kia.

**Kết thúc** — Một bên gửi `CALL_END`. Server gỡ phiên và báo bên kia dừng. Gói đến trễ không còn phiên hợp lệ để chuyển tiếp.

**Nếu hỏi tính băng thông** — PCM 16.000 mẫu/giây × 16 bit × 1 kênh = 256 kbit/s mỗi chiều trước Base64. Một khối đầy 3.200 byte tương ứng 100 ms âm thanh. Độ trễ thực tế còn phụ thuộc mạng, bộ đệm và xử lý.

Đọc [nhận yêu cầu gọi](../src/main/java/com/dituvippro/server/ClientHandler.java#L890) · [kiểm tra phiên](../src/main/java/com/dituvippro/server/DirectCalls.java#L18) · [thu phát tiếng](../src/main/java/com/dituvippro/audio/AudioCallEngine.java).

## 3. Gọi nhóm có gì khác?

- `GROUP_CALL_START` → kiểm tra thành viên và người đủ điều kiện → tạo phiên → gửi `GROUP_CALL_INCOMING`. Người nhận lời mời phải gửi `GROUP_CALL_JOIN` mới vào danh sách tham gia.
- A, B, C đã vào, D còn đổ chuông. Khi A nói, server chỉ chuyển âm thanh cho B và C. Máy nghe dùng `GroupPcmMixer` để trộn tiếng nhiều người. Video nhóm dùng `GROUP_VIDEO`.
- **Bấm kết thúc** gửi `GROUP_CALL_LEAVE`. Trong bản này, server gọi `end()` và gửi `GROUP_CALL_ENDED` cho cả phòng. **Rớt mạng** đi qua `disconnect()`, gỡ người mất kết nối và giữ phòng nếu vẫn còn người tham gia.

Đọc [nhánh kết thúc](../src/main/java/com/dituvippro/server/ClientHandler.java#L1048) · [xử lý mất kết nối và chọn người nhận](../src/main/java/com/dituvippro/service/GroupCallRegistry.java#L121).

## 4. Tạo nhóm, phân quyền và nhắn tin

- **Tạo nhóm** — `CREATE_GROUP_CONVERSATION` → server tạo hội thoại và ghi thành viên, vai trò vào `conversation_members` → báo cập nhật cho các máy liên quan.
- **Quản lý** — Chủ nhóm phân quyền, chuyển quyền hoặc xóa nhóm. Quản trị viên có thể đổi tên, ảnh nhóm và mời hoặc loại thành viên thường. Khi loại một người, server kiểm tra vai trò, gỡ tư cách thành viên và vô hiệu hóa liên kết mời cũ. Tắt thông báo chỉ áp dụng cho người chọn.
- **Gửi tin** — A gửi `SEND_MESSAGE` → server kiểm tra quyền → lưu MySQL → phản hồi A → đẩy `NEW_MESSAGE` tới thành viên online. Người offline mở lại lịch sử bằng `GET_MESSAGES`.
- **Trạng thái** — Đã gửi khi server lưu thành công. Đã nhận khi ứng dụng bên nhận xác nhận. Đã xem khi người nhận mở hội thoại và gửi xác nhận xem. Với nhóm, nhãn đã xem chưa chứng minh tất cả đã đọc.
- **Tương tác** — `CHAT_TYPING` báo đang nhập tạm thời. Sửa, thu hồi, thả cảm xúc và ghim đi qua `CHAT_ACTION`, sau đó server phát `MESSAGE_CHANGED`.
- **Tệp và ghi âm** — Tệp nằm trên ổ đĩa, CSDL lưu thông tin tệp và tin nhắn tham chiếu `fileId`. Server kiểm tra quyền trước khi tải. Tin thoại là tệp WAV có thể nghe lại. Cuộc gọi truyền từng khối âm thanh trong phiên.

Đọc [gửi tin](../src/main/java/com/dituvippro/server/ClientHandler.java#L725) · [tạo nhóm](../src/main/java/com/dituvippro/server/ClientHandler.java#L779) · [quản lý nhóm](../src/main/java/com/dituvippro/database/GroupManagement.java) · [loại thành viên](../src/main/java/com/dituvippro/server/ClientHandler.java#L972).

## 5. Từ đăng nhập đến bảng tin

1. Server mở cổng TCP 5000. Mỗi kết nối được giao cho một `ClientHandler` trong nhóm luồng. Server kết nối CSDL `dituvippro` qua cổng 3306.
2. Client kết nối TCP (SYN → SYN-ACK → ACK), bắt tay TLS và xác minh chứng chỉ `dtpro.cer` cùng địa chỉ server. Sau đó mới gửi `LOGIN`.
3. Server kiểm tra mật khẩu bằng BCrypt, gắn ID người dùng với kết nối và đăng ký vào `OnlineUserManager`. Nhờ đó server biết cần đẩy sự kiện tới socket nào. Khi mất kết nối, server dọn trạng thái online và xử lý các phiên gọi, Live.
4. Khi đăng video, client chuẩn bị MP4 bằng FFmpeg rồi gửi `CREATE_POST`. Server lưu bài và quyền xem. Khám phá dùng `DISCOVER` để lọc bài theo hashtag và quyền truy cập. Chia sẻ liên kết không tự cấp quyền xem bài.

Đọc [mở server](../src/main/java/com/dituvippro/server/ServerManager.java#L25) · [kết nối TLS](../src/main/java/com/dituvippro/protocol/SecureTransport.java#L69) · [đăng nhập](../src/main/java/com/dituvippro/server/ClientHandler.java#L430) · [bài viết](../src/main/java/com/dituvippro/database/PostDAO.java).

## 6. Tự vấn đáp trong 5 phút

Đọc câu hỏi, trả lời thành tiếng rồi mở đáp án. Mỗi câu cố gắng nêu một ví dụ trong đồ án.

<details>
<summary><b>1. Em dùng UDP ở đâu? Tại sao chọn TCP cho cuộc gọi?</b></summary>

Bản hiện tại dùng TCP qua TLS cho cả tín hiệu và dữ liệu âm thanh, hình ảnh. Dùng chung kết nối đã xác thực giúp server kiểm tra quyền và chuyển tiếp dễ hơn. TCP đảm bảo đúng thứ tự, nhưng khi thiếu một đoạn dữ liệu thì các khung sau có thể phải chờ truyền lại, làm tăng độ trễ.

</details>

<details>
<summary><b>2. Nếu chuyển sang UDP thì em phải làm gì?</b></summary>

Em giữ đăng nhập và điều khiển cuộc gọi trên TCP/TLS. Với âm thanh và hình ảnh, có thể dùng RTP trên UDP, bảo vệ bằng SRTP. UDP gửi từng datagram, có thể mất, lặp hoặc đảo thứ tự. Bên nhận dùng số thứ tự, dấu thời gian và bộ đệm chống dao động trễ để sắp xếp, bỏ khung quá muộn. Đây là hướng cải tiến.

</details>

<details>
<summary><b>3. Hai gói JSON đến dính nhau hoặc một gói bị chia nhỏ thì sao?</b></summary>

TCP cung cấp luồng byte. Ứng dụng quy ước mỗi thông điệp JSON nằm trên một dòng. Bên gửi ghi JSON, xuống dòng rồi flush. Bên nhận dùng readLine() để lấy đủ từng dòng trước khi phân tích JSON. Xem [NetworkClient](../src/main/java/com/dituvippro/client/NetworkClient.java#L164).

</details>

<details>
<summary><b>4. Vừa tải lịch sử vừa nhận tin mới, client phân biệt bằng cách nào?</b></summary>

Client lưu yêu cầu đang chờ theo requestId. Phản hồi trùng ID hoàn tất CompletableFuture tương ứng. Sự kiện chủ động như NEW_MESSAGE đi qua bộ điều phối sự kiện. Luồng đọc mạng chạy riêng, phần giao diện cập nhật trên luồng JavaFX. Xem [xử lý gói đến](../src/main/java/com/dituvippro/client/NetworkClient.java#L109).

</details>

<details>
<summary><b>5. TCP đã có ACK, vì sao cần trạng thái đã nhận và đã xem?</b></summary>

ACK của TCP xác nhận byte ở tầng vận chuyển. Ứng dụng vẫn cần xác nhận máy nhận đã xử lý tin và người nhận đã mở hội thoại. Ví dụ server có thể lưu tin thành công khi B đang offline.

</details>

<details>
<summary><b>6. Base64, TLS và BCrypt khác nhau thế nào?</b></summary>

Base64 biểu diễn dữ liệu nhị phân bằng chữ để đưa vào JSON, làm tăng kích thước khoảng một phần ba. TLS mã hóa đường truyền giữa client và server. Server vẫn đọc được dữ liệu để xử lý. BCrypt băm mật khẩu để lưu và kiểm tra khi đăng nhập.

</details>

<details>
<summary><b>7. Vì sao không gửi video Live tới tất cả bạn bè ngay?</b></summary>

Danh sách audience cho biết ai có quyền xem. Danh sách viewers cho biết ai đã vào phòng. Chỉ gửi luồng cho viewers giúp tiết kiệm băng thông. Server chuyển tiếp riêng qua từng kết nối TCP, nên càng nhiều người xem thì băng thông đầu ra càng lớn.

</details>

<details>
<summary><b>8. Nếu thầy yêu cầu mở code chứng minh, em bắt đầu ở đâu?</b></summary>

Tìm tên gói trong [PacketType](../src/main/java/com/dituvippro/protocol/PacketType.java), theo [ClientHandler](../src/main/java/com/dituvippro/server/ClientHandler.java#L110) tới hàm xử lý. Chỉ ra chỗ kiểm tra quyền, chỗ lưu hoặc chuyển tiếp, cuối cùng là sự kiện máy bên kia nhận được. Xem thêm [bảng tra cứu file](TRA-CUU-FILE-DTPRO.md).

</details>
