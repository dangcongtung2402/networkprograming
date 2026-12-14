package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.model.Post;
import com.dituvippro.model.Social.*;
import com.dituvippro.protocol.*;
import com.dituvippro.util.*;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import static com.dituvippro.component.Ui.*;

public final class Composer {
    private static final List<String> audiences=List.of("PUBLIC","FOLLOWERS","PRIVATE","FRIENDS");
    private static final List<String> names=List.of("Công khai","Người theo dõi","Chỉ mình tôi","Bạn bè");
    public static String caption(String audience){return names.get(Math.max(0,audiences.indexOf(audience)));}
    private final List<File> photos=new ArrayList<>();
    private final FlowPane previews=new FlowPane(8,8);
    private final Label error=label("","error-note");
    private final boolean story;
    private com.dituvippro.component.VideoView preview;
    private boolean selectVideo,closed;
    private java.nio.file.Path converted;
    private final ProgressBar progress=new ProgressBar();
    private final VBox form=new VBox(12);
    private void releaseVideo(){
        if(preview!=null){preview.close();preview=null;}
        var path=converted;converted=null;
        if(path!=null)Thread.startVirtualThread(()->{try{Files.deleteIfExists(path);}catch(Exception ignored){}});
    }
    public static void openVideo(Runnable done){
        var composer=new Composer(false);composer.selectVideo=true;composer.showForm(null,done);
    }
    private void chooseVideo(){
        if(!photos.isEmpty()){error.setText("Gỡ tệp hiện tại trước khi chọn video.");return;}
        var chooser=new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Video","*.mp4","*.mov","*.m4v","*.webm","*.mkv","*.avi"));
        var file=chooser.showOpenDialog(SceneManager.getPrimaryStage());
        if(file==null)return;
        form.setDisable(true);show(progress,true);progress.progressProperty().unbind();progress.setProgress(-1);
        error.setText("Đang chuẩn bị video…");
        Task<java.nio.file.Path> task=new Task<>(){
            protected java.nio.file.Path call()throws Exception{return VideoFiles.prepare(file.toPath(),story);}
        };
        task.setOnSucceeded(e->{
            converted=task.getValue();
            if(closed){releaseVideo();return;}
            photos.add(converted.toFile());form.setDisable(false);show(progress,false);error.setText("");render();
        });
        task.setOnFailed(e->{form.setDisable(false);show(progress,false);error.setText(AsyncErrors.message(task.getException()));});
        Thread.startVirtualThread(task);
    }
    private Composer(boolean story){this.story=story;}
    public static void open(boolean story,Post edit,Runnable done){new Composer(story).showForm(edit,done);}
    private void showForm(Post edit,Runnable done){
        TextArea text=new TextArea(edit==null?"":edit.getContent());
        text.setPromptText(story?"Viết tin chữ trong 24 giờ hoặc chọn ảnh, video…":"Bạn đang nghĩ gì?  #khoanhkhac");
        text.setWrapText(true); text.setPrefRowCount(4);
        ComboBox<String> privacy=new ComboBox<>();
        privacy.getItems().addAll(names);
        privacy.setValue(edit==null?names.get(3):caption(edit.audience));
        String title=edit!=null?"Chỉnh sửa bài viết":story?"Tạo tin":"Tạo bài viết";
        Button choose=button("image","Chọn ảnh",this::choose);
        Button send=button("send",edit!=null?"Lưu thay đổi":story?"Đăng tin":"Đăng bài",()->{});
        send.getStyleClass().setAll("button","primary");

        progress.setMaxWidth(Double.MAX_VALUE);show(progress,false);
        var clip=button("video","Video",this::chooseVideo);
        show(clip,edit==null);
        var line=row(choose,clip,space(),privacy);
        show(choose,edit==null);
        show(privacy,!story);
        var tags=new TextField();tags.setPromptText("Thêm hashtag · #ĐàNẵng #VKU");tags.setAccessibleText("Hashtag");
        form.getChildren().setAll(label(title,"page-title"),line,text,tags,previews,error,progress,send);
        form.setPrefWidth(464);
        show(previews,edit==null);
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.setWrapText(true);
        var dialog=dialog(title,form);
        dialog.setOnCloseRequest(e->{if(form.isDisabled()) e.consume();});
        text.textProperty().addListener((o,a,b)->error.setText(b.length()>(story?500:5000)?"Nội dung quá dài.":""));
        send.setOnAction(e->{
            String content;
            try{content=com.dituvippro.util.Hashtags.append(text.getText(),tags.getText());}
            catch(IllegalArgumentException ex){error.setText(ex.getMessage());return;}
            String audience=audiences.get(names.indexOf(privacy.getValue()));
            if(content.length()>(story?500:5000)){error.setText("Nội dung quá dài.");return;}
            if(story && photos.isEmpty() && content.length()>180){error.setText("Tin chữ tối đa 180 ký tự.");return;}
            if(photos.isEmpty() && content.isBlank() && (edit==null || edit.photoCount==0)){
                error.setText(story?"Nhập nội dung, chọn ảnh hoặc video cho tin của bạn.":"Nhập nội dung hoặc chọn ảnh, video.");return;
            }
            List<File> selected=List.copyOf(photos);
            Task<Packet> task=new Task<>(){
                protected Packet call() throws Exception {
                    List<Photo> data=new ArrayList<>();
                    for(File f:selected){
                        if(VideoFiles.video(f.getName()))VideoFiles.validate(f.toPath(),story);
                        data.add(new Photo(f.getName(),Base64.getEncoder().encodeToString(Files.readAllBytes(f.toPath()))));
                        updateProgress(data.size(),selected.size()+1);
                    }
                    Packet p=edit!=null?Packet.createRequest(PacketType.EDIT_POST,new Query(audience,edit.getId(),content,0)):
                        Packet.createRequest(story?PacketType.CREATE_STORY:PacketType.CREATE_POST,new Draft(content,audience,data));
                    var res=NetworkClient.getInstance().sendRequest(p,30000);
                    if(!res.isSuccess()) throw new IllegalArgumentException(res.getMessage());
                    return res;
                }
            };
            show(progress,true);
            progress.progressProperty().bind(task.progressProperty());
            form.setDisable(true);
            task.setOnFailed(event->{form.setDisable(false);show(progress,false);error.setText(AsyncErrors.message(task.getException()));});
            task.setOnSucceeded(event->{form.setDisable(false);dialog.close();done.run();SceneManager.showToast(edit!=null?"Đã lưu thay đổi.":story?"Đã đăng tin.":"Đã đăng bài.",false);});
            Thread.startVirtualThread(task);
        });
        text.setOnKeyPressed(e->{if(e.isShortcutDown() && e.getCode()==javafx.scene.input.KeyCode.ENTER)send.fire();});
        dialog.setOnHidden(e->{closed=true;releaseVideo();});
        dialog.show();text.requestFocus();
        if(selectVideo)javafx.application.Platform.runLater(this::chooseVideo);
    }
    private void choose(){
        var chooser=new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Ảnh","*.png","*.jpg","*.jpeg","*.gif"));
        if(!photos.isEmpty() && VideoFiles.video(photos.getFirst().getName())){error.setText("Gỡ video trước khi thêm ảnh.");return;}
        var files=chooser.showOpenMultipleDialog(SceneManager.getPrimaryStage());
        if(files==null)return;
        if(files.size()+photos.size()>(story?1:6)){error.setText(story?"Mỗi tin có một ảnh hoặc video.":"Chọn tối đa 6 ảnh.");return;}
        if(files.stream().anyMatch(f->f.length()>10485760) || java.util.stream.Stream.concat(files.stream(),photos.stream()).mapToLong(File::length).sum()>20971520){
            error.setText("Tối đa 10 MB mỗi ảnh và 20 MB cho một bài.");return;
        }
        photos.addAll(files);error.setText("");render();
    }
    private void render(){
        if(preview!=null){preview.close();preview=null;}
        previews.getChildren().clear();
        if(!photos.isEmpty() && VideoFiles.video(photos.getFirst().getName())){
            preview=new com.dituvippro.component.VideoView(null,144);
            preview.setPrefWidth(392);
            preview.preview(photos.getFirst().toPath());
            previews.getChildren().add(new VBox(4,preview,row(label(story?"MP4 · tối đa 60 giây":"MP4 · tối đa 3 phút","meta"),space(),
                action("x","Bỏ video",()->{photos.clear();releaseVideo();render();}))));
            if(previews.getScene()!=null)previews.getScene().getWindow().sizeToScene();
            return;
        }
        for(int i=0;i<photos.size();i++){
            int index=i;
            var image=new ImageView(new Image(photos.get(i).toURI().toString(),120,80,true,true,true));
            var left=action("arrow-left","Chuyển sang trái",()->{Collections.swap(photos,index,index-1);render();});
            left.setDisable(i==0);
            previews.getChildren().add(new VBox(image,row(left,action("x","Bỏ ảnh",()->{photos.remove(index);render();}))));
        }
        if(previews.getScene()!=null) previews.getScene().getWindow().sizeToScene();
    }
}
