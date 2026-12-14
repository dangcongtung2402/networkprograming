package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.audio.AudioDevices;
import com.dituvippro.util.*;
import com.dituvippro.viewmodel.AuthViewModel;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class SettingsController {
    @FXML private Label serverHostLabel,serverPortLabel,clientStatusLabel;
    @FXML private Button check;
    @FXML private CheckBox night,privacy;
    @FXML private void requests(){ FollowRequests.open(()->{}); }
    @FXML private void privacy(){setPrivacy(privacy.isSelected()?"private":"public");}
    private void setPrivacy(String mode){
        privacy.setDisable(true);
        var req=com.dituvippro.protocol.Packet.createRequest(com.dituvippro.protocol.PacketType.PRIVACY,new com.dituvippro.model.Social.Query(mode,0));
        SocialClient.run(null,req,res->{privacy.setSelected(res.getData().getAsBoolean());privacy.setDisable(false);},
            msg->{if(!"read".equals(mode)){privacy.setSelected(!privacy.isSelected());privacy.setDisable(false);} SceneManager.showToast(msg,true);});
    }
    @FXML private Label account;
    Runnable logout,toggle;
    @FXML private void signOut(){logout.run();}
    @FXML private void revoke(){
        SocialClient.get(com.dituvippro.protocol.PacketType.REVOKE_SESSION,null,r->{
            Theme.prefs.remove("session");SceneManager.showToast("Đã tắt đăng nhập tự động.",false);
        });
    }
    @FXML private void password(){
        var old=new PasswordField();var next=new PasswordField();var repeat=new PasswordField();
        var error=com.dituvippro.component.Ui.label("","error-note");error.setWrapText(true);
        Button update=new Button("Đổi mật khẩu");update.getStyleClass().add("primary");
        var form=new javafx.scene.layout.VBox(8,new Label("Mật khẩu hiện tại"),old,new Label("Mật khẩu mới"),next,new Label("Nhập lại mật khẩu"),repeat,error,update);
        form.setPrefWidth(360);
        var dialog=com.dituvippro.component.Ui.dialog("Đổi mật khẩu",form);
        update.setOnAction(e->{
            if(!next.getText().equals(repeat.getText())){error.setText("Mật khẩu chưa khớp.");return;}
            var p=com.dituvippro.protocol.Packet.createRequest(com.dituvippro.protocol.PacketType.CHANGE_PASSWORD,java.util.Map.of("old",old.getText(),"next",next.getText()));
            SocialClient.run(update,p,r->{Theme.prefs.remove("session");dialog.close();SceneManager.showToast("Đã đổi mật khẩu.",false);},error::setText);
        });
        dialog.show();
    }
    @FXML private ComboBox<String> microphone,speaker;
    private void loadDevice(ComboBox<String> combo,boolean input){
        Thread.startVirtualThread(()->{
            var names=AudioDevices.names(input);
            String selected=AudioDevices.selected(input,names);
            javafx.application.Platform.runLater(()->{
                combo.getItems().setAll(names);
                combo.setPromptText(input?"Không có micro":"Không có loa");
                if(names.isEmpty())return;
                combo.setValue(selected);
                combo.setDisable(false);
                combo.setOnAction(e->{
                    AudioDevices.choose(input,combo.getValue());
                    SceneManager.showToast((input?"Đã chọn micro ":"Đã chọn loa ")+combo.getValue(),false);
                });
            });
        });
    }
    @FXML public void initialize(){
        loadDevice(microphone,true);
        loadDevice(speaker,false);
        var session=ClientSession.getInstance();
        account.setText(session.getCurrentUser().getFullName()+"  ·  @"+session.getCurrentUser().getUsername());
        serverHostLabel.setText(session.getServerHost());
        serverPortLabel.setText("Cổng "+session.getServerPort());
        setPrivacy("read");
        night.setSelected(Theme.dark);
        ping();
    }
    @FXML private void ping(){
        var task=AuthViewModel.check(null,false);
        check.setDisable(true);
        clientStatusLabel.setText("Đang kiểm tra…");
        task.setOnSucceeded(e->{check.setDisable(false);clientStatusLabel.setText("Đã kết nối  ·  "+NetworkClient.getInstance().tlsVersion()+"  ·  "+task.getValue()+" ms");});
        task.setOnFailed(e->{check.setDisable(false);clientStatusLabel.setText("Máy chủ không phản hồi.");});
        Thread.startVirtualThread(task);
    }
    @FXML private void change(){
        if(new Alert(Alert.AlertType.CONFIRMATION,"Đăng xuất để chọn máy chủ khác?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK) logout.run();
    }
    @FXML private void theme(){toggle.run();}
    @FXML private void onClearCache(){
        MediaDownloadClient.getInstance().clear();
        com.dituvippro.component.AvatarView.clearCache();
        SceneManager.showToast("Đã xóa bộ nhớ đệm.",false);
    }
}
