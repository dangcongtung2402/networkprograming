package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.component.*;
import com.dituvippro.model.*;
import com.dituvippro.model.Social.Query;
import com.dituvippro.protocol.*;
import com.dituvippro.util.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import java.util.function.Consumer;
import static com.dituvippro.component.Ui.*;

final class ChatTools {
    private static final int PAGE=40;
    static void request(Query q,Consumer<Packet> done){
        SocialClient.get(PacketType.CHAT_ACTION,q,done);
    }
    static void prompt(String title,String hint,String initial,Consumer<String> action){
        var input=new TextInputDialog(initial);
        input.initOwner(SceneManager.getPrimaryStage());
        input.setTitle(title);input.setHeaderText(hint);
        input.showAndWait().ifPresent(action);
    }
    static boolean confirm(String text){
        return new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.OK,ButtonType.CANCEL).showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    static void join(String value,Consumer<Integer> open){
        prompt("Tham gia nhóm","Dán liên kết dtpro://join/…",value,link->
            request(new Query("join",0,link,0),p->open.accept(p.getData().getAsInt())));
    }
    static void block(int other,boolean current,Runnable done){
        String title=current?"Bỏ chặn người này?":"Chặn người này? Liên hệ trực tiếp và theo dõi giữa hai tài khoản sẽ dừng.";
        if(confirm(title))request(new Query(current?"unblock":"block",other),r->{
            SceneManager.showToast(current?"Đã bỏ chặn.":"Đã chặn người dùng.",false);done.run();
        });
    }
    static void menu(ContextMenu menu,Message msg,boolean manage,boolean group){
        if(msg.recalled || "SYSTEM".equals(msg.getType())){menu.getItems().clear();return;}
        int id=msg.getConversationId(),mid=msg.getId();
        var react=new Menu("Cảm xúc",icon("smile"));
        for(String emoji:new String[]{"❤","👍","😂","😮","😢","😡",""}){
            var item=new MenuItem(emoji.isEmpty()?"Gỡ cảm xúc":emoji);
            item.setOnAction(e->request(new Query("react",id,emoji,mid),p->{}));
            react.getItems().add(item);
        }
        menu.getItems().add(react);
        if(!group || manage){
            var pin=new MenuItem(msg.pinned?"Bỏ ghim":"Ghim tin nhắn",icon("bookmark"));
            pin.setOnAction(e->request(new Query(msg.pinned?"unpin":"pin",id,"",mid),r->
                SceneManager.showToast(msg.pinned?"Đã bỏ ghim.":"Đã ghim tin nhắn.",false)));
            menu.getItems().add(pin);
        }
        if(msg.getSenderId()==ClientSession.getInstance().getCurrentUser().getId()){
            if("TEXT".equals(msg.getType())){
                var edit=new MenuItem("Chỉnh sửa",icon("edit-2"));
                edit.setOnAction(e->prompt("Chỉnh sửa tin nhắn","Nội dung mới",msg.getContent(),text->{
                    if(text.isBlank()){SceneManager.showToast("Nhập nội dung tin nhắn.",true);return;}
                    request(new Query("edit",id,text,mid),r->SceneManager.showToast("Đã sửa tin nhắn.",false));
                }));
                menu.getItems().add(edit);
            }
            var remove=new MenuItem("Thu hồi",icon("trash-2"));
            remove.setOnAction(e->{if(confirm("Thu hồi tin nhắn với tất cả mọi người?"))
                request(new Query("recall",id,"",mid),r->SceneManager.showToast("Đã thu hồi tin nhắn.",false));});
            menu.getItems().add(remove);
        }
    }

