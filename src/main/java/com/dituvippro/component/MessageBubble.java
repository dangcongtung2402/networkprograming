package com.dituvippro.component;

import com.dituvippro.client.ClientSession;
import com.dituvippro.audio.VoicePlayer;
import com.dituvippro.client.MediaDownloadClient;
import com.dituvippro.model.Message;
import com.dituvippro.util.AsyncErrors;
import com.dituvippro.util.FileUtils;
import com.dituvippro.util.SceneManager;
import com.dituvippro.util.TimeUtils;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;

public class MessageBubble extends HBox {
    private final Message message;
    private final boolean isMine;
    private static MessageBubble playing;
    private volatile int generation;
    private int offset;
    private Button playVoice;
    private ProgressBar voiceProgress;

    public MessageBubble(Message message) {
        this.message = message;
        int currentUserId = ClientSession.getInstance().getCurrentUser() != null
                ? ClientSession.getInstance().getCurrentUser().getId() : -1;
        this.isMine = message.getSenderId() == currentUserId;
        setPadding(new Insets(4, 16, 4, 16));
        setSpacing(8);
        setAlignment(isMine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        if("SYSTEM".equals(message.getType())){
            setAlignment(Pos.CENTER);var notice=Ui.label(message.getContent(),"meta");notice.setWrapText(true);getChildren().add(notice);
        }else if (isMine) buildMyMessage(); else buildOtherMessage();
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && playing==this) pauseVoice();
        });
    }

    private Label delivery;
    public void markDelivered(){
        if(delivery!=null && !"SEEN".equals(message.getStatus())){delivery.setText("Đã nhận");message.setStatus("DELIVERED");}
    }
    public void markSeen(){
        if(delivery!=null){delivery.setText("Đã xem");message.setStatus("SEEN");}
    }

    private void buildMyMessage() {
        VBox column = new VBox(3);
        column.setAlignment(Pos.TOP_RIGHT);
        VBox bubble = createBubbleContent(true);
        bubble.getStyleClass().add("sent");
        HBox meta = new HBox(4);
        meta.setAlignment(Pos.CENTER_RIGHT);
        Label time = new Label(TimeUtils.formatTimeOnly(message.getCreatedAt()));
        time.getStyleClass().add("meta");
        Label status = new Label("SEEN".equalsIgnoreCase(message.getStatus()) ? "Đã xem" : "DELIVERED".equals(message.getStatus())?"Đã nhận":"Đã gửi");
        delivery=status;
        status.getStyleClass().add("meta");
        meta.getChildren().addAll(time, status);
        column.getChildren().addAll(bubble, meta);
        getChildren().add(column);
    }

    private void buildOtherMessage() {
        AvatarView avatar = new AvatarView(14);
        avatar.setUser(message.getSenderId(), message.getSenderFullName(), message.getSenderAvatar(), false);
        VBox column = new VBox(3);
        column.setAlignment(Pos.TOP_LEFT);
        VBox bubble = createBubbleContent(false);
        bubble.getStyleClass().add("received");
        Label time = new Label(TimeUtils.formatTimeOnly(message.getCreatedAt()));
        time.getStyleClass().add("meta");
        column.getChildren().addAll(Ui.label(message.getSenderFullName(),"strong"),bubble, time);
        getChildren().addAll(avatar, column);
    }

    private VBox createBubbleContent(boolean mine) {
        VBox box = new VBox(6);

        String type = message.getType() == null ? "TEXT" : message.getType().toUpperCase();
        switch (type) {
            case "IMAGE" -> buildImage(box, mine);
            case "FILE" -> buildFile(box, mine);
            case "VOICE" -> buildVoice(box, mine);
            default -> {
                int liveId=com.dituvippro.model.LiveRoom.linkId(message.getContent());
                if(liveId>0){
                    var join=Ui.button("radio","Xem trực tiếp",()->{});
                    join.setOnAction(e->com.dituvippro.controller.LiveController.watch(join,liveId));
                    box.getChildren().add(join);
                    break;
                }
                if(message.getContent()!=null && message.getContent().matches("dtpro://post/[0-9]{1,9}")){
                    int id=Integer.parseInt(message.getContent().substring(13));
                    box.getChildren().add(Ui.button("external-link","Xem bài viết",()->
                        com.dituvippro.client.SocialClient.get(com.dituvippro.protocol.PacketType.GET_FEED,new com.dituvippro.model.Social.Query("detail",id),res->{
                            var posts=res.getDataAs(com.dituvippro.model.Post[].class);
                            if(posts.length==0){SceneManager.showToast("Không có quyền xem bài viết.",true);return;}
                            var scroll=new javafx.scene.control.ScrollPane(new PostCard(posts[0],ignored->{},ignored->SceneManager.showToast("Mở hồ sơ từ bảng tin.",false)));
                            scroll.setFitToWidth(true);scroll.setPrefViewportWidth(560);scroll.setPrefViewportHeight(480);
                            Ui.dialog("Bài viết",scroll).show();
                        })));
                    break;
                }
                Label text = new Label(message.getContent());
                text.setWrapText(true);
                text.getStyleClass().add(com.dituvippro.util.ChatFeedback.emojiOnly(message.getContent())?"emoji-message":"caption");
                text.setMaxWidth(320);
                box.getChildren().add(text);
            }
        }
        if(message.edited)box.getChildren().add(Ui.label("Đã chỉnh sửa","meta"));
        if(message.reactions!=null && !message.reactions.isEmpty()){
            var counts=new java.util.LinkedHashMap<String,Integer>();
            message.reactions.codePoints().forEach(cp->counts.merge(Character.toString(cp),1,Integer::sum));
            var parts=new java.util.ArrayList<String>();counts.forEach((k,v)->parts.add(k+" "+v));
            box.getChildren().add(Ui.label(String.join("   ",parts),"reactions"));
        }
        return box;
    }

    private void buildImage(VBox box, boolean mine) {
        Label state = new Label("Đang tải ảnh...");
        state.getStyleClass().add("meta");
        box.getChildren().add(state);
        if (message.getFileId() == null || message.getFileId() <= 0) {
            state.setText("Không tìm thấy dữ liệu ảnh");
            return;
        }
        MediaDownloadClient.getInstance().download(message.getFileId()).thenAcceptAsync(file -> {
            Image image = new Image(new ByteArrayInputStream(file.bytes()));
            Platform.runLater(() -> {
                if (image.isError()) { state.setText("Không thể hiển thị ảnh"); return; }
                ImageView view = new ImageView(image);
                view.setFitWidth(280);
                view.setFitHeight(220);
                view.setPreserveRatio(true);
                view.setSmooth(true);
                box.getChildren().set(box.getChildren().indexOf(state), view);
                Button save = smallButton("Lưu ảnh", mine);
                save.setOnAction(e -> saveDownloadedFile(file));
                box.getChildren().add(save);
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> state.setText("Không tải được ảnh: " + AsyncErrors.message(ex)));
            return null;
        });
    }

    private void buildFile(VBox box, boolean mine) {
        HBox card = new HBox(8);
        card.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label("",Ui.icon("file-text"));
        icon.getStyleClass().add("strong");
        VBox info = new VBox(2);
        Label name = new Label(message.getFileName() == null ? "Tệp tin" : message.getFileName());
        name.getStyleClass().add("strong");
        name.setMaxWidth(195);name.setWrapText(true);
        name.setTooltip(new javafx.scene.control.Tooltip(name.getText()));
        Label size = new Label(FileUtils.formatFileSize(message.getFileSize() == null ? 0 : message.getFileSize()));
        size.getStyleClass().add("meta");
        info.getChildren().addAll(name, size);
        Button download = smallButton("Tải xuống", mine);
        download.setOnAction(e -> downloadToChosenLocation());
        card.getChildren().addAll(icon, info, download);
        if(com.dituvippro.util.VideoFiles.video(message.getFileName()) && message.getFileId()!=null)
            box.getChildren().add(new VideoView(com.dituvippro.client.SocialClient.message(com.dituvippro.protocol.PacketType.DOWNLOAD_FILE,message.getFileId()),182));
        box.getChildren().add(card);
    }

    private void buildVoice(VBox box, boolean mine) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Button play = smallButton("", mine);play.setGraphic(Ui.icon("play"));
        play.setTooltip(new javafx.scene.control.Tooltip("Phát hoặc tạm dừng"));
        ProgressBar progress = new ProgressBar(0);
        progress.setPrefWidth(120);
        Label duration = new Label(extractDuration());
        duration.getStyleClass().add("meta");
        playVoice=play;
        voiceProgress=progress;
        play.setAccessibleText("Phát hoặc tạm dừng tin nhắn thoại");
        play.setOnAction(e -> toggleVoice());
        row.getChildren().addAll(play, progress, duration);
        box.getChildren().add(row);
    }

    private String extractDuration() {
        String content = message.getContent();
        if (content == null) return "0:00";
        int start = content.lastIndexOf('(');
        int end = content.lastIndexOf(')');
        return start >= 0 && end > start ? content.substring(start + 1, end) : "0:00";
    }

    public static void pauseActiveVoice(){
        if(playing!=null)playing.pauseVoice();
    }
    private void pauseVoice(){
        generation++;
        if(playing==this)playing=null;
        playVoice.setGraphic(Ui.icon("play"));
        if(voiceProgress.getProgress()<0)voiceProgress.setProgress(0);
    }
    private void toggleVoice() {
        if(playing==this){pauseVoice();return;}
        if(message.getFileId()==null || message.getFileId()<=0){
            SceneManager.showToast("Tin nhắn thoại không có tệp âm thanh.",true);
            return;
        }
        if(playing!=null)playing.pauseVoice();
        playing=this;
        int ticket=++generation;
        int start=offset;
        voiceProgress.setProgress(-1);
        playVoice.setGraphic(Ui.icon("pause"));
        Thread.startVirtualThread(()->{
            String error=null;
            try{
                var file=MediaDownloadClient.getInstance().download(message.getFileId()).get(30,java.util.concurrent.TimeUnit.SECONDS);
                if(ticket!=generation)return;
                var pcm=VoicePlayer.decode(file.bytes());
                VoicePlayer.play(pcm,start<pcm.length?start:0,()->generation==ticket,played->Platform.runLater(()->{
                    if(ticket!=generation)return;
                    offset=played;
                    voiceProgress.setProgress((double)played/pcm.length);
                }));
            }catch(Exception ex){error=AsyncErrors.message(ex);}
            String problem=error;
            Platform.runLater(()->{
                if(ticket!=generation)return;
                pauseVoice();
                offset=0;
                voiceProgress.setProgress(0);
                if(problem!=null)SceneManager.showToast("Không phát được ghi âm. "+problem,true);
            });
        });
    }

    private Button smallButton(String text, boolean mine) {
        Button button = new Button(text);
        button.getStyleClass().setAll("button","quiet");
        return button;
    }

    private void downloadToChosenLocation() {
        if (message.getFileId() == null || message.getFileId() <= 0) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu tệp tải về từ Server TCP");
        chooser.setInitialFileName(message.getFileName() == null ? "file_download" : message.getFileName());
        File destination = chooser.showSaveDialog(SceneManager.getPrimaryStage());
        if (destination == null) return;
        MediaDownloadClient.getInstance().download(message.getFileId()).thenAcceptAsync(file -> saveBytes(destination,file.bytes())).exceptionally(ex->{SceneManager.showToast("Không tải được tệp. "+AsyncErrors.message(ex),true);return null;});
    }

    private void saveDownloadedFile(MediaDownloadClient.DownloadedFile file) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu ảnh");
        chooser.setInitialFileName(file.fileName());
        File destination = chooser.showSaveDialog(SceneManager.getPrimaryStage());
        if (destination != null) CompletableFuture.runAsync(() -> saveBytes(destination, file.bytes()));
    }

    private void saveBytes(File destination, byte[] bytes) {
        try {
            Files.write(destination.toPath(), bytes);
            Platform.runLater(() -> SceneManager.showToast("Đã lưu: " + destination.getName(), false));
        } catch (Exception e) {
            Platform.runLater(() -> SceneManager.showToast("Không thể lưu tệp: " + e.getMessage(), true));
        }
    }
}
