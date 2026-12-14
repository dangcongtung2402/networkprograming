package com.dituvippro.component;

import com.dituvippro.client.*;
import com.dituvippro.controller.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import static com.dituvippro.component.Ui.*;
import static com.dituvippro.protocol.PacketType.*;

public final class StoryBar extends ScrollPane {
    private final HBox strip=new HBox(10);
    private final MainController nav;
    private final int me=ClientSession.getInstance().getCurrentUser().getId();
    private Story[] stories;
    public StoryBar(MainController nav){
        this.nav=nav;
        setContent(strip);
        setMinHeight(132);setPrefHeight(132);setFitToHeight(true);strip.setAlignment(Pos.CENTER_LEFT);
        setVbarPolicy(ScrollBarPolicy.NEVER);
        setHbarPolicy(ScrollBarPolicy.AS_NEEDED);
        getStyleClass().add("story-bar");
        strip.getChildren().add(item(null,0));
        var expiration=new Timeline(new KeyFrame(Duration.minutes(1),e->reload()));
        expiration.setCycleCount(Animation.INDEFINITE);
        sceneProperty().addListener((o,a,b)->{if(b==null)expiration.stop();else expiration.play();});
        reload();
    }
    private void reload(){
        SocialClient.get(STORIES,new Query("",0),r->{
            stories=r.getDataAs(Story[].class);
            strip.getChildren().setAll(item(null,0));
            for(int i=0;i<stories.length;i++)strip.getChildren().add(item(stories[i],i));
        });
    }
    private Button item(Story s,int index){
        var user=ClientSession.getInstance().getCurrentUser();
        if(user==null)return new Button();
        AvatarView v=new AvatarView(30);
        StackPane ring=new StackPane(v);
        ring.getStyleClass().add(s==null || s.seen()?"seen":"unseen");
        if(s==null){
            v.setUser(user.getId(),user.getFullName(),user.getAvatarPath(),false);
            Label add=label("","plus");add.setGraphic(icon("plus"));StackPane.setAlignment(add,Pos.BOTTOM_RIGHT);
            ring.getChildren().add(add);
        }else v.setUser(s.author(),s.name(),s.avatar(),false);
        var button=new Button(s==null?"Tạo tin":s.username(),ring);
        button.getStyleClass().add("story");
        button.setContentDisplay(ContentDisplay.TOP);
        button.setOnAction(e->{if(s==null)Composer.open(true,null,this::reload);else view(index);});
        return button;
    }
    private void view(int i){
        if(i<0 || i>=stories.length)return;
        Story s=stories[i];
        var bar=new ProgressBar(0);bar.setMaxWidth(Double.MAX_VALUE);
        var timer=new Timeline(new KeyFrame(Duration.seconds(7),new KeyValue(bar.progressProperty(),1)));
        var photo=new PhotoView();photo.setPrefSize(420,400);photo.image.setFitHeight(400);
        var request=Packet.createRequest(STORY_IMAGE,new Query("",s.id()));
        var video=s.video()?new VideoView(request,360):null;
        show(bar,!s.video());
        VBox box=new VBox(12,bar,label(s.name(),"section"));
        box.setPrefWidth(440);
        var caption=label(s.caption(),s.textOnly()?"text-story":"caption");
        caption.setWrapText(true);
        if(s.textOnly()){
            caption.setMaxWidth(Double.MAX_VALUE);
            caption.setPrefHeight(320);
            var scroll=new ScrollPane(caption);
            scroll.setFitToWidth(true);scroll.setPrefViewportHeight(340);
            box.getChildren().add(scroll);
        }else box.getChildren().addAll(s.video()?video:photo,caption);
        var dialog=dialog("Tin trong 24 giờ",box);
        var pause=action("pause","Tạm dừng hoặc tiếp tục",()->{});
        pause.setDisable(true);show(pause,!s.video());
        pause.setOnAction(e->{
            if(timer.getStatus()==Animation.Status.RUNNING){timer.pause();pause.setGraphic(icon("play"));}
            else{timer.play();pause.setGraphic(icon("pause"));}
        });
        Runnable next=()->{dialog.close();view(i+1);};
        Button prev=action("chevron-left","Tin trước",()->{dialog.close();view(i-1);});
        prev.setDisable(i==0);
        var actions=row(prev,pause,action("chevron-right","Tin tiếp theo",next),space());
        if(s.author()==me){
            actions.getChildren().addAll(action("eye","Người đã xem",()->{
                timer.pause();if(video!=null)video.pause();
                SocialClient.get(PEOPLE,new Query("viewers",s.id()),r->{
                    var list=new ListView<String>();list.setPrefHeight(240);
                    for(var person:r.getDataAs(Person[].class)) list.getItems().add(person.name());
                    list.setPlaceholder(new Label("Chưa có lượt xem."));dialog("Người đã xem",list).show();
                });
            }),action("trash-2","Xóa tin",()->{
                timer.pause();if(video!=null)video.pause();
                if(new Alert(Alert.AlertType.CONFIRMATION,"Xóa tin này?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)
                    SocialClient.get(DELETE_STORY,new Query("",s.id()),ok->dialog.close());
            }));
        }else actions.getChildren().add(button("send","Nhắn tin",()->{
            dialog.close();
            SocialClient.get(PEOPLE,new Query("profile",s.author()),r->nav.openChatWithUser(r.getDataAs(Person[].class)[0].user()));
        }));
        timer.setOnFinished(e->next.run());
        box.getChildren().add(actions);
        dialog.setOnHidden(e->{timer.stop();if(video!=null)video.close();reload();});
        dialog.show();
        if(video!=null){video.setFinished(next);video.toggle();return;}
        if(s.textOnly()){
            SocialClient.run(null,request,r->{if(dialog.isShowing()){pause.setDisable(false);timer.play();}},
                error->{dialog.close();com.dituvippro.util.SceneManager.showToast(error,true);});
            return;
        }
        photo.load(request,()->{
            if(dialog.isShowing()){pause.setDisable(false);timer.play();}
        });
    }
}
