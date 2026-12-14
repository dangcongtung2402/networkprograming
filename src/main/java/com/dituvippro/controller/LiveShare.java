package com.dituvippro.controller;

import com.dituvippro.client.SocialClient;
import com.dituvippro.component.AvatarView;
import com.dituvippro.model.*;
import com.dituvippro.protocol.*;
import com.dituvippro.util.Theme;
import javafx.css.PseudoClass;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.util.*;
import static com.dituvippro.component.Ui.*;
import static com.dituvippro.protocol.PacketType.*;

final class LiveShare {
    private final LiveRoom room;
    private final boolean invite;
    private final VBox rows=new VBox(8);
    private final Label result=label("Đang tải…","meta");
    private final TextField field=new TextField();
    private final List<HBox> choices=new ArrayList<>();
    private final Set<String> sent;

    LiveShare(Stage owner,LiveRoom room,boolean invite,Set<String> sent){
        this.room=room;this.invite=invite;this.sent=sent;
        var dialog=new Dialog<Void>();
        dialog.initOwner(owner);dialog.setTitle(invite?"Mời bạn bè":"Chia sẻ buổi phát");
        var pane=dialog.getDialogPane();
        pane.getStylesheets().setAll(owner.getScene().getStylesheets());
        pane.pseudoClassStateChanged(PseudoClass.getPseudoClass("dark"),Theme.dark);
        pane.getButtonTypes().add(ButtonType.CLOSE);
        ((Button)pane.lookupButton(ButtonType.CLOSE)).setText("Xong");
        var list=new ScrollPane(rows);
        list.setFitToWidth(true);list.setPrefViewportHeight(252);
        list.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        var headline=label(invite?"Mời bạn bè xem cùng":"Gửi vào hội thoại","section");
        var note=label(invite && room.canInviteGuests()?"Bạn có thể mời thêm bạn bè vào buổi phát này."
            :room.host()==com.dituvippro.client.ClientSession.getInstance().getCurrentUser().getId() && invite
                ?"Chọn bạn bè để gửi lời mời qua tin nhắn."
                :"Liên kết chỉ dành cho người đã có quyền xem.","meta");
        note.setWrapText(true);result.setWrapText(true);
        note.setMinHeight(Region.USE_PREF_SIZE);result.setMinHeight(Region.USE_PREF_SIZE);
        rows.getStyleClass().add("live-lines");
        field.setPromptText(invite?"Tìm bạn bè…":"Tìm người hoặc nhóm…");
        field.setAccessibleText(field.getPromptText());
        field.textProperty().addListener((o,a,b)->filter());
        var box=new VBox(12,headline,note);
        if(!invite)box.getChildren().add(button("copy","Sao chép liên kết",()->{
            var clip=new ClipboardContent();clip.putString(room.link());Clipboard.getSystemClipboard().setContent(clip);
            result.setText("Đã sao chép. Dán vào ô tìm kiếm DTPRO để mở.");
        }));
        box.getChildren().addAll(field,list,result);box.setPrefWidth(416);pane.setContent(box);
        SocialClient.run(null,new Packet(invite?GET_FRIENDS:GET_CONVERSATIONS),r->{
            if(invite){
                var people=r.getDataAs(User[].class);
                Arrays.sort(people,Comparator.comparing(User::isOnline).reversed());
                for(var u:people)if(u.getId()!=room.host())
                    add(u.getId(),0,u.getFullName(),u.getAvatarPath(),u.isOnline(),u.isOnline()?"Đang hoạt động":"Ngoại tuyến");
            }else for(var c:r.getDataAs(Conversation[].class)){
                if(!c.isGroup() && c.getOtherUserId()==room.host())continue;
                add(c.isGroup()?0:c.getOtherUserId(),c.getId(),c.getDisplayName(),c.getDisplayAvatar(),c.isOtherOnline(),c.getDisplayStatus());
            }
            rows.getChildren().setAll(choices);filter();
        },result::setText);
        dialog.show();field.requestFocus();
    }

    private void add(int peer,int conversation,String name,String image,boolean online,String subtitle){
        String key=peer==0?"group"+conversation:"person"+peer;
        var avatar=new AvatarView(17);avatar.setUser(peer==0?-conversation:peer,name,image,online);
        var labels=new VBox(2,label(name,"strong"),label(subtitle,"meta"));
        labels.setMinWidth(0);HBox.setHgrow(labels,Priority.ALWAYS);
        var send=button("send",invite?"Mời":"Gửi",()->{});
        send.getStyleClass().add("soft");
        Runnable done=()->{send.setText("Đã gửi");send.setGraphic(icon("check"));send.setDisable(true);};
        if(sent.contains(key))done.run();
        send.setOnAction(e->{
            var req=new Request.SendMessageRequest();
            req.liveInvite=invite;req.setConversationId(conversation);req.setType("TEXT");req.setReceiverId(peer);req.setContent(room.link());
            result.setText("Đang gửi…");
            SocialClient.run(send,Packet.createRequest(SEND_MESSAGE,req),r->{
                sent.add(key);done.run();result.setText((invite?"Đã mời ":"Đã chia sẻ với ")+name+".");
            },result::setText);
        });
        var item=row(avatar,labels,send);item.setUserData(name.toLowerCase(Locale.ROOT));choices.add(item);
    }
    private void filter(){
        String term=field.getText().strip().toLowerCase(Locale.ROOT);
        int visible=0;
        for(var item:choices){
            boolean match=item.getUserData().toString().contains(term);
            show(item,match);if(match)visible++;
        }
        result.setText(visible==0?(term.isBlank()?(invite?"Chưa có bạn để mời.":"Chưa có hội thoại phù hợp."):"Không có kết quả."):"");
    }
}
