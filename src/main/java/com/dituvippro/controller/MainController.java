package com.dituvippro.controller;

import com.dituvippro.client.ClientEventDispatcher;
import com.dituvippro.client.ClientSession;
import com.dituvippro.client.NetworkClient;
import com.dituvippro.component.AvatarView;
import com.dituvippro.model.Message;
import com.dituvippro.model.Notification;
import com.dituvippro.model.GroupCallSession;
import com.dituvippro.model.User;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.protocol.Request;
import com.dituvippro.util.SceneManager;
import com.dituvippro.util.NotificationDisplayPolicy;
import com.google.gson.JsonObject;
import com.dituvippro.component.Ui;
import com.dituvippro.util.Theme;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.input.*;
import com.dituvippro.model.Social.Query;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MainController {

    @FXML private StackPane contentArea;
    @FXML private HBox reconnectBanner;
    @FXML private StackPane callOverlay;

    // Sidebar User info
    @FXML private AvatarView myAvatar;
    @FXML private Label myNameLabel;
    @FXML private Label myUsernameLabel;

    // Badges
    @FXML private Label chatBadge;
    @FXML private Label notifBadge;

    // Nav Buttons
    @FXML private Button navFeedBtn;
    @FXML private Button navFriendsBtn;
    @FXML private Button navChatBtn;
    @FXML private Button navNotifBtn;
    @FXML private Button navProfileBtn;
    @FXML private Button navSettingsBtn;

    @FXML private Button navGroupBtn,navCreateBtn,navSavedBtn,navExploreBtn,navSearchBtn,logout,themeBtn;
    @FXML private VBox rail,account;
    @FXML private HBox bottom;
    @FXML private StackPane shell;
    @FXML private Label wordmark;
    @FXML private TextField search;
    @FXML private AvatarView topAvatar;
    private final javafx.animation.PauseTransition delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(300));
    private Button[] buttons(){
        return new Button[]{navFeedBtn,navFriendsBtn,navGroupBtn,navCreateBtn,navChatBtn,navNotifBtn,navProfileBtn,
            navSettingsBtn,navExploreBtn,navSearchBtn,navSavedBtn,logout};
    }
    private void adapt(double width) {
        boolean compact=width<1180;
        Ui.show(rail,width>=780);Ui.show(bottom,width<780);
        if(bottom.getChildren().isEmpty()){
            var overflow=new MenuButton("",Ui.icon("menu"));
            overflow.setAccessibleText("Thêm");
            for(Button b:buttons()){
                if(b==navFeedBtn || b==navChatBtn || b==navExploreBtn || b==navCreateBtn || b==navProfileBtn){
                    var copy=new Button("",Ui.icon(((org.kordamp.ikonli.javafx.FontIcon)b.getGraphic()).getIconCode().getDescription().substring(4)));
                    copy.setOnAction(e->b.fire());copy.setAccessibleText(b.getText());copy.setTooltip(new Tooltip(b.getText()));
                    copy.getStyleClass().add("quiet");bottom.getChildren().add(copy);
                }else{
                    var item=new MenuItem(b.getText());item.setOnAction(e->b.fire());overflow.getItems().add(item);
                }
            }
            bottom.getChildren().add(overflow);
        }
        rail.setPrefWidth(compact?84:224);
        rail.setMinWidth(compact?84:224);rail.setMaxWidth(compact?84:224);
        Ui.show(wordmark,!compact);
        Ui.show(account,!compact);
        for(var b:buttons()) b.setContentDisplay(compact?ContentDisplay.GRAPHIC_ONLY:ContentDisplay.LEFT);
    }
    @FXML private void theme(){
        Theme.toggle(shell.getScene());
        themeBtn.setGraphic(Ui.icon(Theme.dark?"moon":"sun"));
    }
    @FXML private void onNavGroup(){
        if(loadView("/fxml/chat.fxml",navGroupBtn) instanceof ChatController c) c.groups();
    }
    public void conversation(com.dituvippro.model.Conversation c){
        if(loadView("/fxml/chat.fxml",navChatBtn) instanceof ChatController chat) chat.selectConversation(c);
    }
    @FXML private void onNavCreate(){ Composer.open(false,null,this::onNavFeed); }
    @FXML private void onNavSearch(){ search.requestFocus();submitSearch(); }
    @FXML private void submitSearch(){delay.stop();
        int liveId=com.dituvippro.model.LiveRoom.linkId(search.getText().strip());
        if(liveId>0){LiveController.watch(null,liveId);return;}
        if(search.getText().strip().matches("dtpro://post/[0-9]{1,9}")){
            page(new Query("detail",Integer.parseInt(search.getText().strip().substring(13))),navSearchBtn);
            return;
        }
        page(new Query("search",0,search.getText().strip(),0),navSearchBtn);}
    @FXML public void onNavExplore(){page(new Query("explore",0),navExploreBtn);}
    @FXML public void onNavSaved(){page(new Query("saved",0),navSavedBtn);}
    public void profile(int id){page(new Query("profile",id),navProfileBtn);}
    public void editProfile(){loadView("/fxml/profile.fxml",navProfileBtn);}
    public void page(Query q,Button btn){
        if(loadView("/fxml/feed.fxml",btn) instanceof FeedController f) f.start(this,q);
    }
    private int chatUnreadCount = 0;
    private int notifUnreadCount = 0;
    private Object activeContentController;
    private String activeViewPath;
    private DisposableController activeCallController;
    private final List<ClientEventDispatcher.Subscription> realtimeSubscriptions = new ArrayList<>();
    private final NotificationDisplayPolicy notificationPolicy = new NotificationDisplayPolicy(3_000);

    @FXML
    public void initialize() {
        User user = ClientSession.getInstance().getCurrentUser();
        if (user != null) {
            if (myAvatar != null) myAvatar.setUser(user.getId(), user.getFullName(), user.getAvatarPath(), true);
            if (myNameLabel != null) myNameLabel.setText(user.getFullName());
            if (myUsernameLabel != null) myUsernameLabel.setText("@" + user.getUsername());
        }

        // Ẩn reconnect banner và call overlay ban đầu
        if (reconnectBanner != null) {
            reconnectBanner.setVisible(false);
            reconnectBanner.setManaged(false);
        }
        if (callOverlay != null) {
            callOverlay.setVisible(false);
            callOverlay.setManaged(false);
        }

        // Lắng nghe trạng thái ngắt kết nối từ NetworkClient
        NetworkClient.getInstance().setConnectionStatusListener(connected -> {
            if(!connected)LiveController.closeActive();
            if (!connected && activeCallController!=null)hideCallOverlay();
            if (reconnectBanner != null) {
                reconnectBanner.setVisible(!connected);
                reconnectBanner.setManaged(!connected);
            }
        });

        // Đăng ký nhận Realtime Push từ Server
        if(user==null) throw new IllegalStateException("Vui lòng đăng nhập.");
        refreshSidebarProfile(user);
        themeBtn.setGraphic(Ui.icon(Theme.dark?"moon":"sun"));
        shell.heightProperty().addListener((o,a,b)->rail.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("short"),b.doubleValue()<810));
        shell.widthProperty().addListener((o,a,b)->adapt(b.doubleValue()));
        shell.addEventFilter(KeyEvent.KEY_PRESSED,e->{
            if(e.isShortcutDown() && e.getCode()==KeyCode.K){search.requestFocus();search.selectAll();e.consume();}
            if(e.isShortcutDown() && e.getCode()==KeyCode.N){onNavCreate();e.consume();}
            if(e.getCode()==KeyCode.ESCAPE && search.isFocused()){search.clear();delay.stop();onNavFeed();navFeedBtn.requestFocus();}
        });
        delay.setOnFinished(e->submitSearch());
        search.textProperty().addListener((o,a,b)->{if(search.isFocused()) delay.playFromStart();});
        setupRealtimeListeners();
        Thread.startVirtualThread(()->{
            try{NetworkClient.getInstance().sendPacket(Packet.createRequest(PacketType.MESSAGE_DELIVERED,new Query("sync",0)));}
            catch(java.io.IOException ignored){}
        });

        // Mặc định nạp Bảng tin (Feed)
        page(new Query("home",0),navFeedBtn);
        refreshUnreadCounts();
    }

    private void setupRealtimeListeners() {
        realtimeSubscriptions.add(ClientEventDispatcher.getInstance().addListener(PacketType.NEW_MESSAGE, p -> {
            Message message = p.getDataAs(Message.class);
            if(message!=null && message.getSenderId()!=ClientSession.getInstance().getCurrentUser().getId()){
                var receipt=Packet.createRequest(PacketType.MESSAGE_DELIVERED,new Query("delivered",message.getConversationId(),"",message.getId()));
                Thread.startVirtualThread(()->{try{NetworkClient.getInstance().sendPacket(receipt);}catch(Exception ignored){}});
            }
            if(message!=null && message.muted)return;
            chatUnreadCount++;
            updateBadges();
            String eventKey = message != null && message.getId() > 0
                    ? "message:" + message.getId() : "message:" + p.getRequestId();
            String action=message==null?"":com.dituvippro.util.ChatFeedback.action(message);
            if (!notificationPolicy.isDuplicate(eventKey, System.currentTimeMillis())
                    && (!action.isEmpty() || notificationPolicy.shouldToast(PacketType.NEW_MESSAGE, activeViewPath))) {
                String sender = message != null && message.getSenderFullName() != null
                        ? message.getSenderFullName() : "Bạn bè";
                String preview=message==null?"Có tin nhắn mới":com.dituvippro.util.ChatFeedback.shorten(message.getContent());
                SceneManager.showToast(eventKey,sender+(action.isEmpty()?": "+preview:" "+action),false);
            }
        }));

        realtimeSubscriptions.add(ClientEventDispatcher.getInstance().addListener(PacketType.NEW_NOTIFICATION, p -> {
            notifUnreadCount++;
            updateBadges();
            Notification notification = p.getDataAs(Notification.class);
            String eventKey = notification != null && notification.getId() > 0
                    ? "notification:" + notification.getId() : "notification:" + p.getRequestId();
            if (!notificationPolicy.isDuplicate(eventKey, System.currentTimeMillis())
                    && notificationPolicy.shouldToast(PacketType.NEW_NOTIFICATION, activeViewPath)) {
                String content = notification != null && notification.getContent() != null
                        ? notification.getContent() : "Có thông báo mới!";
                SceneManager.showToast(eventKey, content, false);
            }
            if (activeContentController instanceof NotificationController notificationController) {
                notificationController.loadNotifications();
            }
        }));

        realtimeSubscriptions.add(ClientEventDispatcher.getInstance().addListener(PacketType.CALL_INCOMING, p -> {
            JsonObject obj = p.getData().getAsJsonObject();
            if (activeCallController != null || LiveController.isActive()) {
                Request.CallSignalRequest reject = new Request.CallSignalRequest();
                reject.setCallId(obj.get("callId").getAsInt());
                reject.setReceiverId(obj.get("callerId").getAsInt());
                reject.setCallType("AUDIO");
                reject.setSignal("BUSY");
                NetworkClient.getInstance().sendRequestAsync(
                        Packet.createRequest(PacketType.CALL_REJECT, reject)).exceptionally(ex -> null);
                SceneManager.showToast("Bạn đang trong một cuộc gọi khác.", true);
                return;
            }
            showIncomingCall(
                    obj.get("callId").getAsInt(),
                    obj.get("callerId").getAsInt(),
                    obj.has("callerName") ? obj.get("callerName").getAsString() : "Người gọi",
                    obj.has("callerAvatar") ? obj.get("callerAvatar").getAsString() : null,
                    obj.get("callType").getAsString());
        }));

        realtimeSubscriptions.add(ClientEventDispatcher.getInstance().addListener(
                PacketType.GROUP_CALL_INCOMING, p -> {
                    GroupCallSession session = p.getDataAs(GroupCallSession.class);
                    if (session == null) return;
                    if (activeCallController != null || LiveController.isActive()) {
                        Request.GroupCallSignalRequest reject = new Request.GroupCallSignalRequest(
                                session.getCallId(), session.getConversationId());
                        NetworkClient.getInstance().sendRequestAsync(
                                Packet.createRequest(PacketType.GROUP_CALL_REJECT, reject))
                                .exceptionally(ex -> null);
                        SceneManager.showToast("Bạn đang trong một cuộc gọi khác.", true);
                        return;
                    }
                    showIncomingGroupCall(session);
                }));
    }

    private void updateBadges() {
        if (chatBadge != null) {
            chatBadge.setText(String.valueOf(chatUnreadCount));
            chatBadge.setVisible(chatUnreadCount > 0);
            chatBadge.setManaged(chatUnreadCount > 0);
        }
        if (notifBadge != null) {
            notifBadge.setText(String.valueOf(notifUnreadCount));
            notifBadge.setVisible(notifUnreadCount > 0);
            notifBadge.setManaged(notifUnreadCount > 0);
        }
    }

    @FXML
    public void onNavFeed() {
        page(new Query("home",0),navFeedBtn);
    }

    @FXML
    public void onNavFriends() {
        loadView("/fxml/friends.fxml", navFriendsBtn);
    }

    @FXML
    public void onNavChat() {
        loadView("/fxml/chat.fxml", navChatBtn);
    }

    @FXML
    public void onNavNotif() {
        loadView("/fxml/notifications.fxml", navNotifBtn);
    }

    @FXML
    public void onNavProfile() {
        profile(ClientSession.getInstance().getCurrentUser().getId());
    }

    @FXML
    public void onNavSettings() {
        loadView("/fxml/settings.fxml", navSettingsBtn);
    }

    @FXML
    public void onLogout() {
        LiveController.closeActive();
        if (activeCallController != null) activeCallController.dispose();
        disposeActiveContent();
        realtimeSubscriptions.forEach(ClientEventDispatcher.Subscription::close);
        realtimeSubscriptions.clear();
        delay.stop();
        NetworkClient.getInstance().setConnectionStatusListener(null);
        com.dituvippro.client.MediaDownloadClient.getInstance().clear();
        AvatarView.clearCache();
        Theme.prefs.remove("session");
        Packet logout = new Packet(PacketType.LOGOUT);
        shell.setDisable(true);
        var net=NetworkClient.getInstance();
        net.sendRequestAsync(logout).completeOnTimeout(null,2,java.util.concurrent.TimeUnit.SECONDS)
            .whenCompleteAsync((response,error)->{
                net.disconnect();
                Platform.runLater(()->{
                    ClientSession.getInstance().clear();
                    SceneManager.switchScene("/fxml/login.fxml","DTPRO Social · Đăng nhập",1100,740);
                });
            });
    }

    @FXML
    public void onRetryConnect(){ onLogout(); }

    public Object loadView(String fxmlPath, Button activeBtn) {
        try {
            FXMLLoader loader = createFxmlLoader(fxmlPath);
            Parent view = loader.load();
            Object controller = loader.getController();

            if(controller instanceof SettingsController settings){
                settings.logout=this::onLogout;settings.toggle=this::theme;
            } else if(controller instanceof FriendsController friendsController) {
                friendsController.setOnOpenChat(this::openChatWithUser);
            } else if (controller instanceof ChatController chatController) {
                chatController.setOnUnreadChanged(this::refreshUnreadCounts);
                chatController.setOnOutgoingCall(this::showOutgoingCall);
                chatController.setOnOutgoingGroupCall(this::showOutgoingGroupCall);
            } else if (controller instanceof NotificationController notificationController) {
                notificationController.setOnUnreadChanged(this::refreshUnreadCounts);
                notificationController.open=n->{
                    if(n.getContent().endsWith("đã gửi yêu cầu theo dõi."))FollowRequests.open(this::onNavNotif);
                    else if(n.getType().startsWith("POST_"))page(new Query("detail",n.getReferenceId()),null);
                    else if(n.getType().startsWith("FRIEND"))onNavFriends();
                    else if(n.getType().equals("NEW_MESSAGE"))
                        com.dituvippro.client.SocialClient.get(PacketType.GET_CONVERSATIONS,null,r->{
                            for(var c:r.getDataAs(com.dituvippro.model.Conversation[].class))
                                if(java.util.Objects.equals(c.getId(),n.getReferenceId())){conversation(c);return;}
                            onNavChat();
                        });
                    else profile(n.getSenderId());
                };
            } else if (controller instanceof ProfileController profileController) {
                profileController.setOnProfileUpdated(this::refreshSidebarProfile);
            }

            disposeActiveContent();
            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
            Ui.fade(view);
            activeContentController = controller;
            activeViewPath = fxmlPath;

            highlightNavButton(activeBtn);
            return controller;
        } catch (IOException e) {
            e.printStackTrace();
            SceneManager.showToast("Lỗi nạp giao diện: " + e.getMessage(), true);
            return null;
        }
    }

    public void openChatWithUser(User user) {
        Object controller = loadView("/fxml/chat.fxml", navChatBtn);
        if (controller instanceof ChatController chatController) {
            chatController.openChatWithUser(user);
        }
    }

    private void refreshSidebarProfile(User user) {
        if (user == null) return;
        topAvatar.setUser(user.getId(),user.getFullName(),user.getAvatarPath(),false);
        if (myAvatar != null) myAvatar.setUser(user.getId(), user.getFullName(), user.getAvatarPath(), true);
        if (myNameLabel != null) myNameLabel.setText(user.getFullName());
        if (myUsernameLabel != null) myUsernameLabel.setText("@" + user.getUsername());
    }

    private void refreshUnreadCounts() {
        if (!NetworkClient.getInstance().isConnected()) return;
        Packet request = new Packet(PacketType.GET_UNREAD_COUNTS);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> {
            if (!response.isSuccess() || response.getData() == null) return;
            JsonObject counts = response.getData().getAsJsonObject();
            Platform.runLater(() -> {
                chatUnreadCount = counts.has("messages") ? counts.get("messages").getAsInt() : 0;
                notifUnreadCount = counts.has("notifications") ? counts.get("notifications").getAsInt() : 0;
                updateBadges();
            });
        }).exceptionally(ex -> null);
    }

    private void disposeActiveContent() {
        if (activeContentController instanceof DisposableController disposableController) {
            disposableController.dispose();
        }
        activeContentController = null;
    }

    private void highlightNavButton(Button activeBtn) {
        delay.stop();
        for(Button b:buttons()) if(b!=null)b.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"),b==activeBtn);
    }

    public void showIncomingCall(int callId, int callerId, String callerName, String callerAvatar, String callType) {
        try {
            FXMLLoader loader = createFxmlLoader("/fxml/call.fxml");
            Parent view = loader.load();
            CallController controller = loader.getController();
            if (activeCallController != null) activeCallController.dispose();
            activeCallController = controller;
            if(activeContentController instanceof ChatController chat)controller.prepareAudio=chat::prepareForCall;
            controller.initIncomingCall(callId, callerId, callerName, callerAvatar, callType, this::hideCallOverlay);

            callOverlay.getChildren().clear();
            callOverlay.getChildren().add(view);
            callOverlay.setVisible(true);
            callOverlay.setManaged(true);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void showOutgoingCall(int callId, int receiverId, String receiverName, String receiverAvatar,boolean video) {
        try {
            FXMLLoader loader = createFxmlLoader("/fxml/call.fxml");
            Parent view = loader.load();
            CallController controller = loader.getController();
            if (activeCallController != null) activeCallController.dispose();
            activeCallController = controller;
            if(activeContentController instanceof ChatController chat)controller.prepareAudio=chat::prepareForCall;
            controller.initOutgoingCall(callId, receiverId, receiverName, receiverAvatar, video,this::hideCallOverlay);
            callOverlay.getChildren().setAll(view);
            callOverlay.setVisible(true);
            callOverlay.setManaged(true);
        } catch (IOException e) {
            SceneManager.showToast("Không thể mở cửa sổ cuộc gọi: " + e.getMessage(), true);
        }
    }

    public void showIncomingGroupCall(GroupCallSession session) {
        showGroupCall(session, true);
    }

    public void showOutgoingGroupCall(GroupCallSession session) {
        showGroupCall(session, false);
    }

    private void showGroupCall(GroupCallSession session, boolean incoming) {
        try {
            FXMLLoader loader = createFxmlLoader("/fxml/group-call.fxml");
            Parent view = loader.load();
            GroupCallController controller = loader.getController();
            if (activeCallController != null) activeCallController.dispose();
            activeCallController = controller;
            if(activeContentController instanceof ChatController chat)controller.prepareAudio=chat::prepareForCall;
            if (incoming) controller.initIncoming(session, this::hideCallOverlay);
            else controller.initOutgoing(session, this::hideCallOverlay);
            callOverlay.getChildren().setAll(view);
            callOverlay.setVisible(true);
            callOverlay.setManaged(true);
        } catch (IOException e) {
            SceneManager.showToast("Không thể mở cuộc gọi nhóm: " + e.getMessage(), true);
        }
    }

    private FXMLLoader createFxmlLoader(String fxmlPath) throws IOException {
        URL fxmlUrl = SceneManager.findResource(fxmlPath);
        if (fxmlUrl == null) {
            throw new IOException("Không thể định vị được tệp FXML: " + fxmlPath);
        }
        return new FXMLLoader(fxmlUrl);
    }

    public void hideCallOverlay() {
        if (activeCallController != null) {
            activeCallController.dispose();
            activeCallController = null;
        }
        callOverlay.getChildren().clear();
        callOverlay.setVisible(false);
        callOverlay.setManaged(false);
    }
}
