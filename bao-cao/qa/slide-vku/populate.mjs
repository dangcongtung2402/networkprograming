const root="E:/LTMDITU/bao-cao/qa/slide-vku";
export const specs=[
{title:"NỘI DUNG TRÌNH BÀY",kind:"agenda",sections:[
["1. Cơ sở lý thuyết","Mô hình OSI và TCP/IP, giao thức TCP và lập trình Socket."],
["2. Phân tích và thiết kế","Kiến trúc Client–Server, giao thức ứng dụng và các luồng nghiệp vụ."],
["3. Cài đặt và kiểm thử","Giao diện JavaFX, kịch bản trình diễn và kết quả kiểm thử."],
["4. Kết luận","Kết quả đạt được và hướng phát triển của đồ án."]]},
{title:"CƠ SỞ LÝ THUYẾT OSI VÀ TCP/IP",kind:"image",image:"theory.png",label:"Phân tầng truyền thông",points:["OSI mô tả 7 tầng chức năng của quá trình truyền dữ liệu.","TCP/IP mô tả ứng dụng, giao vận, Internet và truy cập mạng.","DiTuVippro đóng gói dữ liệu ở ứng dụng và truyền bằng TCP."],note:"Mô hình lấy từ phần lý thuyết của báo cáo DiTuVippro, dựa trên mẫu R-Connect."},
{title:"GIAO THỨC TCP VÀ UDP",kind:"columns",sections:[
["TCP","Thiết lập kết nối trước khi trao đổi dữ liệu.\n\nCung cấp luồng byte theo thứ tự và cơ chế truyền lại.\n\nỨng dụng cần tự xác định ranh giới bản tin."],
["UDP","Truyền từng datagram.\n\nKhông bảo đảm giao hàng và thứ tự ở tầng giao vận.\n\nPhù hợp khi ứng dụng tự quản lý yêu cầu về độ trễ."],
["Áp dụng trong đồ án","DiTuVippro dùng TCP cho tài khoản, bài viết, tin nhắn, tệp và khung thoại.\n\nNgười dùng nhập IP và cổng của máy chủ."]]},
{title:"YÊU CẦU CHỨC NĂNG",kind:"agenda",sections:[
["Tài khoản và bạn bè","Đăng ký, đăng nhập, cập nhật hồ sơ, tìm kiếm và kết bạn."],
["Bảng tin","Đăng chữ hoặc ảnh, tải bảng tin, thích và bình luận."],
["Trò chuyện","Nhắn riêng, nhóm, chia sẻ tài liệu, ảnh và tin thoại."],
["Liên lạc và thông báo","Gọi thoại cá nhân hoặc nhóm, cập nhật trạng thái và số chưa đọc."]]},
{title:"KIẾN TRÚC TỔNG THỂ CLIENT–SERVER",kind:"image",image:"puml/hinh-2-06.png",label:"Máy chủ giữ dữ liệu dùng chung",points:["JavaFX Client gửi Packet qua kết nối TCP.","ClientHandler nhận bản tin và gọi lớp nghiệp vụ.","DAO dùng JDBC để truy cập MySQL. FileService quản lý kho tệp."]},
{title:"TRIỂN KHAI TRONG MẠNG LAN",kind:"wide",image:"puml/hinh-2-07.png",sections:[["Máy A","Chạy Java TCP Server, truy cập MySQL và thư mục server-data."],["Máy B và máy C","Chạy JavaFX Client, dùng IP của máy A và cổng TCP 5000 mặc định."]]},
{title:"GIAO THỨC PACKET JSON THEO DÒNG",kind:"image",image:"puml/hinh-2-02.png",label:"Một kết nối mang nhiều loại bản tin",points:["Packet chứa type, requestId, success, message, data và timestamp.","JSON dùng UTF-8, kết thúc bằng ký tự xuống dòng.","Client ghép phản hồi bằng requestId. Dispatcher phân phối sự kiện."]},
{title:"SERVER ĐA LUỒNG",kind:"image",image:"puml/hinh-2-15.png",label:"Một ClientHandler cho mỗi socket",points:["ServerSocket.accept() tiếp nhận kết nối.","ExecutorService phục vụ các phiên, mặc định 100 worker theo cấu hình.","OnlineUserManager tìm phiên theo userId để gửi sự kiện."],note:"Nguồn mã src/main/java/com/dituvippro/server/ServerManager.java và OnlineUserManager.java."},
{title:"BIỂU ĐỒ CA SỬ DỤNG",kind:"image",image:"puml/hinh-2-09.png",label:"Tác nhân của hệ thống",points:["Khách kiểm tra kết nối, đăng ký và đăng nhập.","Thành viên sử dụng chức năng xã hội và liên lạc.","Chủ nhóm có quyền quản lý thành viên trong hội thoại của mình."]},
{title:"TRÌNH TỰ ĐĂNG NHẬP",kind:"image",image:"puml/hinh-2-18.png",label:"Xác thực gắn với phiên TCP",points:["Client gửi LOGIN gồm tên đăng nhập và mật khẩu.","AuthService đối chiếu với giá trị băm BCrypt.","Server gắn userId với phiên và trả LOGIN_SUCCESS hoặc LOGIN_FAILED."]},
{title:"NHẮN TIN VÀ TRẠNG THÁI ĐÃ XEM",kind:"image",image:"puml/hinh-2-19.png",label:"Lưu lịch sử và đẩy sự kiện",points:["SEND_MESSAGE lưu dữ liệu trong hội thoại.","Server phản hồi người gửi và đẩy NEW_MESSAGE tới người nhận online.","MESSAGE_SEEN cập nhật mốc đọc theo từng thành viên."]},
{title:"TRUYỀN TỆP ĐÍNH KÈM",kind:"image",image:"puml/hinh-2-20.png",label:"Ảnh, tài liệu và tin thoại",points:["Client đưa dữ liệu Base64 vào SEND_MESSAGE.","Server lưu byte và metadata, gắn fileId với tin nhắn.","Người nhận dùng DOWNLOAD_FILE để xem, phát hoặc lưu tệp."],note:"Luồng đính kèm kiểm tra ảnh và tin thoại tối đa 10 MiB, tệp thường tối đa 25 MiB. VoiceRecorder giới hạn bản ghi 60 giây."},
{title:"THIẾT KẾ CƠ SỞ DỮ LIỆU",kind:"dual",images:["puml/hinh-2-24.png","puml/hinh-2-25.png"],sections:[["Tài khoản và nội dung","Người dùng, lời mời, bạn bè, bài viết, lượt thích và bình luận."],["Hội thoại và tệp","Hội thoại, thành viên, tin nhắn, mốc đọc và metadata tệp."]],note:"Lược đồ dituvippro.sql có 14 bảng. Bản nhị phân nằm trong server-data. Ba bảng khác là notifications, calls và system_logs."},
{title:"GỌI THOẠI CÁ NHÂN",kind:"image",image:"puml/hinh-3-06.png",label:"Báo hiệu và truyền PCM qua Server",points:["CALL_REQUEST, CALL_ACCEPT và CALL_END quản lý cuộc gọi.","CALL_AUDIO_FRAME chuyển âm thanh giữa hai đầu.","PCM 16 kHz, 16 bit, mono. Bộ đệm thu 3.200 byte."],note:"3.200 byte tương ứng 100 ms khi bộ đệm đầy. Java Sound thu phát âm thanh. Nguồn AudioFormats.java và AudioCallEngine.java."},
{title:"GỌI THOẠI NHÓM",kind:"image",image:"puml/hinh-3-07.png",label:"Trộn âm tại máy nhận",points:["GroupCallRegistry theo dõi người tham gia.","Server chuyển khung đến thành viên khác đã vào cuộc gọi.","GroupPcmMixer cộng mẫu PCM và giới hạn về miền số nguyên 16 bit."]},
{title:"GIAO DIỆN BẠN BÈ VÀ BẢNG TIN",kind:"dual",images:["E:/LTMDITU/bao-cao/assets/ui_screenshots/image25.png","E:/LTMDITU/bao-cao/assets/ui_screenshots/image26.png"],sections:[["Bạn bè","Tìm tài khoản, gửi lời mời và mở trò chuyện."],["Bảng tin","Đăng nội dung kèm ảnh, thích và bình luận."]]},
{title:"GIAO DIỆN TRÒ CHUYỆN",kind:"image",image:"E:/LTMDITU/bao-cao/assets/ui_screenshots/image27.png",label:"Trò chuyện trực tiếp và theo nhóm",points:["Xem hội thoại và lịch sử tin nhắn.","Gửi chữ, ảnh, tài liệu hoặc bản ghi âm.","Tạo nhóm và khởi tạo cuộc gọi từ giao diện."]},
{title:"KỊCH BẢN TRÌNH DIỄN",kind:"agenda",sections:[
["1. Kết nối và đăng nhập","Mở Server, đăng nhập hai Client bằng hai tài khoản riêng."],
["2. Tương tác xã hội","Gửi và chấp nhận lời mời, đăng một bài kèm ảnh."],
["3. Nhắn tin và chia sẻ tệp","Gửi tin, mở trên máy nhận, tải tệp và quan sát đã xem."],
["4. Gọi thoại và đồng bộ","Gọi hai chiều, kết thúc, thử gửi tin khi người nhận ngoại tuyến."]]},
{title:"KIỂM THỬ VÀ KẾT QUẢ",kind:"results",sections:[
["76 ca kiểm thử","31 lớp JUnit 5, 0 ca thất bại, 0 lỗi và 0 ca bỏ qua."],
["Phạm vi tự động","Giao thức, phiên gọi nhóm, định tuyến, PCM, quyền nhóm và tài nguyên giao diện."],
["Kiểm thử tích hợp LAN","Kết nối nhiều Client, tệp, tin nhắn khi offline và âm thanh hai chiều theo kịch bản."],
["Bằng chứng vận hành","Log đã ghi nhận khởi tạo MySQL và lắng nghe TCP 5000 thành công."]],note:"Kết quả mvn -o test ngày 17/11/2026, target/surefire-reports. Ca LAN là kịch bản nghiệm thu, chưa có số đo độ trễ và chịu tải."},
{title:"HẠN CHẾ VÀ HƯỚNG PHÁT TRIỂN",kind:"columns",sections:[
["Dùng chung một luồng TCP","Tệp lớn có thể làm chậm các gói thoại hoặc sự kiện cùng chiều.\n\nTiếp tục đánh giá việc chia nhỏ tệp và tách kênh trao đổi."],
["Môi trường thử nghiệm","Cần đo độ trễ thoại và khả năng chịu tải khi nhiều Client hoạt động.\n\nTự động hóa các kịch bản tích hợp nhiều máy."],
["Triển khai rộng hơn","Bổ sung TLS cho đường truyền.\n\nTheo dõi tải, nhật ký vận hành và phục hồi kết nối."]]},
{title:"KẾT LUẬN",kind:"closing",sections:[
["Kết quả đồ án","Ứng dụng JavaFX theo mô hình Client–Server, lưu trữ MySQL và truyền thông TCP."],
["Điểm thực hành","Tự thiết kế Packet JSON, xử lý nhiều phiên và định tuyến sự kiện thời gian thực."],
["Sản phẩm trình diễn","Bạn bè, bảng tin, nhắn tin, truyền tệp và gọi thoại cá nhân hoặc nhóm."]]}
];
export function populate(presentation, start,end){
 for(let k=start;k<end;k++){
 const c=specs[k],s=presentation.slides.getItem(k+1);
 const txt=(text,left,top,width,height,size=36,color="#111111",bold=false)=>{
 const sh=s.shapes.add({geometry:"textbox",position:{left,top,width,height},fill:"none",line:{fill:"none",width:0}});
 sh.text=text; sh.text.style={typeface:"Arial",fontSize:size,color,bold,alignment:"left",verticalAlignment:"top",insets:0,autoFit:"none"};
 return sh;
 };
 const img=(name,left,top,width,height)=>{
 const path=name.startsWith("E:/")?name:root+"/"+name;
 s.images.add({path,position:{left,top,width,height},fit:"contain",alt:c.title});
 };
 const t=s.shapes.items.find(x=>x.name==="TextBox 10");t.text=c.title;t.text.style={typeface:"Arial",fontSize:46.5,bold:true,color:"#000000",insets:0};
 s.shapes.items.find(x=>x.name==="TextBox 9").text=String(k+2);
 if(["agenda","results"].includes(c.kind)){
 c.sections.forEach(([h,b],i)=>{let y=240+i*170;txt(h,128,y,550,65,38,"#163B78",true);txt(b,720,y,1060,123,36);});
 }else if(c.kind==="columns"){
 c.sections.forEach(([h,b],i)=>{let x=125+i*575;txt(h,x,245,530,100,38,i===2?"#D71E28":"#173C78",true);txt(b,x,365,515,570,36);});
 }else if(c.kind==="image"){
 txt(c.label,125,250,565,140,40,"#163B78",true);
 c.points.forEach((p,i)=>txt(p,125,440+i*155,545,140,36));
 img(c.image,750,235,1020,710);
 }else if(c.kind==="wide"){
 img(c.image,190,235,1530,410);
 c.sections.forEach(([h,b],i)=>{let x=135+i*850;txt(h,x,710,740,60,40,"#163B78",true);txt(b,x,790,735,160,36);});
 }else if(c.kind==="dual"){
 c.images.forEach((p,i)=>img(p,125+i*855,260,795,490));
 c.sections.forEach(([h,b],i)=>{let x=125+i*855;txt(h,x,790,790,60,38,"#163B78",true);txt(b,x,860,790,110,34);});
 }else if(c.kind==="closing"){
 c.sections.forEach(([h,b],i)=>{txt(h,135,250+i*180,520,65,40,"#163B78",true);txt(b,700,250+i*180,1060,125,38);});
 txt("CẢM ƠN THẦY CÔ VÀ CÁC BẠN",380,880,1310,85,44,"#C81923",true);
 }
 s.speakerNotes.text=(c.note||"Nội dung theo báo cáo DiTuVippro, các lớp Java trong src/main và các sơ đồ PlantUML của nhóm.")+"\nNguồn báo cáo E:/LTMDITU/bao-cao/DiTuVippro_BaoCao_LapTrinhMang_TheoMau.docx.";
 }
 return {filled:[start,end]};
}

