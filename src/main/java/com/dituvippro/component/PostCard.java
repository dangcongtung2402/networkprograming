package com.dituvippro.component;

import com.dituvippro.client.*;
import com.dituvippro.controller.Composer;
import com.dituvippro.model.*;
import com.dituvippro.model.Social.Query;
import com.dituvippro.protocol.*;
import com.dituvippro.util.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.function.Consumer;
import static com.dituvippro.component.Ui.*;
import static com.dituvippro.protocol.PacketType.*;

public class PostCard extends VBox {
    private final Post post;
    private final int me=ClientSession.getInstance().getCurrentUser().getId();
    private final Button like=action("heart","Thích",this::like);
    private final Button save=action("bookmark","Lưu bài viết",this::save);
    private final Button comments=action("message-circle","Bình luận",this::toggle);
    private final Button send=action("send","Gửi bình luận",this::submit);
    private final TextField input=new TextField();
    private final VBox thread=new VBox(8);
    private final Button cancelReply=action("x","Hủy trả lời",()->reply(null));
    private final Runnable refresh;
    private int parent,position,request;
    private final Label counter=new Label();
    private final PhotoView photo=new PhotoView();
    public PostCard(Post post, Consumer<Integer> changed, Consumer<Integer> profile){
        this(post,changed,profile,null);
    }
    public PostCard(Post post, Consumer<Integer> changed, Consumer<Integer> profile,Consumer<String> topic){
        this.post=post;
        refresh=()->changed.accept(post.getId());
        setSpacing(12);setMinWidth(0);getStyleClass().add("surface");
        var avatar=new AvatarView(22);
        avatar.setUser(post.getUserId(),post.getUserFullName(),post.getUserAvatar(),false);
        Button name=new Button(post.getUserFullName());
        name.getStyleClass().add("person");name.setOnAction(e->profile.accept(post.getUserId()));
        var meta=label("@"+post.getUsername()+"   ·   "+TimeUtils.formatRelativeTime(post.getCreatedAt())+"   ·   "+Composer.caption(post.audience),"meta");
        var head=row(avatar,new VBox(2,name,meta),space());
        if(post.getUserId()==me){
            var edit=new MenuItem("Chỉnh sửa",icon("edit-2"));
            edit.setOnAction(e->Composer.open(false,post,refresh));
            var delete=new MenuItem("Xóa bài",icon("trash-2"));
            delete.setOnAction(e->confirm(DELETE_POST,post.getId(),refresh));
            var menu=new MenuButton("",icon("more-horizontal"),edit,delete);
            menu.getStyleClass().add("quiet");menu.setTooltip(new Tooltip("Tùy chọn bài viết"));head.getChildren().add(menu);
        }
        getChildren().add(head);
        if(post.getContent()!=null && !post.getContent().isBlank()){
            var caption=label(post.getContent(),"caption");caption.setWrapText(true);caption.setMinWidth(0);
            getChildren().add(caption);
            if(topic!=null && !Hashtags.parse(post.getContent()).isEmpty()){
                var tags=new FlowPane(6,4);
                for(String tag:Hashtags.parse(post.getContent())){
                    var b=new Button(tag);b.getStyleClass().add("soft");b.setOnAction(e->topic.accept(tag));tags.getChildren().add(b);
                }
                getChildren().add(tags);
            }
        }
        if(post.originalId>0){
            var original=button("repeat","Mở bài viết gốc",()->SocialClient.get(GET_FEED,new Query("detail",post.originalId),r->{
                var data=r.getDataAs(Post[].class);
                if(data.length==0){SceneManager.showToast("Bài gốc đã bị xóa hoặc giới hạn quyền xem.",true);return;}
                var pane=new ScrollPane(new PostCard(data[0],changed,profile));
                pane.setFitToWidth(true);pane.setPrefViewportWidth(540);pane.setPrefViewportHeight(460);
                dialog("Bài viết gốc",pane).show();
            }));
            getChildren().add(original);
        }
        if(post.photoCount>0){
            if(VideoFiles.video(post.getImagePath())){
                getChildren().add(new VideoView(SocialClient.message(GET_POST_IMAGE,post.getId()),400).loopPost());
            }else if(post.photoCount==3)collage();
            else {
                getChildren().add(photo);
                if(post.photoCount>1)getChildren().add(row(space(),action("chevron-left","Ảnh trước",()->load(-1)),
                        counter,action("chevron-right","Ảnh tiếp",()->load(1)),space()));
                load(0);
            }
        }
        reply(null);
        paint();
        input.setOnAction(e->submit());
        input.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ESCAPE)reply(null);});
        HBox.setHgrow(input,Priority.ALWAYS);
        show(thread,false);
        getChildren().addAll(row(like,comments,button("send","Chia sẻ",this::share),action("repeat","Đăng lại",this::repost),space(),save),thread,row(input,cancelReply,send));
    }
    private void collage(){
        GridPane area=new GridPane();
        area.setHgap(6);area.setVgap(6);area.setMinWidth(0);
        area.prefHeightProperty().bind(area.widthProperty().multiply(0.46));
        area.setMinHeight(Region.USE_PREF_SIZE);area.setMaxHeight(Region.USE_PREF_SIZE);
        for(int percent:new int[]{61,39}){
            var col=new ColumnConstraints();col.setPercentWidth(percent);area.getColumnConstraints().add(col);
            var line=new RowConstraints();line.setPercentHeight(50);area.getRowConstraints().add(line);
        }
        for(int i=0;i<3;i++){
            int index=i;
            var view=new PhotoView();view.setMinSize(0,0);view.setPrefSize(0,0);view.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);
            view.image.fitHeightProperty().bind(view.heightProperty());
            Runnable crop=()->{
                var image=view.image.getImage();
                if(image==null || view.getWidth()<1 || view.getHeight()<1)return;
                double ratio=view.getWidth()/view.getHeight();
                double w=Math.min(image.getWidth(),image.getHeight()*ratio),h=w/ratio;
                view.image.setViewport(new javafx.geometry.Rectangle2D((image.getWidth()-w)/2,(image.getHeight()-h)/2,w,h));
            };
            view.widthProperty().addListener(o->crop.run());view.heightProperty().addListener(o->crop.run());
            Packet p=Packet.createRequest(GET_POST_IMAGE,index);p.setMessage(""+post.getId());
            view.load(p,crop);
            view.setFocusTraversable(true);
            view.setAccessibleText("Xem ảnh "+(index+1)+" trên 3");
            Runnable open=()->{
                position=index;
                var preview=new PhotoView();preview.setPrefSize(660,432);preview.image.setFitHeight(432);
                var count=new Label();
                Runnable display=()->{
                    count.setText((position+1)+" / 3");
                    Packet request=Packet.createRequest(GET_POST_IMAGE,position);request.setMessage(""+post.getId());
                    preview.load(request,null);
                };
                var controls=row(space(),action("chevron-left","Ảnh trước",()->{position=(position+2)%3;display.run();}),
                    count,action("chevron-right","Ảnh tiếp",()->{position=(position+1)%3;display.run();}),space());
                display.run();
                dialog("Ảnh bài viết",new VBox(8,preview,controls)).show();
            };
            view.setOnMouseClicked(e->open.run());
            view.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ENTER)open.run();});
            area.add(view,i==0?0:1,i==2?1:0,1,i==0?2:1);
        }
        getChildren().add(area);
    }
    private void load(int step){
        position=Math.floorMod(position+step,post.photoCount);
        counter.setText((position+1)+" / "+post.photoCount);
        Packet p=Packet.createRequest(GET_POST_IMAGE,position);p.setMessage(""+post.getId());
        photo.load(p,null);
    }
    private void paint(){
        like.setText(""+post.getLikeCount());
        comments.setText(""+post.getCommentCount());
        like.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("liked"),post.isLikedByCurrentUser());
        save.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"),post.saved);
        save.getTooltip().setText(post.saved?"Bỏ lưu":"Lưu bài viết");
    }
    private void like(){
        boolean prev=post.isLikedByCurrentUser();
        int count=post.getLikeCount();
        post.setLikedByCurrentUser(!prev);post.setLikeCount(count+(prev?-1:1));paint();fade(like);
        SocialClient.run(like,SocialClient.message(LIKE_POST,post.getId()),r->{
            boolean value=r.getData().getAsJsonObject().get("liked").getAsBoolean();
            post.setLikedByCurrentUser(value);post.setLikeCount(count+(value==prev?0:value?1:-1));paint();
        },m->{post.setLikedByCurrentUser(prev);post.setLikeCount(count);paint();SceneManager.showToast(m,true);});
    }
    private void save(){
        SocialClient.run(save,Packet.createRequest(SAVE_POST,new Query(post.saved?"remove":"add",post.getId())),r->{
            post.saved=r.getData().getAsBoolean();paint();
            SceneManager.showToast(post.saved?"Đã lưu bài viết.":"Đã bỏ lưu.",false);
            if(!post.saved)refresh.run();
        },null);
    }
    private void toggle(){show(thread,!thread.isVisible());if(thread.isVisible()){loadComments(0);input.requestFocus();}}
    private void reply(Comment c){
        parent=c==null?0:c.getId();
        input.setPromptText(c==null?"Viết bình luận…":"Trả lời "+c.getUserFullName());
        show(cancelReply,c!=null);
        if(c!=null)input.requestFocus();
    }
    private void submit(){
        String value=input.getText().strip();
        if(value.isBlank() || send.isDisabled())return;
        var p=Packet.createRequest(ADD_COMMENT,Map.of("postId",post.getId(),"content",value,"parent",parent));
        SocialClient.run(send,p,r->{
            if(input.getText().strip().equals(value))input.clear();
            reply(null);post.setCommentCount(post.getCommentCount()+1);paint();
            show(thread,true);loadComments(0);
        },null);
    }
    private void loadComments(int offset){
        int version=++request;
        Packet p=Packet.createRequest(GET_COMMENTS,offset);p.setMessage(""+post.getId());
        SocialClient.run(null,p,r->{
            if(version!=request)return;
            if(offset==0)thread.getChildren().clear();
            Comment[] rows=r.getDataAs(Comment[].class);
            if(rows.length==0 && offset==0)thread.getChildren().add(label("Hãy viết bình luận đầu tiên.","meta"));
            for(Comment c:rows){
                var body=label(c.getContent(),"caption");body.setWrapText(true);
                var heart=action("heart","Thích bình luận",()->{});
                heart.setText(""+c.likes);
                heart.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("liked"),c.liked);
                heart.setOnAction(e->SocialClient.run(heart,Packet.createRequest(COMMENT_LIKE,new Query(c.liked?"remove":"add",c.getId(),"",post.getId())),ok->{
                    c.liked=!c.liked;c.likes+=c.liked?1:-1;heart.setText(""+c.likes);
                    heart.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("liked"),c.liked);
                },null));
                var actions=row(label(c.getUserFullName(),"strong"),label(TimeUtils.formatRelativeTime(c.getCreatedAt()),"meta"),space(),heart,action("corner-up-left","Trả lời",()->reply(c)));
                if(me==c.getUserId() || me==post.getUserId())actions.getChildren().add(action("trash-2","Xóa",()->confirm(DELETE_COMMENT,c.getId(),()->{
                    post.setCommentCount(post.getCommentCount()-1);paint();loadComments(0);
                })));
                VBox line=new VBox(4,actions,body);
                if(c.parent!=0)line.getStyleClass().add("reply");
                thread.getChildren().add(line);
            }
            if(rows.length==20){
                Button next=new Button("Bình luận trước");
                next.setOnAction(e->{thread.getChildren().remove(next);loadComments(offset+20);});
                thread.getChildren().add(next);
            }
        },null);
    }
    private void confirm(PacketType type,int id,Runnable done){
        Alert a=new Alert(Alert.AlertType.CONFIRMATION,type==DELETE_POST?"Xóa bài viết này?":"Xóa bình luận này?");
        if(a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)
            SocialClient.run(this,SocialClient.message(type,id),r->done.run(),null);
    }
    private void repost(){
        var input=new TextInputDialog();input.setTitle("Đăng lại bài viết");
        input.setHeaderText("Đăng lại công khai · Thêm lời nhắn nếu muốn");
        input.showAndWait().ifPresent(text->SocialClient.get(REPOST,new Query("repost",post.getId(),text,0),r->{
            SceneManager.showToast("Đã đăng lại lên trang cá nhân.",false);refresh.run();
        }));
    }
    private void share(){
        String link="dtpro://post/"+post.getId();
        var choices=new VBox(8);
        var pane=new ScrollPane(choices);pane.setPrefViewportHeight(310);pane.setPrefViewportWidth(360);
        var dialog=dialog("Chia sẻ bài viết",pane);
        choices.getChildren().add(button("copy","Sao chép liên kết",()->{
            var clip=new ClipboardContent();clip.putString(link);Clipboard.getSystemClipboard().setContent(clip);dialog.close();
        }));
        choices.getChildren().add(button("repeat","Đăng lại trên trang cá nhân",()->{dialog.close();repost();}));
        var note=label("Gửi vào hội thoại · Quyền xem bài gốc vẫn được giữ.","meta");
        note.setWrapText(true);choices.getChildren().add(note);
        SocialClient.get(GET_CONVERSATIONS,null,r->{
            for(var c:r.getDataAs(Conversation[].class)){
                Button b=button("send",c.getDisplayName(),()->{});
                b.setOnAction(e->{
                    var req=new Request.SendMessageRequest();req.setConversationId(c.getId());req.setType("TEXT");
                    req.setReceiverId(c.getOtherUserId());req.setContent(link);
                    SocialClient.run(b,Packet.createRequest(SEND_MESSAGE,req),ok->{dialog.close();SceneManager.showToast("Đã chia sẻ.",false);},null);
                });
                choices.getChildren().add(b);
            }
        });
        dialog.show();
    }
}