    static void render(Conversation c,ChatState state,VBox actions,VBox banner,Runnable manage,Runnable refresh){
        int id=c.getId();
        actions.getChildren().clear();banner.getChildren().clear();
        if(c.isGroup()){
            actions.getChildren().add(button("users",state.manage()?"Quản lý nhóm":"Thành viên",manage));
            actions.getChildren().add(button(state.muted()?"bell":"bell-off",state.muted()?"Bật thông báo":"Tắt thông báo",()->
                request(new Query("mute",id,state.muted()?"off":"on",0),r->{
                    SceneManager.showToast(state.muted()?"Đã bật thông báo nhóm.":"Đã tắt thông báo nhóm.",false);refresh.run();
                })));
            if(state.manage()){
                actions.getChildren().add(button("edit-2","Tên và ảnh nhóm",manage));
                actions.getChildren().add(button("link","Tạo liên kết mời",()->{
                    if(confirm("Tạo liên kết mới có hạn 7 ngày? Liên kết cũ sẽ hết hiệu lực."))
                        request(new Query("invite",id),p->{
                            var clip=new ClipboardContent();clip.putString(p.getData().getAsString());
                            Clipboard.getSystemClipboard().setContent(clip);
                            SceneManager.showToast("Đã sao chép liên kết mời, có hiệu lực 7 ngày.",false);
                        });
                }));
                actions.getChildren().add(button("x-circle","Thu hồi liên kết",()->request(new Query("revoke",id),p->SceneManager.showToast("Đã thu hồi liên kết.",false))));
                actions.getChildren().add(button("bookmark","Ghim thông báo",()->prompt("Thông báo nhóm","Để trống để bỏ ghim · tối đa 500 ký tự",state.notice(),
                        text->request(new Query("notice",id,text,0),r->refresh.run()))));
            }
            if(!state.notice().isBlank()){
                var announcement=label("Thông báo nhóm · "+state.notice(),"strong");
                announcement.setWrapText(true);announcement.setMaxHeight(64);announcement.setTooltip(new Tooltip(state.notice()));
                banner.getChildren().add(announcement);
            }
        }else{
            if(state.blocked())banner.getChildren().add(label("Liên hệ này đang bị chặn.","error-note"));
            actions.getChildren().add(button("slash",state.blocking()?"Bỏ chặn":"Chặn người dùng",()->block(c.getOtherUserId(),state.blocking(),refresh)));
        }
        if(state.pin()!=null){
            var pin=state.pin();
            var link=button("bookmark","Đã ghim · "+ChatFeedback.shorten(pin.getContent()),()->dialog("Tin nhắn đã ghim",new MessageBubble(pin)).show());
            link.setMaxWidth(Double.MAX_VALUE);banner.getChildren().add(link);
        }
        show(banner,!banner.getChildren().isEmpty());
        actions.getChildren().add(button("folder","Kho ảnh, video và tệp",()->library(id)));
    }

    private static void library(int id){
        VBox lines=new VBox(8);
        var scroll=new ScrollPane(lines);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(390);
        var filter=new ComboBox<String>();filter.getItems().addAll("Tất cả","Ảnh","Video","Tệp","Ghi âm");filter.setValue("Tất cả");
        var panel=new VBox(12,filter,scroll);panel.setPrefWidth(470);
        var view=dialog("Kho nội dung chung",panel);
        filter.setOnAction(e->lines.getChildren().forEach(n->show(n,n.getUserData()==null || filter.getValue().equals("Tất cả") || filter.getValue().equals(n.getUserData()))));
        view.show();page(id,0,lines,filter);
    }
    private static void page(int id,int before,VBox lines,ComboBox<String> filter){
        request(new Query("media",id,"",before),p->{
            var result=p.getDataAs(Message[].class);
            for(int i=result.length-1;i>=0;i--){
                Message m=result[i];
                String category=switch(m.getType()){
                    case "IMAGE"->"Ảnh";case "VOICE"->"Ghi âm";
                    default->VideoFiles.video(m.getFileName())?"Video":"Tệp";
                };
                var b=button("paperclip",category+" · "+m.getFileName()+" · "+m.getSenderFullName(),()->dialog("Tệp đã chia sẻ",new MessageBubble(m)).show());
                b.setMaxWidth(Double.MAX_VALUE);b.setUserData(category);
                show(b,filter.getValue().equals("Tất cả") || filter.getValue().equals(category));
                lines.getChildren().add(b);
            }
            if(result.length==PAGE){
                var more=new Button("Xem thêm");more.setOnAction(e->{lines.getChildren().remove(more);page(id,result[0].getId(),lines,filter);});
                lines.getChildren().add(more);
            }
            if(lines.getChildren().isEmpty())lines.getChildren().add(label("Chưa có nội dung được chia sẻ.","meta"));
        });
    }
}
