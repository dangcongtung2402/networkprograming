package com.dituvippro.demo;

import com.dituvippro.model.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import java.util.*;
import static com.dituvippro.protocol.PacketType.*;
import static com.dituvippro.demo.DemoServer.*;

/** Run only against a disposable DemoServer. No production addresses or credentials. */
public final class CheckFlows {
    static void check(boolean success){if(!success)throw new AssertionError();}
    private static void verifyTlsOnly() throws Exception {
        try(var socket=new java.net.Socket("127.0.0.1",port)){
            socket.setSoTimeout(3500);
            socket.getOutputStream().write("{\"type\":\"PING\"}\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            try {
                int first=socket.getInputStream().read();
                check(first==-1 || first==21); // close or TLS alert
            }catch(java.net.SocketException reset){ /* server closed the plaintext connection */ }
        }
        String pin=System.getProperty("dtpro.cert");
        var temp=java.nio.file.Files.createTempFile("dtpro-wrong-cert-",".cer");
        try {
            var trust=javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());
            trust.init((java.security.KeyStore)null);
            var anchors=((javax.net.ssl.X509TrustManager)trust.getTrustManagers()[0]).getAcceptedIssuers();
            var wrong=Arrays.stream(anchors).filter(c->c.getNotBefore().before(new Date()) && c.getNotAfter().after(new Date())).findFirst().orElseThrow();
            java.nio.file.Files.write(temp,wrong.getEncoded());
            System.setProperty("dtpro.cert",temp.toString());
            try(var unexpected=SecureTransport.connect("127.0.0.1",port)){
                throw new AssertionError("Wrong certificate accepted");
            }catch(javax.net.ssl.SSLHandshakeException expected){
                System.out.println("OK rejected plaintext and wrong TLS certificate");
            }
        } finally {
            if(pin==null)System.clearProperty("dtpro.cert");else System.setProperty("dtpro.cert",pin);
            java.nio.file.Files.deleteIfExists(temp);
        }
    }
    public static void main(String[] args)throws Exception{
        port=Integer.parseInt(args[0]);
        verifyTlsOnly();
        try(Peer a=new Peer();Peer b=new Peer();Peer c=new Peer();Peer other=new Peer()){
            a.request(GET_FEED,null,false);check(a.ok(PING,null).getType()==PONG);
            var reg=new Request.RegisterRequest("Demo","anotherdemo","DtDemo21!");
            reg.setEmail("hoangnam@example.test");a.request(REGISTER,reg,false);
            a.login(0);b.login(1);c.login(2);other.login(9);
            var tls=(javax.net.ssl.SSLSocket)a.socket;
            check(tls.getSession().getProtocol().startsWith("TLSv1."));
            System.out.println("OK "+tls.getSession().getProtocol());
            b.ok(PRIVACY,new Query("private",0));
            other.ok(FOLLOW,new Query("remove",b.id));
            int privatePost=b.ok(CREATE_POST,new Draft("Riêng tư","PUBLIC",List.of(new Photo("a.jpg",photo(0))))).getDataAs(Post.class).getId();
            check(other.ok(FOLLOW,new Query("add",b.id)).getData().getAsString().equals("pending"));
            other.ok(FOLLOW,new Query("add",b.id));
            check(b.ok(PEOPLE,new Query("requests",b.id)).getDataAs(Person[].class).length==1);
            other.request(GET_POST_IMAGE,privatePost,false);
            check(other.ok(GET_FEED,new Query("profile",b.id)).getDataAs(Post[].class).length==0);
            var hidden=other.ok(PEOPLE,new Query("profile",b.id)).getDataAs(Person[].class)[0];
            check(hidden.bio().isEmpty() && hidden.pending());
            c.request(FOLLOW,new Query("accept",other.id),false);
            b.ok(FOLLOW,new Query("reject",other.id));
            other.request(GET_POST_IMAGE,privatePost,false);
            other.ok(FOLLOW,new Query("add",b.id));b.ok(FOLLOW,new Query("accept",other.id));
            other.ok(GET_POST_IMAGE,privatePost);
            b.ok(FOLLOW,new Query("dismiss",other.id));other.request(GET_POST_IMAGE,privatePost,false);
            b.ok(DELETE_POST,privatePost);
            b.ok(PRIVACY,new Query("public",0));
            System.out.println("OK private account, review, accept, decline, remove");
            check(a.ok(PEOPLE,new Query("search",a.id,"quanghuy",0)).getDataAs(Person[].class).length==1);
            a.ok(FOLLOW,new Query("remove",b.id));
            a.request(FOLLOW,new Query("add",a.id),false);
            var photos=List.of(new Photo("a.jpg",photo(0)),new Photo("b.jpg",photo(1)));
            var post=b.ok(CREATE_POST,new Draft("Chuyến đi #kiemthu","FOLLOWERS",photos)).getDataAs(Post.class);
            int id=post.getId();
            a.request(GET_POST_IMAGE,id,false);
            a.request(GET_COMMENTS,id,false);a.request(LIKE_POST,id,false);
            a.ok(FOLLOW,new Query("add",b.id));a.ok(FOLLOW,new Query("add",b.id));
            check(a.ok(GET_POST_IMAGE,id).getData().getAsJsonObject().get("base64Data").getAsString().equals(photo(0)));
            check(a.ok(GET_FEED,new Query("search",0,"#kiemthu",0)).getDataAs(Post[].class)[0].photoCount==2);
            a.ok(LIKE_POST,id);a.ok(LIKE_POST,id);
            a.ok(SAVE_POST,new Query("add",id));check(a.ok(GET_FEED,new Query("saved",0)).getDataAs(Post[].class)[0].getId()==id);
            a.ok(SAVE_POST,new Query("remove",id));
            var comment=a.ok(ADD_COMMENT,Map.of("postId",id,"content","Đẹp quá!")).getDataAs(Comment.class);
            b.ok(COMMENT_LIKE,new Query("add",comment.getId(),"",id));
            b.ok(ADD_COMMENT,Map.of("postId",id,"content","Cảm ơn bạn","parent",comment.getId()));
            var comments=a.ok(GET_COMMENTS,id).getDataAs(Comment[].class);
            check(comments[0].parent==comment.getId() && comments[1].likes==1);
            b.ok(DELETE_COMMENT,comment.getId());
            a.request(EDIT_POST,new Query("PUBLIC",id,"test",0),false);
            b.ok(EDIT_POST,new Query("PRIVATE",id,"Đã cập nhật",0));
            a.request(GET_POST_IMAGE,id,false);a.request(DELETE_POST,id,false);
            b.ok(DELETE_POST,id);
            var text=a.ok(CREATE_POST,new Draft("Một dòng nhật ký","PRIVATE",List.of())).getDataAs(Post.class);
            a.ok(LOGOUT,null);a.login(0);
            check(a.ok(GET_FEED,new Query("detail",text.getId())).getDataAs(Post[].class).length==1);
            a.ok(DELETE_POST,text.getId());
            System.out.println("OK auth, search, follow, posts, likes, comments, saves, visibility, relogin");
            b.ok(CREATE_STORY,new Draft("Story","FOLLOWERS",photos.subList(0,1)));
            int sid=Arrays.stream(a.ok(STORIES,new Query("",0)).getDataAs(Story[].class)).filter(s->s.author()==b.id).findFirst().orElseThrow().id();
            other.request(STORY_IMAGE,new Query("",sid),false);
            a.ok(STORY_IMAGE,new Query("",sid));
            check(b.ok(PEOPLE,new Query("viewers",sid)).getDataAs(Person[].class).length==1);
            b.ok(DELETE_STORY,new Query("",sid));
            a.request(STORY_IMAGE,new Query("",sid),false);
            int chat=a.send(0,b.id,"Mình gửi tài liệu nhé.","TEXT").getConversationId();
            b.send(chat,a.id,"Cảm ơn bạn!","TEXT");
            for(String type:List.of("IMAGE","FILE")){
                Message sent=a.send(chat,b.id,"Tài liệu",type);
                b.ok(DOWNLOAD_FILE,sent.getFileId());
                other.request(DOWNLOAD_FILE,sent.getFileId(),false);
            }
            a.send(chat,b.id,"👍 😍 ❤","TEXT");
            byte[] pcm=new byte[32000];
            new Random(817).nextBytes(pcm);
            var wav=com.dituvippro.audio.AudioFormats.toWav(pcm);
            Message voice=b.ok(SEND_MESSAGE,ChatMessageRequests.voice(chat,a.id,wav,1000)).getDataAs(Message.class);
            var body=a.ok(DOWNLOAD_FILE,voice.getFileId()).getData().getAsJsonObject().get("base64Data").getAsString();
            check(Arrays.equals(pcm,com.dituvippro.audio.VoicePlayer.decode(Base64.getDecoder().decode(body))));
            other.request(DOWNLOAD_FILE,voice.getFileId(),false);
            check(Arrays.stream(b.ok(GET_MESSAGES,chat).getDataAs(Message[].class)).anyMatch(m->"👍 😍 ❤".equals(m.getContent())));
            System.out.println("OK emoji round trip, voice upload and playback data, file access");
            other.request(GET_MESSAGES,chat,false);
            var group=a.ok(CREATE_GROUP_CONVERSATION,new Request.GroupConversationRequest("Nhóm kiểm thử",List.of(b.id,c.id))).getDataAs(Conversation.class);
            int gid=group.getId();
            b.send(gid,0,"Chào cả nhóm","TEXT");
            b.request(REMOVE_GROUP_MEMBER,new Request.RemoveGroupMemberRequest(gid,c.id),false);
            a.ok(REMOVE_GROUP_MEMBER,new Request.RemoveGroupMemberRequest(gid,c.id));
            c.request(GET_MESSAGES,gid,false);
            a.ok(ADD_GROUP_MEMBER,Map.of("conversationId",gid,"userId",c.id));
            check(c.ok(GET_MESSAGES,gid).getDataAs(Message[].class).length>0);
            b.request(GROUP_MANAGE,new Query("rename",gid,"Không được",0),false);
            a.ok(GROUP_MANAGE,new Query("admin",gid,"",b.id));
            b.ok(GROUP_MANAGE,new Query("rename",gid,"Thảo luận nhóm",0));
            b.ok(GROUP_MANAGE,new Query("avatar",gid,photo(7),0));
            b.ok(GROUP_AVATAR,gid);other.request(GROUP_AVATAR,gid,false);
            check(Arrays.stream(a.ok(GET_NOTIFICATIONS,null).getDataAs(Notification[].class))
                .anyMatch(n->Objects.equals(n.getReferenceId(),gid) && n.getContent().contains("đã đổi ảnh nhóm")
                    && n.getContent().contains("Thảo luận nhóm")));
            b.request(GROUP_MANAGE,new Query("owner",gid,"",c.id),false);
            a.request(GROUP_MANAGE,new Query("leave",gid),false);
            a.ok(GROUP_MANAGE,new Query("owner",gid,"",b.id));
            a.ok(GROUP_MANAGE,new Query("leave",gid));
            a.request(GET_MESSAGES,gid,false);
            c.request(GROUP_MANAGE,new Query("delete",gid),false);
            b.ok(GROUP_MANAGE,new Query("delete",gid));
            b.request(GET_MESSAGES,gid,false);
            System.out.println("OK group admin, rename, avatar, transfer, leave, delete");
            var notifications=b.ok(GET_NOTIFICATIONS,null).getDataAs(Notification[].class);
            b.ok(MARK_NOTIFICATION_READ,notifications[0].getId());
            b.ok(MARK_ALL_NOTIFICATIONS_READ,null);
            MediaCheck.clips(a,b,other);
            MediaCheck.calls(a,b,other);
            MediaCheck.social(a,b,c,other,chat);
            System.out.println("OK stories, direct/group chat, file/image download, membership, notifications");
        }
        String token;
        try(Peer p=new Peer()){
            Packet login=Packet.createRequest(LOGIN,new Request.LoginRequest(users[11],"DtDemo21!"));
            login.setMessage("remember");p.out.println(login.toJson());
            var r=Packet.fromJson(p.in.readLine());
            token=r.getDataAs(Response.LoginResponse.class).token;
            check(token!=null);
        }
        try(Peer p=new Peer()){
            var resume=p.ok(RESUME,token);
            String fresh=resume.getDataAs(Response.LoginResponse.class).token;
            check(!fresh.equals(token));
            p.ok(REVOKE_SESSION,null);
            p.ok(LOGOUT,null);
            p.request(RESUME,token,false);p.request(RESUME,fresh,false);
            p.login(11);
            p.request(CHANGE_PASSWORD,Map.of("old","wrong","next","temporary123"),false);
            p.ok(CHANGE_PASSWORD,Map.of("old","DtDemo21!","next","temporary123"));
            p.ok(CHANGE_PASSWORD,Map.of("old","temporary123","next","DtDemo21!"));
            System.out.println("OK password, rotated session and revocation");
        }
    }
}
