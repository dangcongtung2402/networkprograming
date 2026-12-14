package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.component.*;
import com.dituvippro.model.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import com.dituvippro.viewmodel.FeedViewModel;
import com.dituvippro.util.*;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.Node;
import java.util.*;
import static com.dituvippro.component.Ui.*;
import static com.dituvippro.protocol.PacketType.*;

public class FeedController {
    @FXML private ScrollPane scroll;
    @FXML private VBox stream,intro,postsContainer,aside,quick;
    @FXML private Button more;
    private final FeedViewModel vm=new FeedViewModel();
    private final User me=ClientSession.getInstance().getCurrentUser();
    private MainController nav;
    private Query query;
    private int rendered;
    private final GridPane grid=new GridPane();


    public void start(MainController main,Query q) {
        nav=main; query=q;
        aside.visibleProperty().bind(scroll.widthProperty().greaterThan(918));
        aside.managedProperty().bind(aside.visibleProperty());
        quick.visibleProperty().bind(scroll.widthProperty().greaterThan(1380));
        quick.managedProperty().bind(quick.visibleProperty());
        more.disableProperty().bind(vm.busy);
        more.visibleProperty().bind(vm.more);
        more.managedProperty().bind(vm.more);
        var loading=new ProgressIndicator();
        loading.visibleProperty().bind(vm.busy);
        loading.managedProperty().bind(vm.busy);
        Label error=label("","error-note");
        error.textProperty().bind(vm.error);
        error.visibleProperty().bind(vm.error.isNotEmpty());
        error.managedProperty().bind(error.visibleProperty());
        stream.getChildren().addAll(loading,error);
        String mode=q.mode();
        if(mode.equals("home")){
            var stories=new StoryBar(nav);
            intro.getChildren().addAll(stories,new LiveShelf());
            var composer=button("edit-3","Bạn đang nghĩ gì, "+me.getFullName()+"?",()->Composer.open(false,null,nav::onNavFeed));
            composer.getStyleClass().add("prompt");
            HBox.setHgrow(composer,Priority.ALWAYS);composer.setMaxWidth(Double.MAX_VALUE);
            var send=button("send","Đăng trạng thái",composer::fire);
            send.getStyleClass().setAll("button","primary");
            var create=panel(row(avatar(me,21),composer),row(button("image","Ảnh",composer::fire),button("video","Video",()->Composer.openVideo(nav::onNavFeed)),
                action("refresh-cw","Làm mới",nav::onNavFeed),space(),send));
            create.getChildren().add(LiveController.bar());
            intro.getChildren().add(create);
            profile(me.getId(),aside);
        } else {
            String title=switch(mode){
                case "saved" -> "Đã lưu";
                case "search" -> "Tìm kiếm";
                case "profile" -> "Trang cá nhân";
                case "explore" -> "Khám phá";
                case "tag" -> "Khám phá · "+q.text();
                default -> "Bài viết";
            };
            intro.getChildren().add(row(label(title,"page-title"),space(),action("refresh-cw","Làm mới",this::refresh)));
            if(mode.equals("profile"))profile(q.id(),intro);
            if(mode.equals("search")) search();
            if(mode.equals("explore") || mode.equals("tag")){
                var topics=new FlowPane(8,8);
                var field=new TextField();field.setPromptText("Tìm hashtag, ví dụ #ĐàNẵng");
                HBox.setHgrow(field,Priority.ALWAYS);
                var find=button("search","Tìm",()->{
                    try{var term=Hashtags.append("",field.getText());
                        if(term.isEmpty() || term.contains(" "))throw new IllegalArgumentException("Nhập một hashtag.");
                        nav.page(new Query("tag",0,term,0),null);
                    }catch(IllegalArgumentException ex){SceneManager.showToast(ex.getMessage(),true);}
                });
                field.setOnAction(e->find.fire());
                intro.getChildren().addAll(row(field,find),topics);
                SocialClient.get(DISCOVER,null,r->{
                    topics.getChildren().add(button("grid","Tất cả",nav::onNavExplore));
                    for(String tag:r.getDataAs(String[].class)){
                        Button b=new Button(tag);b.getStyleClass().add(tag.equals(q.text())?"primary":"soft");
                        b.setOnAction(e->nav.page(new Query("tag",0,tag,0),null));topics.getChildren().add(b);
                    }
                });
            }
        }
        if(!mode.equals("search") || !q.text().isEmpty())more();
        suggestions();
    }
    private void refresh(){
        switch(query.mode()){
            case "home" -> nav.onNavFeed();
            case "saved" -> nav.onNavSaved();
            case "profile" -> nav.profile(query.id());
            case "explore" -> nav.onNavExplore();
            default -> nav.page(query,null);
        }
    }
    private static AvatarView avatar(User u,int size){
        var v=new AvatarView(size);v.setUser(u.getId(),u.getFullName(),u.getAvatarPath(),false);return v;
    }
    private static VBox panel(Node... nodes){
        var box=new VBox(12,nodes);box.getStyleClass().add("surface");return box;
    }
    private void profile(int id,VBox target){
        VBox box=panel(new ProgressIndicator());
        target.getChildren().add(box);
        box.setAlignment(Pos.CENTER);
        SocialClient.get(PEOPLE,new Query("profile",id),res->{
            Person[] people=res.getDataAs(Person[].class);
            if(people.length==0){box.getChildren().setAll(new Label("Không tìm thấy tài khoản"));return;}
            Person p=people[0];
            var name=label(p.name(),"section");
            var bio=label(p.bio(),"meta");bio.setWrapText(true);
            boolean restricted=p.locked() && id!=me.getId() && !p.followed();
            var counts=row(stat(p.posts(),"Bài viết",()->nav.profile(id)),
                stat(p.followers(),"Người theo dõi",()->list("followers",id)),
                stat(p.following(),"Đang theo dõi",()->list("following",id)));
            counts.setAlignment(Pos.CENTER);counts.setSpacing(1);
            box.getChildren().setAll(avatar(p.user(),36),name,label("@"+p.username(),"meta"),counts);
            if(restricted){
                counts.setDisable(true);
                box.getChildren().add(label("Tài khoản riêng tư","meta"));
            }else if(query.mode().equals("profile"))box.getChildren().add(bio);
            if(id==me.getId()){
                var edit=button("edit-2","Chỉnh sửa hồ sơ",nav::editProfile);
                edit.getStyleClass().add("soft");edit.setMaxWidth(Double.MAX_VALUE);
                box.getChildren().add(edit);
                if(target==intro)box.getChildren().add(row(space(),button("bookmark","Đã lưu",nav::onNavSaved),
                    button("user-check","Yêu cầu theo dõi",()->FollowRequests.open(this::refresh)),space()));
            }else{
                HBox actions=row(follow(p),button("send","Nhắn tin",()->nav.openChatWithUser(p.user())));
                actions.setAlignment(Pos.CENTER);box.getChildren().add(actions);
                if(target==intro)ChatTools.request(new Query("blocked",id),v->{
                    boolean blocked=v.getData().getAsBoolean();
                    actions.getChildren().add(button("slash",blocked?"Bỏ chặn":"Chặn",()->ChatTools.block(id,blocked,this::refresh)));
                });
            }
        });
    }
    private Button stat(int n,String text,Runnable run){
        Button b=new Button(n+"\n"+text);
        b.getStyleClass().add("stat");b.setOnAction(e->run.run());
        return b;
    }
    private void list(String mode,int id){
        VBox lines=new VBox(8);
        TextField find=new TextField();find.setPromptText("Lọc theo tên");
        ScrollPane pane=new ScrollPane(lines);pane.setFitToWidth(true);pane.setPrefViewportHeight(360);
        VBox content=new VBox(12,find,pane);content.setPrefWidth(420);
        var dialog=dialog(mode.equals("followers")?"Người theo dõi":"Đang theo dõi",content);
        var timer=new javafx.animation.PauseTransition(javafx.util.Duration.millis(300));
        timer.setOnFinished(e->{
            String s=find.getText();
            SocialClient.get(PEOPLE,new Query(mode,id,s,0),r->{
                if(s.equals(find.getText())) fillPeople(lines,r.getDataAs(Person[].class),40,dialog);
            });
        });
        find.textProperty().addListener((o,a,b)->timer.playFromStart());
        timer.play();dialog.show();
    }
    private Button follow(Person p){
        boolean remove=p.followed() || p.pending();
        Button b=new Button(p.followed()?"Bỏ theo dõi":p.pending()?"Hủy yêu cầu":"Theo dõi");
        b.getStyleClass().add("soft");
        b.setOnAction(e->SocialClient.run(b,Packet.createRequest(FOLLOW,new Query(remove?"remove":"add",p.id())),r->{
            SceneManager.showToast(switch(r.getData().getAsString()){
                case "pending" -> "Đã gửi yêu cầu theo dõi.";
                case "following" -> "Đang theo dõi "+p.name();
                default -> p.pending()?"Đã hủy yêu cầu.":"Đã bỏ theo dõi.";
            },false);
            refresh();
        },null));
        return b;
    }
    private void fillPeople(VBox lines,Person[] people,int limit,Dialog<Void> dialog){
        lines.getChildren().clear();
        for(var p:people){
            Button name=new Button(p.name());
            name.getStyleClass().add("person");name.setMinWidth(0);name.setMaxWidth(Double.MAX_VALUE);
            name.setOnAction(e->{if(dialog!=null)dialog.close();nav.profile(p.id());});
            HBox.setHgrow(name,Priority.ALWAYS);
            var row=row(avatar(p.user(),17),name);
            if(p.id()!=me.getId() && dialog==null)row.getChildren().add(follow(p));
            lines.getChildren().add(row);
            if(lines.getChildren().size()==limit)break;
        }
        if(people.length==0)lines.getChildren().add(label("Chưa có tài khoản phù hợp.","meta"));
    }
    private void suggestions(){
        var people=new VBox(12);
        var box=panel(row(label("Gợi ý cho bạn","section"),space(),action("users","Bạn bè",nav::onNavFriends)),people);
        aside.getChildren().add(box);
        SocialClient.get(PEOPLE,new Query("suggest",me.getId()),r->fillPeople(people,r.getDataAs(Person[].class),4,null));
        conversations(aside,false);
    }
    private void conversations(VBox target,boolean searching){
        var lines=new VBox(8);
        SocialClient.get(GET_CONVERSATIONS,null,r->{
            var all=r.getDataAs(Conversation[].class);
            if(!searching){
                var chats=new VBox(16);
                var find=new TextField();find.setPromptText("Tìm tin nhắn…");
                var filters=new HBox(6);
                var selected=new javafx.beans.property.SimpleIntegerProperty(0);
                Runnable render=()->{
                    chats.getChildren().clear();
                    for(var c:all){
                        if(selected.get()==1 && c.isGroup() || selected.get()==2 && !c.isGroup())continue;
                        if(!c.getDisplayName().toLowerCase().contains(find.getText().strip().toLowerCase()))continue;
                        var avatar=new AvatarView(20);
                        avatar.setUser(c.isGroup()?-c.getId():c.getOtherUserId(),c.getDisplayName(),c.getDisplayAvatar(),c.isOtherOnline());
                        var title=label(c.getDisplayName(),"strong");
                        var sub=label(LiveRoom.linkId(c.getLastMessage())>0?"Lời mời xem trực tiếp":c.getLastMessage(),"meta");sub.setMaxWidth(156);
                        var names=new VBox(4,title,sub);names.setMinWidth(0);HBox.setHgrow(names,Priority.ALWAYS);
                        var item=row(avatar,names);
                        if(c.getUnreadCount()>0)item.getChildren().add(label(""+c.getUnreadCount(),"badge"));
                        item.setOnMouseClicked(e->nav.conversation(c));item.setFocusTraversable(true);
                        item.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER)nav.conversation(c);});
                        item.getStyleClass().add("quick-item");chats.getChildren().add(item);
                        if(chats.getChildren().size()>=8)break;
                    }
                    if(chats.getChildren().isEmpty())chats.getChildren().add(label("Chưa có cuộc trò chuyện.","meta"));
                    for(int i=0;i<3;i++)filters.getChildren().get(i).pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"),selected.get()==i);
                };
                for(String mode:List.of("Tất cả","Cá nhân","Nhóm")){
                    var b=new Button(mode);b.getStyleClass().add("filter");int i=filters.getChildren().size();
                    b.setOnAction(e->{selected.set(i);render.run();});filters.getChildren().add(b);
                }
                find.textProperty().addListener((o,a,b)->render.run());render.run();
                quick.getChildren().setAll(panel(row(label("Tin nhắn","page-title"),space(),action("external-link","Mở tin nhắn",nav::onNavChat)),find,filters,chats));
            }
            for(var c:all){
                if(!searching && !c.isGroup())continue;
                if(searching && (!c.isGroup() || !c.getDisplayName().toLowerCase().contains(query.text().toLowerCase())))continue;
                var b=button("users",c.getDisplayName()+"  ·  "+c.getMemberCount(),()->nav.conversation(c));
                b.setMaxWidth(Double.MAX_VALUE);b.getStyleClass().add("person");
                lines.getChildren().add(b);
                if(lines.getChildren().size()==5)break;
            }
            if(!lines.getChildren().isEmpty())target.getChildren().add(panel(label(searching?"Nhóm":"Nhóm của bạn","section"),lines));
        });
    }
    private void search(){
        String key="recent."+ClientSession.getInstance().getServerHost()+"."+ClientSession.getInstance().getServerPort()+"."+me.getId();
        key="recent."+Integer.toHexString(key.hashCode());
        final String pref=key;
        var history=new LinkedHashSet<String>();
        if(!query.text().isBlank())history.add(query.text());
        history.addAll(Arrays.asList(Theme.prefs.get(pref,"").split("\n")));history.remove("");
        Theme.prefs.put(pref,String.join("\n",history.stream().limit(6).map(t->t.substring(0,Math.min(150,t.length()))).toList()));
        if(query.text().isBlank()){
            VBox box=panel(label("Tìm kiếm gần đây","section"));
            history.forEach(term->box.getChildren().add(button("search",term,()->nav.page(new Query("search",0,term,0),null))));
            if(!history.isEmpty())box.getChildren().add(button("trash-2","Xóa lịch sử",()->{Theme.prefs.remove(pref);refresh();}));
            else box.getChildren().add(label("Nhập tên, từ khóa hoặc hashtag vào ô tìm kiếm.","meta"));
            intro.getChildren().add(box);return;
        }
        var lines=new VBox(8);
        intro.getChildren().add(panel(label("Tài khoản","section"),lines));
        SocialClient.get(PEOPLE,new Query("search",me.getId(),query.text(),0),r->fillPeople(lines,r.getDataAs(Person[].class),8,null));
        conversations(intro,true);
    }
    @FXML private void more(){
        vm.load(query,()->{
            if(vm.posts.isEmpty()){
                postsContainer.getChildren().setAll(new EmptyStateView("Chưa có bài viết","Thử tìm chủ đề khác hoặc kết nối thêm bạn bè.","Tìm bạn",nav::onNavFriends));
                return;
            }
            boolean gallery=Set.of("profile","explore").contains(query.mode());
            if(gallery && rendered==0){
                grid.setHgap(8);grid.setVgap(8);
                for(int i=0;i<3;i++){var c=new ColumnConstraints();c.setPercentWidth(33.33);grid.getColumnConstraints().add(c);}
                postsContainer.getChildren().add(grid);
            }
            for(;rendered<vm.posts.size();rendered++){
                Post p=vm.posts.get(rendered);
                if(gallery) tile(p,rendered);
                else postsContainer.getChildren().add(card(p));
            }
        });
    }
    private PostCard card(Post p){
        return new PostCard(p,ignored->refresh(),nav::profile,tag->nav.page(new Query("tag",0,tag,0),null));
    }
    private void tile(Post p,int i){
        StackPane box=new StackPane();
        box.setMinSize(0,0);box.setPrefWidth(180);
        box.prefHeightProperty().bind(grid.widthProperty().subtract(16).divide(3));
        box.setMaxHeight(Region.USE_PREF_SIZE);box.getStyleClass().add("tile");
        var mask=new javafx.scene.shape.Rectangle();
        mask.widthProperty().bind(box.widthProperty());mask.heightProperty().bind(box.heightProperty());mask.setArcWidth(20);mask.setArcHeight(20);
        box.setClip(mask);
        if(VideoFiles.video(p.getImagePath())){
            var tile=new VBox(8,icon("play-circle"),label("Video","strong"));tile.setAlignment(Pos.CENTER);
            box.getChildren().add(tile);
        }else if(p.photoCount>0){
            var view=new PhotoView();
            view.image.fitWidthProperty().unbind();
            view.image.fitWidthProperty().bind(box.widthProperty());view.image.setFitHeight(0);
            view.load(SocialClient.message(GET_POST_IMAGE,p.getId()),()->{
                var img=view.image.getImage();
                double size=Math.min(img.getWidth(),img.getHeight());
                view.image.setViewport(new javafx.geometry.Rectangle2D((img.getWidth()-size)/2,(img.getHeight()-size)/2,size,size));
            });
            view.setMouseTransparent(true);box.getChildren().add(view);
        } else {
            Label caption=label(p.getContent(),"strong");caption.setWrapText(true);caption.setMaxHeight(108);
            box.getChildren().add(caption);
        }
        var count=label(p.getLikeCount()+" thích   "+p.getCommentCount()+" bình luận","badge");
        count.visibleProperty().bind(box.hoverProperty().or(box.focusedProperty()));
        box.getChildren().add(count);box.setFocusTraversable(true);
        Runnable open=()->{
            var pane=new ScrollPane(card(p));pane.setFitToWidth(true);pane.setPrefViewportWidth(560);pane.setPrefViewportHeight(480);
            dialog("Bài viết",pane).show();
        };
        box.setOnMouseClicked(e->open.run());
        box.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER)open.run();});
        grid.add(box,i%3,i/3);
    }
}
