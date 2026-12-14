package com.dituvippro.demo;

import com.dituvippro.database.*;
import com.dituvippro.server.ClientHandler;
import com.dituvippro.protocol.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.model.*;
import static com.dituvippro.protocol.PacketType.*;
import java.util.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Local-only demonstration running the production TCP handler on an isolated schema. */
public final class DemoServer {
    static int port;
    static final String[] names={"Nguyễn Hoàng Nam","Trần Minh Anh","Lê Quang Huy","Nguyễn Phương Vy","Đỗ Anh Đức","Hà Bảo Ngọc","Văn Nhật Minh","Vũ Thảo Nhi","Phạm Gia Bảo","Đinh Trọng Minh","Phan Khánh Linh","Trần Khôi"};
    static final String[] users={"hoangnam","minhanh","quanghuy","phuongvy","anhduc","baongoc","nhatminh","thaonhi","giabao","trongminh","khanhlinh","trankhoi"};
    static String photo(int n) throws Exception {
        try(var stream=DemoServer.class.getResourceAsStream("/assets/photo"+n+".jpg")){
            return Base64.getEncoder().encodeToString(stream.readAllBytes());
        }
    }
    static class Peer implements AutoCloseable {
        final Socket socket;
        final BufferedReader in;
        final PrintWriter out;
        int id;
        Peer() throws Exception{
            socket=SecureTransport.connect("127.0.0.1",port);socket.setSoTimeout(8000);
            in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
            out=new PrintWriter(socket.getOutputStream(),true,StandardCharsets.UTF_8);
        }
        Packet request(PacketType t,Object data,boolean expected) throws Exception {
            Packet p=Packet.createRequest(t,data instanceof Integer || data instanceof String?null:data);
            if(data instanceof Integer || data instanceof String)p.setMessage(data.toString());
            out.println(p.toJson());
            for(;;){
                Packet res=Packet.fromJson(in.readLine());
                if(!p.getRequestId().equals(res.getRequestId()))continue;
                if(res.isSuccess()!=expected)throw new AssertionError(t+" "+res.getMessage());
                return res;
            }
        }
        Packet ok(PacketType t,Object data)throws Exception{return request(t,data,true);}
        void login(int i) throws Exception{
            id=ok(LOGIN,new Request.LoginRequest(users[i],"DtDemo21!")).getDataAs(Response.LoginResponse.class).getUserId();
        }
        Message send(int conversation,int to,String text,String type) throws Exception{
            var req=new Request.SendMessageRequest();
            req.setConversationId(conversation);req.setReceiverId(to);req.setType(type);req.setContent(text);
            if(!type.equals("TEXT")){
                String bytes=type.equals("IMAGE")?photo(0):"SGVsbG8=";
                req.setFileData(bytes);req.setFileName(type.equals("IMAGE")?"ho.jpg":"test.txt");
                req.setFileSize(Base64.getDecoder().decode(bytes).length);
            }
            return ok(SEND_MESSAGE,req).getDataAs(Message.class);
        }
        public void close() throws IOException{socket.close();}
    }
    public static void main(String[] args)throws Exception{
        port=Integer.parseInt(args[1]);
        DBConnection.init("127.0.0.1",Integer.parseInt(args[0]),Boolean.getBoolean("dtpro.test")?"dtpro_integration":"dtpro_demo","root",System.getenv().getOrDefault("DT_DEMO_DB_PASSWORD",""),false,false);
        try(ServerSocket server=SecureTransport.listen(port,InetAddress.getByName("127.0.0.1"))){
            Thread.startVirtualThread(()->{
                try{while(!server.isClosed())Thread.startVirtualThread(new ClientHandler(server.accept(),null));}
                catch(IOException e){if(!server.isClosed())e.printStackTrace();}
            });
            if(!SocialDAO.exists("SELECT 1 FROM users"))seed();
            else if(!SocialDAO.exists("SELECT 1 FROM users WHERE username='hoangnam'"))throw new IllegalStateException("Schema demo không trống.");
            System.out.println("READY DTPRO DEMO "+port);
            if(args.length==3)Thread.sleep(Long.parseLong(args[2]));
            else Thread.currentThread().join();
        }
    }
    private static void seed()throws Exception{
        Peer[] a=new Peer[users.length];
        String[] captions={"Sáng nay mặt hồ phẳng như gương. Mọi người thích đi bộ đường nào quanh hồ? #dulich",
          "Chọn được góc ngồi cạnh cửa sổ cho một chiều đọc sách. #caphe","Cả nhóm cuối cùng cũng có một ngày không ai phải chạy deadline!",
          "Cất điện thoại một lúc, đi bộ đến khi nắng tắt. #cuoituan","Góc làm việc sau buổi dọn bàn. Còn mỗi việc hoàn thành đồ án. #VKU",
          "Thành phố lên đèn nhìn từ trên cao. #thanhpho"};
        for(int i=0;i<users.length;i++){
            Peer p=a[i]=new Peer();
            Request.RegisterRequest reg=new Request.RegisterRequest(names[i],users[i],"DtDemo21!");
            reg.setEmail(users[i]+"@example.test");
            p.ok(REGISTER,reg);p.login(i);
            p.ok(UPDATE_PROFILE,Map.of("fullName",names[i],"bio","Ghi lại những ngày ở Đà Nẵng.","avatarName","avatar.jpg","avatarData",photo(i+6)));
            if(i>0 && i<=7){
                a[0].ok(FOLLOW,new Query("add",p.id));
                p.ok(FOLLOW,new Query("add",a[0].id));
                a[0].ok(SEND_FRIEND_REQUEST,p.id);p.ok(ACCEPT_FRIEND_REQUEST,a[0].id);
                p.ok(CREATE_STORY,new Draft("Một ngày của mình","FOLLOWERS",List.of(new Photo("tin.jpg",photo(i%6)))));
            }
            p.ok(CREATE_POST,new Draft("Tuần này mình muốn thử "+List.of("chạy bộ bên sông","làm bánh mì","vẽ màu nước","chụp ảnh đường phố","trồng cây trên ban công","làm một ứng dụng nhỏ","tập đàn","học bơi","nấu món Thái","đạp xe lên Sơn Trà","viết nhật ký","pha cà phê").get(i)+". Có ai muốn tham gia cùng mình không?", "PUBLIC",List.of()));
        }
        for(int i=0;i<12;i++){
            int index=i==11?3:i;
            var post=a[index].ok(CREATE_POST,new Draft(i==11?"Một buổi sáng bên hồ. Trời vừa hửng nắng, mặt nước vẫn còn sương.\n#dulich #cuoituan":captions[i%6],"PUBLIC",i==11?List.of(new Photo("ho.jpg",photo(0)),new Photo("cafe.jpg",photo(1)),new Photo("duong.jpg",photo(3))):List.of(new Photo("photo.jpg",photo(i%6))))).getDataAs(Post.class);
            if(index!=0){
                a[0].ok(LIKE_POST,post.getId());
                a[0].ok(ADD_COMMENT,Map.of("postId",post.getId(),"content","Lần sau cho mình đi cùng với nhé!"));
            }
        }
        for(int i=1;i<=3;i++){
            a[i].send(0,a[0].id,"Chiều nay mình gặp ở thư viện nhé?","TEXT");
            var g=a[0].ok(CREATE_GROUP_CONVERSATION,new Request.GroupConversationRequest(List.of("Đồ án mạng","Lập trình VKU","Hội đi phượt").get(i-1),List.of(a[i].id,a[i+1].id))).getDataAs(Conversation.class);
            a[i].send(g.getId(),0,"Mình đã gửi lịch cho cả nhóm rồi nhé.","TEXT");
        }
        for(Peer p:a){p.ok(LOGOUT,null);p.close();}
    }
}
