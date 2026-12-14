package com.dituvippro.controller;

import com.dituvippro.audio.LiveAudio;
import com.dituvippro.client.*;
import com.dituvippro.component.CallVideoPane;
import com.dituvippro.model.LiveRoom;
import com.dituvippro.model.Social.Query;
import com.dituvippro.protocol.*;
import com.dituvippro.util.SceneManager;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.util.Base64;
import static com.dituvippro.component.Ui.*;
import static com.dituvippro.protocol.PacketType.*;

public final class LiveController {
    private static boolean opening;
    private static Stage active;
    private LiveAudio audio;
    private final Stage stage=new Stage();
    private final Label status=label("","meta");
    private final Button sound=new Button();
    private final LiveRoom room;
    private final boolean host;
    private boolean ended;

    static boolean isActive(){return active!=null;}
    static void closeActive(){if(active!=null)active.close();}
    static VBox bar(){
        var list=new VBox(8);
        var title=new TextField();
        title.setPromptText("Tiêu đề phát trực tiếp");
        HBox.setHgrow(title,Priority.ALWAYS);
        var start=button("radio","Phát trực tiếp",()->{});
        var hint=label("Bạn bè và người theo dõi có thể xem. Camera và micro ban đầu tắt.","meta");
        hint.setWrapText(true);
        var guests=new CheckBox("Cho phép bạn bè và người theo dõi mời thêm bạn của họ");
        guests.setWrapText(true);
        start.setOnAction(e->{
            String name=title.getText().strip();
            if(name.isEmpty()||name.length()>80){hint.setText("Nhập tiêu đề từ 1 đến 80 ký tự.");title.requestFocus();return;}
            enter(start,new Query("start",0,name,guests.isSelected()?1:0));
        });
        title.setOnAction(e->start.fire());
        var setup=new VBox(8,row(title,start),guests,hint);
        setup.setVisible(false);setup.managedProperty().bind(setup.visibleProperty());
        var open=button("radio","Trực tiếp",()->{setup.setVisible(!setup.isVisible());if(setup.isVisible())title.requestFocus();});
        list.getChildren().addAll(open,setup);
        return list;
    }
    public static void watch(Button trigger,int id){
        enter(trigger,new Query("join",id));
    }
    private static void enter(Button trigger,Query q){
        if(active!=null){active.toFront();return;}
        if(opening || (trigger!=null && trigger.isDisabled()))return;
        opening=true;
        SocialClient.run(trigger,Packet.createRequest(LIVE_CONTROL,q),r->{
            opening=false;
            var room=r.getDataAs(LiveRoom.class);
            boolean host="start".equals(q.mode());
            try{new LiveController(room,host);}
            catch(RuntimeException failure){
                active=null;
                NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(LIVE_CONTROL,new Query(host?"stop":"leave",room.id())));
                SceneManager.showToast("Không mở được phòng trực tiếp.",true);
                failure.printStackTrace();
            }
        },msg->{opening=false;SceneManager.showToast(msg,true);});
    }
    private LiveController(LiveRoom room,boolean host){
        this.room=room;this.host=host;
        active=stage;
        var owner=SceneManager.getPrimaryStage();
        stage.initOwner(owner);stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("DTPRO · Trực tiếp");
        var video=new CallVideoPane(room.id(),room.host(),LIVE_FRAME,!host);
        var leave=button("x",host?"Kết thúc phát":"Rời phòng",stage::close);
        leave.getStyleClass().add("danger");
        var title=label(room.title(),"section");title.setMinWidth(0);title.setTooltip(new Tooltip(room.title()));
        var hostName=label(room.name(),"meta");
        var badge=label("TRỰC TIẾP","live-badge");badge.setGraphic(icon("radio"));
        var sent=new java.util.HashSet<String>();
        var share=button("share-2","Chia sẻ",()->new LiveShare(stage,room,false,sent));
        var invite=button("user-plus","Mời bạn bè",()->new LiveShare(stage,room,true,sent));
        invite.getStyleClass().add("soft");
        var identity=new VBox(4,title,hostName);
        identity.setMinWidth(0);HBox.setHgrow(identity,Priority.ALWAYS);
        var header=row(badge,identity,share,invite);
        var comments=new LiveChatPane(room);
        var media=new VBox(12,video,row(sound,space(),leave),status);
        media.setMinWidth(334);video.setMinWidth(0);
        VBox.setVgrow(video,Priority.ALWAYS);
        HBox.setHgrow(media,Priority.ALWAYS);
        var split=new HBox(16,media,comments);
        VBox.setVgrow(split,Priority.ALWAYS);
        var root=new VBox(16,header,split);
        root.getStyleClass().add("live-room");
        root.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("dark"),com.dituvippro.util.Theme.dark);
        var bounds=Screen.getPrimary().getVisualBounds();
        var scene=new javafx.scene.Scene(root,Math.min(1024,bounds.getWidth()-56),Math.min(608,bounds.getHeight()-76));
        scene.getStylesheets().setAll(owner.getScene().getStylesheets());
        scene.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ESCAPE)stage.close();});
        stage.setScene(scene);
        stage.setMinWidth(700);stage.setMinHeight(488);
        comments.prefWidthProperty().bind(javafx.beans.binding.Bindings.max(270,scene.widthProperty().multiply(0.34)));
        var events=ClientEventDispatcher.getInstance();
        var end=events.addListener(LIVE_ENDED,p->{
            if(p.getData().getAsInt()==room.id()){ended=true;stage.close();SceneManager.showToast("Buổi phát đã kết thúc.",false);}
        });
        var incoming=events.addListener(LIVE_AUDIO,p->{
            var frame=p.getDataAs(Request.CallAudioFrame.class);
            if(!host && audio!=null && frame.getCallId()==room.id() && frame.isValid(640))audio.offer(frame.decodeAudio());
        });
        stage.setOnHidden(e->{
            end.close();incoming.close();comments.close();video.close();stopAudio();active=null;
            if(!ended && NetworkClient.getInstance().isConnected())
                NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(LIVE_CONTROL,new Query(host?"stop":"leave",room.id())));
        });
        sound.setOnAction(e->{if(audio==null)startAudio();else stopAudio();});
        stopAudio();
        if(!host)startAudio();
        stage.show();
    }
    private void stopAudio(){
        if(audio!=null)audio.close();
        audio=null;
        sound.setGraphic(icon(host?"mic-off":"volume-x"));
        sound.setText(host?"Bật micro":"Bật loa");
        status.setText(host?"Micro đang tắt":"Loa đang tắt");
    }
    private void startAudio(){
        var source=new LiveAudio();audio=source;
        sound.setGraphic(icon(host?"mic":"volume-2"));
        sound.setText(host?"Tắt micro":"Tắt loa");
        status.setText(host?"Đang phát âm thanh":"Đang nghe");
        source.start(host?bytes->{
            var frame=new Request.CallAudioFrame(room.id(),room.host(),Base64.getEncoder().encodeToString(bytes));
            try{NetworkClient.getInstance().sendPacket(Packet.createRequest(LIVE_AUDIO,frame));}
            catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}
        }:null,error->Platform.runLater(()->{if(source==audio){stopAudio();status.setText(error);}}));
    }
}
