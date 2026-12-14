package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.component.AvatarView;
import com.dituvippro.model.LiveRoom;
import com.dituvippro.model.Social.Query;
import javafx.scene.layout.*;
import javafx.scene.control.*;
import static com.dituvippro.protocol.PacketType.*;
import static com.dituvippro.component.Ui.*;

/** Re-query only while the home feed is attached. No polling or camera previews. */
final class LiveShelf extends VBox {
    private ClientEventDispatcher.Subscription subscription;
    private long version;
    LiveShelf(){
        super(8);
        getStyleClass().add("surface");
        show(this,false);
        sceneProperty().addListener((o,prior,current)->{
            if(subscription!=null)subscription.close();
            version++;
            if(current!=null){
                subscription=ClientEventDispatcher.getInstance().addListener(LIVE_FEED,p->refresh());
                refresh();
            }
        });
    }
    private void refresh(){
        if(getScene()==null)return;
        long ticket=++version;
        SocialClient.get(LIVE_CONTROL,new Query("list",0),response->{
            if(ticket!=version || getScene()==null)return;
            var rooms=response.getDataAs(LiveRoom[].class);
            getChildren().clear();
            show(this,rooms.length>0);
            if(rooms.length==0)return;
            var badge=label("TRỰC TIẾP","live-badge");badge.setGraphic(icon("radio"));
            getChildren().add(row(badge,label("Bạn bè và người bạn theo dõi","strong")));
            var cards=new VBox(8);
            for(var room:rooms){
                var avatar=new AvatarView(20);avatar.setUser(room.host(),room.name(),room.avatar(),true);
                var title=label(room.title(),"strong");title.setTooltip(new Tooltip(room.title()));
                var name=label(room.name(),"meta");
                var detail=new VBox(2,title,name);
                if(!room.invitedBy().isBlank())detail.getChildren().add(label(room.invitedBy()+" đã mời bạn xem","live-byline"));
                detail.setMinWidth(0);HBox.setHgrow(detail,Priority.ALWAYS);
                var watch=button("play","Xem ngay",()->{});
                watch.getStyleClass().add("soft");
                watch.setOnAction(e->LiveController.watch(watch,room.id()));
                cards.getChildren().add(row(avatar,detail,watch));
            }
            if(rooms.length>3){
                var scroll=new ScrollPane(cards);scroll.setFitToWidth(true);
                scroll.setPrefViewportHeight(212);getChildren().add(scroll);
            }else getChildren().add(cards);
        });
    }
}
