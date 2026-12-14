package com.dituvippro.service;

import com.dituvippro.database.*;
import com.dituvippro.model.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import com.dituvippro.util.FileUtils;
import com.dituvippro.util.VideoFiles;
import java.util.*;
import java.util.function.Consumer;

public final class SocialService {
    private final PostDAO posts=new PostDAO();
    private final FileService files=new FileService();
    public static void require(boolean ok) {
        if(!ok) throw new IllegalArgumentException("Nội dung không còn khả dụng hoặc bạn không có quyền truy cập.");
    }
    private static void validate(String text,String audience,boolean image){
        if(text==null || text.length()>5000 || (!image && text.isBlank())) throw new IllegalArgumentException("Kiểm tra nội dung bài viết (tối đa 5.000 ký tự).");
        require(Set.of("PUBLIC","FOLLOWERS","PRIVATE","FRIENDS").contains(audience));
    }
    public static List<String> upload(Draft draft,int user,FileService files) throws Exception {
        return upload(draft,user,files,false);
    }
    private static List<String> upload(Draft draft,int user,FileService files,boolean story)throws Exception{
        validate(draft.content(),draft.audience(),!draft.photos().isEmpty());
        if(draft.photos().size()>6) throw new IllegalArgumentException("Tối đa 6 ảnh.");
        List<String> paths=new ArrayList<>();
        int total=0;
        if(draft.photos().stream().anyMatch(p->VideoFiles.video(p.name()))){
            if(draft.photos().size()!=1)throw new IllegalArgumentException("Đăng riêng một video mỗi lần.");
            var encoded=draft.photos().getFirst().data();
            if(encoded.length()>((VideoFiles.LIMIT+2)/3)*4)throw new IllegalArgumentException("Tối đa 20 MB.");
            var bytes=Base64.getDecoder().decode(encoded);
            var tmp=java.nio.file.Files.createTempFile("dtpro-check-",".mp4");
            try{
                java.nio.file.Files.write(tmp,bytes);
                VideoFiles.validate(tmp,story);
                return List.of(files.saveUploadedBytes(bytes,"clip.mp4",user,true).getFilePath());
            }finally{java.nio.file.Files.deleteIfExists(tmp);}
        }
        for(Photo p:draft.photos()){
            if(p.data().length()>14_000_000) throw new IllegalArgumentException("Ảnh vượt quá 10 MB.");
            byte[] image=Base64.getDecoder().decode(p.data());
            total+=image.length;
            if(total>20*1024*1024 || image.length>10*1024*1024) throw new IllegalArgumentException("Tổng dung lượng tối đa 20 MB.");
            try(var in=javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(image))){
                var readers=javax.imageio.ImageIO.getImageReaders(in);
                if(!readers.hasNext()) throw new IllegalArgumentException("Không đọc được ảnh.");
                var reader=readers.next();
                try {
                    reader.setInput(in);
                    String ext=reader.getFormatName().toLowerCase(Locale.ROOT);
                    if(!Set.of("jpeg","gif","png").contains(ext) || (long)reader.getWidth(0)*reader.getHeight(0)>40000000)
                        throw new IllegalArgumentException("Chỉ hỗ trợ JPEG, GIF, PNG đến 40 MP.");
                    paths.add(files.saveUploadedBytes(image,"photo."+ext,user,true).getFilePath());
                } finally { reader.dispose(); }
            }
        }
        return paths;
    }
    public Object handle(Packet p,int me,Consumer<Notification> push) throws Exception {
        if(p.getType()==PacketType.CREATE_STORY){
            Draft d=p.getDataAs(Draft.class);
            require(d.photos().size()<=1 && d.content().length()<=500);
            if(d.photos().isEmpty() && (d.content().isBlank() || d.content().length()>180))
                throw new IllegalArgumentException("Tin chữ cần từ 1 đến 180 ký tự.");
            var path=d.photos().isEmpty()?"":upload(d,me,files,true).getFirst();
            return SocialDAO.update("INSERT INTO stories(user_id,caption,path) VALUES(?,?,?)",me,d.content(),path);
        }
        Query q=p.getDataAs(Query.class);
        int id=q.id();
        boolean add="add".equals(q.mode());
        switch(p.getType()){
            case PEOPLE: return SocialDAO.people(me,q);
            case PRIVACY:
                if("private".equals(q.mode()) || "public".equals(q.mode()))
                    SocialDAO.update("UPDATE users SET private_account=? WHERE id=?","private".equals(q.mode()),me);
                return SocialDAO.exists("SELECT 1 FROM users WHERE id=? AND private_account=1",me);
            case FOLLOW:
                var result=FollowDAO.change(me,q);
                if(result.changed() && !"none".equals(result.state())){
                    Notification n=new Notification();
                    n.setSenderId(me);n.setUserId(id);n.setType("SYSTEM");n.setReferenceId(me);
                    n.setContent(new UserDAO().findById(me).getFullName()+switch(result.state()){
                        case "pending" -> " đã gửi yêu cầu theo dõi.";
                        case "accepted" -> " đã chấp nhận yêu cầu theo dõi.";
                        default -> " đã theo dõi bạn.";
                    });
                    new NotificationDAO().createNotification(n);
                    push.accept(n);
                }
                return result.state();
            case STORIES: return SocialDAO.stories(me);
            case STORY_IMAGE:
                String path=SocialDAO.storyImage(me,id);
                if(path.isEmpty())return true;
                return new Response.PostImageResponse(files.readPostImageBytes(path),FileUtils.getMimeType(path));
            case DELETE_STORY:
                require(SocialDAO.update("DELETE FROM stories WHERE user_id=? AND id=?",me,id)==1);
                return true;
            case COMMENT_LIKE:
                require(posts.getVisiblePostById(q.before(),me)!=null &&
                        SocialDAO.exists("SELECT 1 FROM comments WHERE post_id=? AND id=?",q.before(),id));
                SocialDAO.update(add?"INSERT IGNORE INTO comment_likes(user_id,comment_id) VALUES(?,?)":
                        "DELETE FROM comment_likes WHERE user_id=? AND comment_id=?",me,id);
                return add;
            default: break;
        }
        Post post=posts.getVisiblePostById(id,me);
        require(post!=null);
        if(p.getType()==PacketType.SAVE_POST){
            SocialDAO.update(add?"INSERT IGNORE INTO saved_posts(user_id,post_id) VALUES(?,?)":
                    "DELETE FROM saved_posts WHERE user_id=? AND post_id=?",me,id);
            return add;
        }
        require(p.getType()==PacketType.EDIT_POST && post.getUserId()==me);
        validate(q.text(),q.mode(),post.photoCount>0);
        SocialDAO.update("UPDATE posts SET content=?,audience=? WHERE id=? AND user_id=?",q.text(),q.mode(),id,me);
        return true;
    }
}
