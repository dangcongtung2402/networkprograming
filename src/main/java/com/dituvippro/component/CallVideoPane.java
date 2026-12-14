package com.dituvippro.component;

import com.dituvippro.client.*;
import com.dituvippro.protocol.*;
import com.dituvippro.video.CameraStream;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import java.util.*;
import java.io.*;
import static com.dituvippro.component.Ui.*;

public final class CallVideoPane extends VBox implements AutoCloseable {
    private final ImageView remote=new ImageView(), self=new ImageView();
    private final Label waiting=label("Đang chờ hình từ người bên kia…","meta");
    private final Label note=label("Camera của bạn đang tắt","meta");
    private final ComboBox<String> cameras=new ComboBox<>();
    private final Button toggle=button("video","Bật camera",this::toggleCamera);
    private final int callId,peer;
    private final ClientEventDispatcher.Subscription sub;
    private volatile CameraStream stream;
    private final Set<Integer> decoding=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final PacketType kind;
    private final GridPane mosaic=new GridPane();
    private final Map<Integer,ImageView> tiles=new LinkedHashMap<>();
    private final Map<Integer,javafx.animation.PauseTransition> expires=new HashMap<>();
    private void layoutTiles(){
        mosaic.getChildren().clear();
        int columns=(int)Math.ceil(Math.sqrt(tiles.size())),i=0;
        for(var tile:tiles.values()){
            tile.setFitWidth(448.0/columns);
            tile.setFitHeight(248.0/columns);
            mosaic.add(tile,i%columns,i/columns);
            i++;
        }
        waiting.setVisible(tiles.isEmpty());
    }
    private void showFrame(int user,Image image){
        if(kind!=PacketType.GROUP_VIDEO){
            remote.setImage(image);waiting.setVisible(false);stale.playFromStart();return;
        }
        if(!tiles.containsKey(user)){
            var tile=new ImageView();tile.setPreserveRatio(true);
            tiles.put(user,tile);layoutTiles();
            var expiry=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(3));
            expiry.setOnFinished(e->{tiles.remove(user);expires.remove(user);layoutTiles();});
            expires.put(user,expiry);
        }
        tiles.get(user).setImage(image);
        expires.get(user).playFromStart();
    }
    private volatile boolean disposed;
    private final javafx.animation.PauseTransition stale=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(2));
    public CallVideoPane(int callId,int peer){
        this(callId,peer,PacketType.CALL_VIDEO_FRAME,false);
    }
    public CallVideoPane(int callId,int peer,PacketType kind,boolean viewer){
        this.kind=kind;
        this.callId=callId;this.peer=peer;
        boolean host=kind==PacketType.LIVE_FRAME && !viewer;
        if(host)waiting.setText("Bật camera để phát hình");
        if(viewer)waiting.setText("Đang chờ người phát bật camera…");
        setSpacing(8);setAlignment(Pos.CENTER);
        var stage=new StackPane(waiting,remote,mosaic,self);
        mosaic.setAlignment(Pos.CENTER);
        stage.getStyleClass().add("video-stage");
        stage.setPrefSize(480,270);stage.setMinSize(0,120);VBox.setVgrow(stage,Priority.ALWAYS);
        remote.setPreserveRatio(true);remote.fitWidthProperty().bind(stage.widthProperty());
        remote.fitHeightProperty().bind(stage.heightProperty());
        self.setPreserveRatio(true);
        if(host){
            self.fitWidthProperty().bind(stage.widthProperty());
            self.fitHeightProperty().bind(stage.heightProperty());
            StackPane.setAlignment(self,Pos.CENTER);
        }else{
            self.setFitWidth(112);self.setFitHeight(64);StackPane.setAlignment(self,Pos.BOTTOM_RIGHT);
        }
        cameras.setPrefWidth(220);cameras.setMinWidth(100);cameras.setAccessibleText("Chọn camera");
        toggle.setDisable(true);
        note.setWrapText(true);
        getChildren().add(stage);
        if(!viewer)getChildren().addAll(row(cameras,space(),toggle),note);
        stale.setOnFinished(e->{remote.setImage(null);waiting.setVisible(true);});
        sub=ClientEventDispatcher.getInstance().addListener(kind,p->{
            var f=p.getDataAs(VideoFrame.class);
            if(disposed || f.callId()!=callId || !decoding.add(f.receiverId()))return;
            Thread.startVirtualThread(()->{
                try{
                    byte[] bytes=f.decode();
                    if(bytes==null){decoding.remove(f.receiverId());return;}
                    Image image=new Image(new ByteArrayInputStream(bytes));
                    Platform.runLater(()->{
                        decoding.remove(f.receiverId());
                        if(!disposed && !image.isError())showFrame(f.receiverId(),image);
                    });
                }catch(RuntimeException ex){decoding.remove(f.receiverId());}
            });
        });
        if(viewer)return;
        Thread.startVirtualThread(()->{
            try{
                List<String> names=CameraStream.devices();
                Platform.runLater(()->{
                    if(disposed)return;
                    cameras.getItems().setAll(names);
                    if(names.isEmpty())note.setText("Không tìm thấy camera. Bạn vẫn có thể xem và nghe.");
                    else{cameras.getSelectionModel().selectFirst();toggle.setDisable(false);}
                });
            }catch(Exception e){Platform.runLater(()->note.setText("Không tìm thấy FFmpeg hoặc camera."));}
        });
    }
    private void toggleCamera(){
        if(stream!=null){stopCamera();return;}
        var source=new CameraStream();stream=source;
        toggle.setText("Tắt camera");toggle.setGraphic(icon("video-off"));cameras.setDisable(true);
        note.setText("Đang mở camera…");
        source.start(cameras.getValue(),bytes->{
            if(disposed || stream!=source)return;
            var f=new VideoFrame(callId,peer,Base64.getEncoder().encodeToString(bytes));
            try{
                NetworkClient.getInstance().sendPacket(Packet.createRequest(kind,f));
                boolean host=kind==PacketType.LIVE_FRAME;
                Image local=new Image(new ByteArrayInputStream(bytes),host?480:112,host?270:64,true,true);
                Platform.runLater(()->{
                    if(stream==source){self.setImage(local);if(kind==PacketType.LIVE_FRAME)waiting.setVisible(false);note.setText("Đang chia sẻ camera");}
                });
            }catch(IOException ex){source.close();Platform.runLater(()->{stopCamera();note.setText("Mất kết nối.");});}
        },error->Platform.runLater(()->{
            if(stream==source){stopCamera();note.setText(error);}
        }));
    }
    private void stopCamera(){
        var old=stream;stream=null;
        if(old!=null)old.close();
        toggle.setText("Bật camera");toggle.setGraphic(icon("video"));
        cameras.setDisable(false);self.setImage(null);if(kind==PacketType.LIVE_FRAME)waiting.setVisible(true);note.setText("Camera của bạn đang tắt");
    }
    @Override public void close(){
        disposed=true;expires.values().forEach(javafx.animation.Animation::stop);sub.close();stale.stop();stopCamera();remote.setImage(null);
    }
}
