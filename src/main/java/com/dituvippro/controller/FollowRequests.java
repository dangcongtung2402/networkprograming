package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.component.AvatarView;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import com.dituvippro.util.SceneManager;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.dituvippro.component.Ui.*;

final class FollowRequests {
    private final VBox rows=new VBox(12);
    private final int me=ClientSession.getInstance().getCurrentUser().getId();
    private final Runnable changed;
    private boolean followers;
    private FollowRequests(Runnable changed){this.changed=changed;}
    static void open(Runnable changed){
        var view=new FollowRequests(changed);
        var scroll=new ScrollPane(view.rows);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(320);
        var tabs=row(button("user-check","Chờ duyệt",()->view.load(false)),button("users","Đang theo dõi tôi",()->view.load(true)));
        var panel=new VBox(12,tabs,scroll);panel.setPrefWidth(488);
        dialog("Người theo dõi",panel).show();view.load(false);
    }
    private void load(boolean accepted){
        load(accepted,0);
    }
    private int generation;
    private void load(boolean accepted,int after){
        int current=++generation;
        followers=accepted;
        if(after==0)rows.getChildren().clear();
        var spinner=new ProgressIndicator();
        rows.getChildren().add(spinner);
        var packet=Packet.createRequest(PacketType.PEOPLE,new Query(accepted?"followers":"requests",me,"",after));
        SocialClient.run(null,packet,res->{
            if(current!=generation)return;
            rows.getChildren().remove(spinner);
            Person[] list=res.getDataAs(Person[].class);
            for(Person p:list){
                var avatar=new AvatarView(18);avatar.setUser(p.id(),p.name(),p.avatar(),false);
                var line=row(avatar,new VBox(label(p.name(),"strong"),label("@"+p.username(),"meta")),space());
                if(accepted)line.getChildren().add(button("user-minus","Gỡ",()->{
                    if(new Alert(Alert.AlertType.CONFIRMATION,"Gỡ "+p.name()+" khỏi danh sách người theo dõi?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)
                        review(line,p,"dismiss");
                }));
                else line.getChildren().addAll(button("check","Duyệt",()->review(line,p,"accept")),
                        button("x","Từ chối",()->review(line,p,"reject")));
                rows.getChildren().add(line);
            }
            if(rows.getChildren().isEmpty())rows.getChildren().add(label(accepted?"Chưa có người theo dõi.":"Không có yêu cầu đang chờ.","meta"));
            if(list.length==40){
                var more=button("chevron-down","Xem thêm",()->load(accepted,list[list.length-1].id()));
                more.addEventFilter(javafx.event.ActionEvent.ACTION,e->rows.getChildren().remove(more));
                rows.getChildren().add(more);
            }
        },msg->{
            if(current!=generation)return;
            rows.getChildren().remove(spinner);
            rows.getChildren().add(label(msg,"error-note"));
        });
    }
    private void review(HBox line,Person p,String action){
        SocialClient.run(line,Packet.createRequest(PacketType.FOLLOW,new Query(action,p.id())),res->{
            changed.run();load(followers);
            SceneManager.showToast("Đã cập nhật danh sách.",false);
        },null);
    }
}
