package com.dituvippro.controller;

import com.dituvippro.client.*;
import com.dituvippro.component.Ui;
import com.dituvippro.protocol.*;
import com.dituvippro.util.*;
import com.dituvippro.viewmodel.AuthViewModel;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class LoginController {
    @FXML private TextField usernameField,serverIpField,visiblePassword;
    @FXML private PasswordField passwordField;
    @FXML private Button eye,check,loginBtn;
    @FXML private Hyperlink register;
    @FXML private CheckBox remember;
    @FXML private Label connectionStatusLabel,error;
    @FXML private HBox layout;
    @FXML private VBox hero,form;
    private final AuthViewModel vm=new AuthViewModel();
    private final NetworkClient net=NetworkClient.getInstance();

    @FXML public void initialize() {
        responsive(layout,hero,form);
        serverIpField.setText(Theme.prefs.get("host",System.getProperty("dtpro.host","localhost:5000")));
        usernameField.setText(Theme.prefs.get("user",""));
        remember.setSelected(!usernameField.getText().isBlank());
        if(!net.isConnected() && !Theme.prefs.get("session","").isEmpty()
                && Theme.prefs.get("sessionHost","").equals(serverIpField.getText()))Platform.runLater(this::restore);
        visiblePassword.textProperty().bindBidirectional(passwordField.textProperty());
        eye.setGraphic(Ui.icon("eye"));
        eye.setOnAction(e->{
            boolean reveal=passwordField.isVisible();
            Ui.show(passwordField,!reveal);
            Ui.show(visiblePassword,reveal);
            eye.setGraphic(Ui.icon(reveal?"eye-off":"eye"));
            TextField active=reveal?visiblePassword:passwordField;
            active.requestFocus();
            active.end();
        });
        serverIpField.textProperty().addListener((o,a,b)->{
            vm.verified.set(false);
            status("Kiểm tra lại địa chỉ máy chủ.",false);
        });
        net.setConnectionStatusListener(ok->{
            if(!ok && !vm.busy.get()) { vm.verified.set(false); status("Đã mất kết nối. Hãy kiểm tra lại.",false); }
        });
        if(net.isConnected()) {
            var s=ClientSession.getInstance();
            serverIpField.setText(s.getServerHost()+":"+s.getServerPort());
            vm.verified.set(true);
            status("Đã kết nối",true);
        }
        serverIpField.disableProperty().bind(vm.busy);
        check.disableProperty().bind(vm.busy);
        register.disableProperty().bind(vm.busy.or(vm.verified.not()));
        loginBtn.disableProperty().bind(register.disableProperty());
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        usernameField.textProperty().addListener((o,a,b)->error.setText(""));
        passwordField.textProperty().addListener((o,a,b)->error.setText(""));
    }
    static void responsive(HBox layout,VBox hero,VBox form) {
        layout.widthProperty().addListener((o,a,b)->Ui.show(hero,b.doubleValue()>=900));
        form.setMaxWidth(460);
    }
    private void status(String message,boolean ok) {
        connectionStatusLabel.setText(message);
        connectionStatusLabel.getStyleClass().setAll("label",ok?"success-note":"error-note");
    }
    private void restore(){
        AuthViewModel.Address address;
        try{ address=AuthViewModel.Address.parse(serverIpField.getText()); }catch(Exception ex){return;}
        vm.busy.set(true);connectionStatusLabel.setText("Đang khôi phục phiên…");
        var task=AuthViewModel.check(address,true);
        task.setOnFailed(e->{net.disconnect();vm.busy.set(false);status("Không kết nối được máy chủ đã lưu.",false);});
        task.setOnSucceeded(e->{
            var resume=new Packet(PacketType.RESUME);resume.setMessage(Theme.prefs.get("session",""));
            net.sendRequestAsync(resume).whenComplete((r,err)->Platform.runLater(()->{
                vm.busy.set(false);
                if(err==null && r.isSuccess()){enter(r);return;}
                Theme.prefs.remove("session");vm.verified.set(net.isConnected());
                status("Phiên hết hạn. Vui lòng đăng nhập lại.",false);
            }));
        });
        Thread.startVirtualThread(task);
    }
    private void enter(Packet res){
        var login=res.getDataAs(Response.LoginResponse.class);
        if(login.token!=null){
            Theme.prefs.put("session",login.token);
            Theme.prefs.put("sessionHost",Theme.prefs.get("host",""));
        }else Theme.prefs.remove("session");
        ClientSession.getInstance().setLoggedInUser(login);
        SceneManager.switchScene("/fxml/main.fxml","DTPRO Social",1320,850);
    }
    @FXML public void onCheckConnection() {
        if(vm.busy.get()) return;
        AuthViewModel.Address addr;
        try { addr=AuthViewModel.Address.parse(serverIpField.getText()); }
        catch(IllegalArgumentException e) { status("Nhập IP hoặc tên máy chủ, ví dụ localhost:5000.",false); return; }
        vm.verified.set(false);
        vm.busy.set(true);
        connectionStatusLabel.setText("Đang kiểm tra kết nối…");
        var task=AuthViewModel.check(addr,true);
        task.setOnSucceeded(e->{
            vm.busy.set(false);
            vm.verified.set(net.isConnected());
            if(!net.isConnected()) { status("Máy chủ vừa ngắt kết nối.",false);return; }
            Theme.prefs.put("host",addr.host()+":"+addr.port());
            status("Đã kết nối  ·  "+net.tlsVersion()+"  ·  "+task.getValue()+" ms",true);
            usernameField.requestFocus();
        });
        task.setOnFailed(e->{ vm.busy.set(false);net.disconnect();status(net.lastConnectionError().isBlank()?"Máy chủ không phản hồi.":net.lastConnectionError(),false); });
        Thread.startVirtualThread(task);
    }
    @FXML public void onLogin() {
        if(loginBtn.isDisabled()) return;
        String user=usernameField.getText().trim(), password=passwordField.getText();
        if(user.isEmpty() || password.isEmpty()) {
            error.setText(user.isEmpty()?"Nhập tên người dùng.":"Nhập mật khẩu.");
            (user.isEmpty()?usernameField:passwordField.isVisible()?passwordField:visiblePassword).requestFocus();
            return;
        }
        vm.busy.set(true);
        loginBtn.setText("Đang đăng nhập…");
        var packet=Packet.createRequest(PacketType.LOGIN,new Request.LoginRequest(user,password));
        if(remember.isSelected())packet.setMessage("remember");
        net.sendRequestAsync(packet).whenComplete((res,ex)->Platform.runLater(()->{
            vm.busy.set(false);
            loginBtn.setText("Đăng nhập");
            if(ex!=null || !res.isSuccess()) {
                error.setText(ex!=null?"Không nhận được phản hồi từ máy chủ.":res.getMessage());
                vm.verified.set(net.isConnected());
                return;
            }
            Theme.prefs.put("user",remember.isSelected()?user:"");
            enter(res);
        }));
    }
    @FXML public void onGoToRegister() {
        if(vm.verified.get()) SceneManager.switchScene("/fxml/register.fxml","DTPRO Social · Đăng ký",1100,760);
    }
    @FXML public void theme(){ Theme.toggle(layout.getScene()); }
}
