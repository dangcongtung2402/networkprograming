package com.dituvippro.component;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.protocol.*;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.StackPane;
import java.io.ByteArrayInputStream;
import java.util.Base64;

public final class PhotoView extends StackPane {
    private int generation;
    public final ImageView image=new ImageView();
    public PhotoView(){
        image.setPreserveRatio(true);
        setMinWidth(0);
        image.fitWidthProperty().bind(widthProperty());
        image.setFitHeight(560);
        getStyleClass().add("photo");
        var clip=new javafx.scene.shape.Rectangle();
        clip.widthProperty().bind(widthProperty());clip.heightProperty().bind(heightProperty());
        clip.setArcWidth(24);clip.setArcHeight(24);setClip(clip);
        setOnMouseClicked(e->{
            if(image.getImage()==null)return;
            var big=new ImageView(image.getImage());
            big.setPreserveRatio(true);
            var screen=javafx.stage.Screen.getPrimary().getVisualBounds();
            big.setFitHeight(screen.getHeight()-180);big.setFitWidth(screen.getWidth()-120);
            Ui.dialog("Xem ảnh",big).show();
        });
    }
    public void load(Packet packet,Runnable ready){
        int version=++generation;
        image.setImage(null);
        getChildren().setAll(new ProgressIndicator());
        NetworkClient.getInstance().sendRequestAsync(packet).thenApplyAsync(res->{
            if(!res.isSuccess()) throw new IllegalArgumentException();
            byte[] bytes=Base64.getDecoder().decode(res.getData().getAsJsonObject().get("base64Data").getAsString());
            return new Image(new ByteArrayInputStream(bytes),1600,1600,true,true);
        }).whenComplete((img,err)->Platform.runLater(()->{
            if(version!=generation)return;
            if(err!=null || img.isError()){getChildren().setAll(new Label("Không tải được ảnh"));return;}
            image.setImage(img);getChildren().setAll(image);
            if(ready!=null)ready.run();
        }));
    }
}
