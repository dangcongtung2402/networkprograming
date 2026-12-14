package com.dituvippro.controller;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.protocol.*;
import com.dituvippro.util.*;
import com.dituvippro.viewmodel.AuthViewModel;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class RegisterController {
    @FXML private TextField fullName,user,email,password,confirm;
    @FXML private Button submit;
    @FXML private Hyperlink back;
    @FXML private Label e0,e1,e2,e3,e4;
    @FXML private HBox layout;
    @FXML private VBox hero,form;
    private TextField[] fields;
    private Label[] notes;
    @FXML public void initialize(){
        LoginController.responsive(layout,hero,form);
        fields=new TextField[]{fullName,user,email,password,confirm};
        notes=new Label[]{e0,e1,e2,e3,e4};
        for(int i=0;i<5;i++){
            final int index=i;
            notes[i].managedProperty().bind(notes[i].textProperty().isNotEmpty());
            fields[i].textProperty().addListener((o,a,b)->{
                validate(index);
                if(index==3 && !confirm.getText().isEmpty()) validate(4);
            });
        }
    }
    private boolean validate(int i) {
        String value=fields[i].getText().strip();
        String error=switch(i){
            case 0 -> value.isBlank() || value.length()>100?"Nhập họ tên từ 1 đến 100 ký tự.":"";
            case 1 -> value.length()<3 || value.length()>50 || value.contains(" ")?"Dùng 3–50 ký tự, không có dấu cách.":"";
            case 2 -> AuthViewModel.emailValid(value)?"":"Nhập đúng định dạng email.";
            case 3 -> value.length()<6?"Dùng ít nhất 6 ký tự.":"";
            default -> confirm.getText().equals(password.getText())?"":"Mật khẩu chưa khớp.";
        };
        notes[i].setText(error);
        return error.isEmpty();
    }
    @FXML public void onRegister(){
        boolean valid=true;
        for(int i=4;i>=0;i--) if(!validate(i)){ fields[i].requestFocus();valid=false; }
        if(!valid || submit.isDisabled()) return;
        var req=new Request.RegisterRequest(fullName.getText().strip(),user.getText().strip(),password.getText());
        req.setEmail(email.getText().strip());
        submit.setDisable(true);back.setDisable(true);submit.setText("Đang đăng ký…");
        NetworkClient.getInstance().sendRequestAsync(Packet.createRequest(PacketType.REGISTER,req))
            .whenComplete((res,ex)->Platform.runLater(()->{
                submit.setDisable(false);back.setDisable(false);submit.setText("Đăng ký");
                if(ex!=null) e4.setText("Kiểm tra lại kết nối máy chủ.");
                else if(!res.isSuccess()) {
                    String m=res.getMessage();
                    (m.toLowerCase().contains("email")?e2:e1).setText(m);
                } else {
                    onBackToLogin();
                    SceneManager.showToast("Đã tạo tài khoản. Bạn có thể đăng nhập.",false);
                }
            }));
    }
    @FXML public void onBackToLogin(){ SceneManager.switchScene("/fxml/login.fxml","DTPRO Social · Đăng nhập",1100,740); }
    @FXML public void theme(){Theme.toggle(layout.getScene());}
}
