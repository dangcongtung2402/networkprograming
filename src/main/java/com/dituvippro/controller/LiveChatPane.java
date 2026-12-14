package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.component.AvatarView;
import com.dituvippro.model.LiveRoom;
import com.dituvippro.model.LiveRoom.*;
import com.dituvippro.model.Social.Query;
import com.dituvippro.protocol.Packet;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import java.util.*;
import static com.dituvippro.component.Ui.*;
import static com.dituvippro.protocol.PacketType.*;

final class LiveChatPane extends VBox implements AutoCloseable {
    private final LiveRoom room;
    private final VBox lines=new VBox(12);
    private final ScrollPane scroll=new ScrollPane(lines);
    private final TextField field=new TextField();
    private final Button send=action("send","Gửi bình luận",this::send);
    private final Button jump=button("arrow-down","Bình luận mới",this::bottom);
    private final Label empty=label("Hãy mở đầu cuộc trò chuyện.","meta");
    private final Label error=label("","error-note");
    private final Label reaction=label("","live-heart-note");
    private final Button heart=button("heart","0",this::like);
    private final Label viewers=label("","meta");
    private final PauseTransition clearReaction=new PauseTransition(Duration.seconds(2));
    private final ClientEventDispatcher.Subscription updates;
    private final NavigableMap<Long,Comment> comments=new TreeMap<>();
    private long version=-1;
    private boolean closed;

    LiveChatPane(LiveRoom room){
        super(12);
        this.room=room;
        getStyleClass().add("live-chat");
        setPrefWidth(326);setMinWidth(270);setMaxWidth(440);
        viewers.setGraphic(icon("eye"));heart.getStyleClass().add("live-heart");
        heart.setTooltip(new Tooltip("Thả tim"));heart.setAccessibleText("Thả tim");
        counts(room.viewers(),room.hearts());
        scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(72);scroll.setMaxWidth(Double.MAX_VALUE);
        lines.setFillWidth(true);lines.getStyleClass().add("live-lines");
        var body=new StackPane(scroll,empty,jump);
        StackPane.setAlignment(jump,Pos.BOTTOM_CENTER);
        VBox.setVgrow(body,Priority.ALWAYS);show(jump,false);
        jump.getStyleClass().add("soft");
        scroll.vvalueProperty().addListener((o,a,b)->{if(b.doubleValue()>=0.96)show(jump,false);});
        field.setPromptText("Viết bình luận…");field.setAccessibleText("Bình luận trực tiếp");
        field.setMinWidth(64);HBox.setHgrow(field,Priority.ALWAYS);
        field.setOnAction(e->send.fire());
        send.getStyleClass().setAll("button","primary");
        field.textProperty().addListener((o,a,b)->error.setText(b.length()>300?"Tối đa 300 ký tự.":""));
        error.setWrapText(true);
        error.visibleProperty().bind(error.textProperty().isNotEmpty());error.managedProperty().bind(error.visibleProperty());
        reaction.setMinWidth(0);reaction.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(reaction,Priority.ALWAYS);
        clearReaction.setOnFinished(e->reaction.setText(""));
        getChildren().setAll(row(label("Bình luận","section"),space(),viewers),new Separator(),
            body,row(reaction,heart),error,row(field,send));
        updates=ClientEventDispatcher.getInstance().addListener(LIVE_UPDATE,p->{
            var update=p.getDataAs(Update.class);
            if(closed || update.id()!=room.id())return;
            apply(update);
            var c=update.comment();
            if(c!=null){
                boolean follow=scroll.getVvalue()>=0.94 || lines.getHeight()<=scroll.getViewportBounds().getHeight()+4
                    || c.author()==ClientSession.getInstance().getCurrentUser().getId();
                if(comments.putIfAbsent(c.sequence(),c)==null){
                    if(c.sequence()==comments.lastKey())lines.getChildren().add(line(c));else rebuild();
                    trim();show(empty,false);
                    if(follow)bottom();else show(jump,true);
                }
            }
        });
        request(null,"history","",r->{
            var snapshot=r.getDataAs(Snapshot.class);
            apply(snapshot.state());
            for(var c:snapshot.comments())comments.put(c.sequence(),c);
            rebuild();trim();bottom();
        },msg->{if(!closed){error.setText(msg);field.setDisable(true);send.setDisable(true);heart.setDisable(true);}});
    }
    private void request(Button trigger,String mode,String value,java.util.function.Consumer<Packet> success,
                         java.util.function.Consumer<String> failed){
        SocialClient.run(trigger,Packet.createRequest(LIVE_CONTROL,new Query(mode,room.id(),value,0)),
            p->{if(!closed)success.accept(p);},failed);
    }
    private void apply(Update event){
        if(event.sequence()<=version)return;
        version=event.sequence();
        counts(event.viewers(),event.hearts());
        if(event.likedBy()!=null){
            reaction.setText(event.likedBy()+" đã thả tim");fade(reaction);clearReaction.playFromStart();
        }
    }
    private void counts(int people,int hearts){
        viewers.setText(people+" đang xem");
        heart.setText(Integer.toString(hearts));
        heart.setAccessibleText("Thả tim, "+hearts+" lượt");
    }
    private HBox line(Comment c){
        var who=label(c.name(),c.author()==room.host()?"live-byline":"strong");
        var header=row(who);who.setMinWidth(0);
        if(c.author()==room.host())header.getChildren().add(label("Chủ phòng","live-author"));
        var text=label(c.text(),"caption");text.setWrapText(true);text.setMinWidth(0);
        var content=new VBox(4,header,text);content.setMinWidth(0);HBox.setHgrow(content,Priority.ALWAYS);
        var avatar=new AvatarView(15);avatar.setUser(c.author(),c.name(),c.avatar(),false);
        var item=row(avatar,content);item.setAlignment(Pos.TOP_LEFT);item.setMinWidth(0);
        return item;
    }
    private void trim(){
        while(comments.size()>60){comments.pollFirstEntry();lines.getChildren().removeFirst();}
    }
    private void rebuild(){
        lines.getChildren().setAll(comments.values().stream().map(this::line).toList());
        show(empty,comments.isEmpty());
    }
    private void bottom(){
        show(jump,false);
        Platform.runLater(()->{if(!closed){scroll.layout();scroll.setVvalue(1);}});
    }
    private void like(){
        error.setText("");
        request(heart,"heart","",r->{},error::setText);
    }
    private void send(){
        String text=field.getText().strip();
        if(text.isEmpty() || text.length()>300){error.setText("Nhập từ 1 đến 300 ký tự.");field.requestFocus();return;}
        error.setText("");
        request(send,"comment",text,r->{
            if(field.getText().strip().equals(text))field.clear();
            field.requestFocus();
        },error::setText);
    }
    public void close(){closed=true;updates.close();clearReaction.stop();}
}
