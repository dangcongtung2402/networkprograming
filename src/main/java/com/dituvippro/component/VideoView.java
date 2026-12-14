package com.dituvippro.component;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.protocol.Packet;
import com.dituvippro.util.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.media.*;
import javafx.concurrent.Task;
import java.nio.file.*;
import java.util.Base64;
import static com.dituvippro.component.Ui.*;

public final class VideoView extends VBox implements AutoCloseable {
    private final MediaView screen=new MediaView();
    private final Label state=label("Video MP4","meta");
    private final Button play=action("play","Phát hoặc tạm dừng",this::toggle);
    private final Button sound=action("volume-2","Bật hoặc tắt tiếng",this::mute);
    private final Slider seek=new Slider(0,1,0);
    private final Packet request;
    private MediaPlayer player;
    private Path temp;
    private boolean closed;
    private Runnable finished=()->{};
    private boolean loading,loop; 
    public VideoView loopPost(){loop=true;return this;}
    public VideoView(Packet request,int height){
        this.request=request;
        screen.setPreserveRatio(true);screen.setFitHeight(height);screen.fitWidthProperty().bind(widthProperty());
        getStyleClass().add("clip-player");setSpacing(8);setMinWidth(0);
        setAlignment(javafx.geometry.Pos.CENTER);
        HBox.setHgrow(seek,Priority.ALWAYS);
        seek.setMinWidth(40);seek.setDisable(true);sound.setDisable(true);
        seek.setOnMouseReleased(e->seek());seek.setOnKeyReleased(e->seek());
        getChildren().addAll(screen,row(play,seek,state,sound));
        sceneProperty().addListener((o,a,b)->{if(a!=null && b==null)close();});
        screen.setOnMouseClicked(e->toggle());
    }
    public void setFinished(Runnable action){finished=action;}
    public void preview(Path source){open(source,false);}
    public void pause(){if(player!=null)player.pause();}
    public void toggle(){
        if(closed || loading)return;
        if(player!=null){
            if(player.getStatus()==MediaPlayer.Status.PLAYING)player.pause();else player.play();
            return;
        }
        if(request==null)return;
        loading=true;play.setDisable(true);state.setText("Đang tải…");
        Task<Path> task=new Task<>(){
            protected Path call()throws Exception{
                var r=NetworkClient.getInstance().sendRequest(request,30000);
                if(!r.isSuccess())throw new IllegalArgumentException(r.getMessage());
                byte[] data=Base64.getDecoder().decode(r.getData().getAsJsonObject().get("base64Data").getAsString());
                if(data.length>VideoFiles.LIMIT)throw new IllegalArgumentException("Video vượt giới hạn.");
                Path local=Files.createTempFile("dtpro-video-",".mp4");
                local.toFile().deleteOnExit();
                try{return Files.write(local,data);}catch(Exception ex){Files.deleteIfExists(local);throw ex;}
            }
        };
        task.setOnSucceeded(e->{temp=task.getValue();if(closed)removeTemp();else open(temp,true);});
        task.setOnFailed(e->fail(AsyncErrors.message(task.getException())));
        Thread.startVirtualThread(task);
    }
    private void seek(){if(player!=null)player.seek(player.getTotalDuration().multiply(seek.getValue()));}
    private void mute(){
        if(player==null)return;
        player.setMute(!player.isMute());sound.setGraphic(icon(player.isMute()?"volume-x":"volume-2"));
    }
    private final javafx.animation.PauseTransition deadline=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(8));
    private void open(Path path,boolean autoplay){open(path,autoplay,true);}
    private void open(Path path,boolean autoplay,boolean retry){
        if(closed)return;
        loading=true;play.setDisable(true);state.setText("Đang mở…");
        try{
            var media=new Media(path.toUri().toString());
            var mp=new MediaPlayer(media);
            player=mp;
            screen.setMediaPlayer(mp);
            Runnable error=()->{
                if(closed || player!=mp)return;
                if(!retry){fail("Không phát được video. Kiểm tra bộ giải mã H.264/AAC.");return;}
                deadline.stop();
                player=null;
                screen.setMediaPlayer(null);
                mp.dispose();
                javafx.application.Platform.runLater(()->open(path,autoplay,false));
            };
            deadline.setOnFinished(e->error.run());
            deadline.playFromStart();
            mp.setOnError(error);
            media.setOnError(error);
            Runnable ready=()->{
                if(closed || player!=mp || !loading)return;
                deadline.stop();
                loading=false;play.setDisable(false);seek.setDisable(false);sound.setDisable(false);
                state.setText((int)mp.getTotalDuration().toSeconds()+" s");
                if(autoplay)mp.play();
            };
            mp.setOnReady(ready);
            mp.setOnPlaying(()->play.setGraphic(icon("pause")));
            mp.setOnPaused(()->play.setGraphic(icon("play")));
            mp.currentTimeProperty().addListener((o,a,b)->{
                double duration=mp.getTotalDuration().toMillis();
                if(duration>0 && !seek.isPressed() && !seek.isValueChanging()){
                    seek.setValue(b.toMillis()/duration);
                    state.setText((int)b.toSeconds()+" / "+(int)(duration/1000)+" s");
                }
            });
            if(loop)mp.setCycleCount(MediaPlayer.INDEFINITE);
            else mp.setOnEndOfMedia(()->{
                mp.pause();mp.seek(javafx.util.Duration.ZERO);play.setGraphic(icon("play"));finished.run();
            });
            if(mp.getStatus()==MediaPlayer.Status.READY)ready.run();
            else if(mp.getError()!=null || media.getError()!=null)error.run();
        }catch(Exception e){fail("Không mở được video MP4.");}
    }
    private void fail(String text){
        if(closed)return;
        state.setText("Không phát được");state.setTooltip(new Tooltip(text));SceneManager.showToast(text,true);
        loading=false;play.setDisable(request==null);release();
    }
    private void removeTemp(){
        Path file=temp;temp=null;
        if(file!=null)Thread.startVirtualThread(()->{try{Files.deleteIfExists(file);}catch(Exception ignored){}});
    }
    private void release(){
        deadline.stop();deadline.setOnFinished(null);
        var old=player;player=null;
        screen.setMediaPlayer(null);
        if(old!=null)old.dispose();
        removeTemp();
    }
    @Override public void close(){closed=true;release();}
}
