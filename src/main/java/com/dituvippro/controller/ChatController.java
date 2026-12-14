package com.dituvippro.controller;

import com.dituvippro.audio.VoiceRecorder;
import com.dituvippro.client.ClientEventDispatcher;
import com.dituvippro.client.ClientSession;
import com.dituvippro.client.NetworkClient;
import com.dituvippro.component.AvatarView;
import com.dituvippro.component.ConversationCell;
import com.dituvippro.component.EmptyStateView;
import com.dituvippro.component.MessageBubble;
import com.dituvippro.component.Ui;
import com.dituvippro.client.SocialClient;
import com.dituvippro.model.Social.Query;
import javafx.scene.layout.StackPane;
import javafx.scene.control.*;
import javafx.scene.input.*;
import com.dituvippro.model.Conversation;
import com.dituvippro.model.GroupCallSession;
import com.dituvippro.model.GroupMember;
import com.dituvippro.model.GroupMemberRemovedEvent;
import com.dituvippro.model.Message;
import com.dituvippro.model.User;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.protocol.Request;
import com.dituvippro.protocol.ChatMessageRequests;
import com.dituvippro.util.SceneManager;
import com.dituvippro.util.AsyncErrors;
import com.dituvippro.util.FileUtils;
import com.dituvippro.util.ChatFeedback;
import com.google.gson.JsonObject;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.util.Base64;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class ChatController implements DisposableController {

    @FXML private VBox conversationListContainer;
    @FXML private TextField searchConvField;

    // Chat Active Area
    @FXML private VBox chatActiveArea;
    @FXML private VBox chatEmptyArea;

    // Header
    @FXML private AvatarView activeAvatar;
    @FXML private Label activeNameLabel;
    @FXML private Label activeStatusLabel;
    @FXML private Button callAudioBtn,callVideoBtn;
    @FXML private Button addMemberBtn;
    @FXML private Button membersBtn;

    // Messages
    @FXML private ScrollPane messagesScrollPane;
    @FXML private VBox messagesContainer;

    // Input Box
    @FXML private javafx.scene.control.TextArea messageInputField;
    @FXML private Button all,direct,group,older,goBack;
    @FXML private VBox inbox,details,shared;
    @FXML private StackPane workspace;
    @FXML private TextField findMessage;
    @FXML private Label detailsName;
    private final java.util.TreeMap<Integer,Message> history=new java.util.TreeMap<>();
    private final java.util.Map<String,String> drafts=new java.util.HashMap<>();
    private String draftKey(Conversation c){return c.isGroup()?"g"+c.getId():"u"+c.getOtherUserId();}
    private void layoutChat(){
        double w=inbox.getParent().getLayoutBounds().getWidth();
        boolean mobile=w<790;
        boolean detailsOnly=w<1050 && details.isVisible();
        Ui.show(inbox,!detailsOnly && (!mobile || currentConversation==null));
        Ui.show(workspace,(!mobile || currentConversation!=null) && !(w<680 && detailsOnly));
        details.setMaxWidth(w<680?Double.MAX_VALUE:268);HBox.setHgrow(details,w<680?Priority.ALWAYS:Priority.NEVER);
        Ui.show(goBack,mobile && !detailsOnly);
    }
    @FXML private void goBack(){
        if(currentConversation!=null)drafts.put(draftKey(currentConversation),messageInputField.getText());
        currentConversation=null;showEmptyChat();layoutChat();
    }
    @FXML private void info(){
        Ui.show(details,!details.isVisible());layoutChat();findMessage.clear();
        detailsName.setText(currentConversation.getDisplayName());
    }
    private void filterMessages(){
        String term=findMessage.getText().strip().toLowerCase();
        for(var n:messagesContainer.getChildren())if(n.getUserData() instanceof Message m)
            Ui.show(n,(m.getContent()+" "+m.getFileName()+" "+m.getSenderFullName()).toLowerCase().contains(term));
    }
    private void append(Message msg){
        if(history.putIfAbsent(msg.getId(),msg)!=null)return;
        if(history.size()==1)renderHistory();
        else {
            if(msg.getFileId()!=null && shared.getChildren().size()==1 && shared.getChildren().getFirst() instanceof Label)
                shared.getChildren().clear();
            display(msg);filterMessages();
        }
    }
    private void display(Message m){
        var bubble=new MessageBubble(m);bubble.setUserData(m);
        var copy=new MenuItem("Sao chép",Ui.icon("copy"));
        var reply=new MenuItem("Trả lời",Ui.icon("corner-up-left"));
        String value=java.util.Objects.toString(m.getContent(),"");
        copy.setOnAction(e->{var c=new ClipboardContent();c.putString(value);Clipboard.getSystemClipboard().setContent(c);});
        reply.setOnAction(e->{
            messageInputField.setText("“"+value.substring(0,Math.min(100,value.length()))+"”\n");
            messageInputField.requestFocus();messageInputField.end();
        });
        var menu=new ContextMenu(reply,copy);
        Runnable options=()->{
            menu.getItems().setAll(reply,copy);
            if(currentConversation==null)return;
            ChatTools.menu(menu,m,state!=null && state.manage(),currentConversation.isGroup());
            if(m.getContent()!=null && m.getContent().startsWith("dtpro://join/")){
                MenuItem join=new MenuItem("Tham gia nhóm");join.setOnAction(e->joinLink(m.getContent()));menu.getItems().add(join);
            }
        };
        if(!m.recalled && !"SYSTEM".equals(m.getType())){
            bubble.setOnContextMenuRequested(e->{options.run();menu.show(bubble,e.getScreenX(),e.getScreenY());});
            var more=Ui.action("more-horizontal","Tùy chọn tin nhắn",()->{});
            more.setOnAction(e->{options.run();menu.show(more,javafx.geometry.Side.BOTTOM,0,0);});
            bubble.getChildren().add(m.getSenderId()==ClientSession.getInstance().getCurrentUser().getId()?0:bubble.getChildren().size(),more);
        }
        messagesContainer.getChildren().add(bubble);
        if(m.getFileId()!=null){
            var file=Ui.button("IMAGE".equals(m.getType())?"image":"paperclip",m.getFileName(),()->{
                var content=new MessageBubble(m);
                Ui.dialog("Tệp đã chia sẻ",content).show();
            });
            file.setMaxWidth(Double.MAX_VALUE);shared.getChildren().addFirst(file);
        }
    }
    private void renderHistory(){
        messagesContainer.getChildren().clear();shared.getChildren().clear();
        java.time.LocalDate previous=null;
        for(var m:history.values()){
            var day=m.getCreatedAt()==null?null:m.getCreatedAt().toLocalDateTime().toLocalDate();
            if(day!=null && !day.equals(previous)){
                previous=day;
                var l=Ui.label(day.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),"meta");
                l.setMaxWidth(Double.MAX_VALUE);l.setAlignment(javafx.geometry.Pos.CENTER);
                messagesContainer.getChildren().add(l);
            }
            display(m);
        }
        if(shared.getChildren().isEmpty())shared.getChildren().add(Ui.label("Chưa có tệp đính kèm.","meta"));
        if(history.isEmpty())messagesContainer.getChildren().add(Ui.label("Hãy gửi lời chào đầu tiên.","meta"));
        filterMessages();
    }
    @FXML private void older(){
        if(currentConversation==null || history.isEmpty())return;
        int id=currentConversation.getId();
        var packet=Packet.createRequest(PacketType.GET_MESSAGES,history.firstKey());packet.setMessage(""+id);
        SocialClient.run(older,packet,res->{
            if(currentConversation==null || currentConversation.getId()!=id)return;
            Message[] list=res.getDataAs(Message[].class);
            for(var m:list)history.put(m.getId(),m);
            Ui.show(older,list.length==50);renderHistory();
        },null);
    }
    private Conversation[] cached=new Conversation[0];
    private int filter;
    @FXML public void groups(){filter=2;renderList();}
    @FXML private void allChats(){filter=0;renderList();}
    @FXML private void directChats(){filter=1;renderList();}
    private void renderList(){
        Button[] buttons={all,direct,group};
        for(int i=0;i<3;i++)buttons[i].pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("active"),i==filter);
        conversationListContainer.getChildren().clear();
        String term=searchConvField.getText().strip().toLowerCase();
        for(Conversation c:cached){
            if((filter==1 && c.isGroup()) || (filter==2 && !c.isGroup()) || !c.getDisplayName().toLowerCase().contains(term))continue;
            var cell=new ConversationCell(c,currentConversation!=null && currentConversation.getId()==c.getId());
            cell.setOnMouseClicked(e->selectConversation(c));
            cell.setFocusTraversable(true);
            cell.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER)selectConversation(c);});
            conversationListContainer.getChildren().add(cell);
        }
        if(conversationListContainer.getChildren().isEmpty())
            conversationListContainer.getChildren().add(com.dituvippro.component.Ui.label("Chưa có cuộc trò chuyện phù hợp.","meta"));
    }
    @FXML private void compose(){
        var search=new TextField();search.setPromptText("Tìm bạn bè");
        var list=new VBox(8);
        var pane=new ScrollPane(list);pane.setPrefViewportHeight(360);pane.setPrefViewportWidth(340);
        var dialog=com.dituvippro.component.Ui.dialog("Tin nhắn mới",new VBox(8,search,pane));
        com.dituvippro.client.SocialClient.get(PacketType.GET_FRIENDS,null,r->{
            for(User u:r.getDataAs(User[].class)){
                var b=com.dituvippro.component.Ui.button("send",u.getFullName(),()->{dialog.close();openChatWithUser(u);});
                list.getChildren().add(b);
            }
            if(list.getChildren().isEmpty())list.getChildren().add(new Label("Kết bạn trước khi trò chuyện."));
        });
        search.textProperty().addListener((o,a,b)->list.getChildren().forEach(n->{
            if(n instanceof Button btn)com.dituvippro.component.Ui.show(btn,btn.getText().toLowerCase().contains(b.toLowerCase()));
        }));
        dialog.show();
    }
    @FXML private Button sendBtn;
    @FXML private Button voiceBtn;
    @FXML private javafx.scene.layout.FlowPane emojis;
    @FXML private Label recordingTime;
    @FXML private HBox recordingBar;
    private final javafx.animation.Timeline recordingTimer=new javafx.animation.Timeline();
    @FXML private void showEmoji(){
        if(emojis.getChildren().isEmpty()){
            for(String icon:"😀 😄 😂 😊 😍 😘 😎 😇 🤔 😅 😭 😮 😢 😡 😴 🙏 👍 👎 👏 👋 💪 🤝 ❤ 💜 💯 🔥 🎉 🎂 ☕ ⭐ ✅ 🌸".split(" ")){
                Button b=new Button(icon);
                b.getStyleClass().addAll("quiet","emoji-choice");
                b.setAccessibleText("Chèn "+icon);
                b.setOnAction(e->{
                    messageInputField.replaceSelection(icon);
                    Ui.show(emojis,false);
                    messageInputField.requestFocus();
                });
                emojis.getChildren().add(b);
            }
            emojis.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ESCAPE){
                Ui.show(emojis,false);messageInputField.requestFocus();
            }});
        }
        Ui.show(emojis,!emojis.isVisible());
        if(emojis.isVisible())emojis.getChildren().getFirst().requestFocus();
    }
    private void sentNotice(Message m){
        String action=ChatFeedback.action(m);
        if(!action.isEmpty())SceneManager.showToast("sent:"+m.getId(),"Bạn "+action,false);
    }

    private Conversation currentConversation;
    @FXML private VBox actions,banner;
    @FXML private Label typingLabel;
    private com.dituvippro.model.ChatState state;
    private final List<ClientEventDispatcher.Subscription> extras=new ArrayList<>();
    private final javafx.animation.PauseTransition typingOff=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(2.2));
    private long lastTyping;
    private boolean active(int id){return currentConversation!=null && currentConversation.getId()==id;}
    @FXML private void joinLink(){joinLink("");}
    private void joinLink(String link){
        ChatTools.join(link,id->loadConversations(list->{
            var c=ChatTargetResolver.findById(id,list);
            if(c!=null)selectConversation(c);
        }));
    }
    private void refreshInfo(){
        var c=currentConversation;
        if(c==null || c.getId()<=0)return;
        ChatTools.request(new Query("info",c.getId()),p->{
            if(!active(c.getId()))return;
            state=p.getDataAs(com.dituvippro.model.ChatState.class);
            ChatTools.render(currentConversation,state,actions,banner,this::onShowGroupMembers,this::refreshInfo);
            callVideoBtn.setDisable(state.blocked());callAudioBtn.setDisable(state.blocked());
            messageInputField.setDisable(state.blocked());
        });
    }
    private void bindExtras(){
        var events=ClientEventDispatcher.getInstance();
        typingOff.setOnFinished(e->Ui.show(typingLabel,false));
        messageInputField.setOnKeyTyped(e->{
            if(currentConversation==null || currentConversation.getId()<=0 || System.currentTimeMillis()-lastTyping<1050)return;
            lastTyping=System.currentTimeMillis();
            var p=SocialClient.message(PacketType.CHAT_TYPING,currentConversation.getId());
            Thread.startVirtualThread(()->{try{NetworkClient.getInstance().sendPacket(p);}catch(Exception ignored){}});
        });
        extras.add(events.addListener(PacketType.CHAT_TYPING,p->{
            var q=p.getDataAs(Query.class);
            if(active(q.id())){typingLabel.setText("   "+q.text()+" đang nhập…");Ui.show(typingLabel,true);typingOff.playFromStart();}
        }));
        extras.add(events.addListener(PacketType.MESSAGE_DELIVERED,p->{
            var q=p.getDataAs(Query.class);
            if(active(q.id()))for(var node:messagesContainer.getChildren())
                if(node instanceof MessageBubble b && b.getUserData() instanceof Message m && (m.getId()==q.before() || ("sync".equals(q.mode()) && m.getId()<q.before())))b.markDelivered();
        }));
        extras.add(events.addListener(PacketType.MESSAGE_CHANGED,p->{
            var m=p.getDataAs(Message.class);
            if(!active(m.getConversationId())){loadConversations();return;}
            if(history.containsKey(m.getId())){
                double pos=messagesScrollPane.getVvalue();
                history.put(m.getId(),m);
                for(var prev:history.values())if(m.pinned && prev.getId()!=m.getId())prev.pinned=false;
                renderHistory();Platform.runLater(()->messagesScrollPane.setVvalue(pos));
            }
            loadConversations();refreshInfo();
        }));
        extras.add(events.addListener(PacketType.CHAT_SETTINGS,p->refreshInfo()));
        for(var type:List.of(PacketType.USER_ONLINE,PacketType.USER_OFFLINE))
            extras.add(events.addListener(type,p->{
                int user=Integer.parseInt(p.getMessage());
                for(var c:cached)if(!c.isGroup() && c.getOtherUserId()==user)c.setOtherOnline(type==PacketType.USER_ONLINE);
                renderList();
                if(currentConversation!=null && !currentConversation.isGroup() && currentConversation.getOtherUserId()==user){
                    currentConversation.setOtherOnline(type==PacketType.USER_ONLINE);
                    updateActiveConversationHeader(currentConversation);
                }
            }));
    }
    private ClientEventDispatcher.Subscription newMessageSubscription;
    private ClientEventDispatcher.Subscription messageSeenSubscription;
    private ClientEventDispatcher.Subscription conversationUpdatedSubscription;
    private ClientEventDispatcher.Subscription groupMemberRemovedSubscription;
    private Runnable onUnreadChanged;
    private OutgoingCallHandler onOutgoingCall;
    private GroupOutgoingCallHandler onOutgoingGroupCall;
    private VoiceRecorder voiceRecorder;
    private Conversation voiceTargetConversation;

    @FunctionalInterface
    public interface OutgoingCallHandler {
        void open(int callId, int otherUserId, String otherName, String otherAvatar,boolean video);
    }

    @FunctionalInterface
    public interface GroupOutgoingCallHandler {
        void open(GroupCallSession session);
    }

    public void setOnUnreadChanged(Runnable onUnreadChanged) {
        this.onUnreadChanged = onUnreadChanged;
    }

    public void setOnOutgoingCall(OutgoingCallHandler onOutgoingCall) {
        this.onOutgoingCall = onOutgoingCall;
    }

    public void setOnOutgoingGroupCall(GroupOutgoingCallHandler onOutgoingGroupCall) {
        this.onOutgoingGroupCall = onOutgoingGroupCall;
    }

    @FXML
    public void initialize() {
        bindExtras();
        findMessage.textProperty().addListener((o,a,b)->filterMessages());
        inbox.getParent().layoutBoundsProperty().addListener((o,a,b)->layoutChat());
        searchConvField.textProperty().addListener((o,a,b)->renderList());
        messageInputField.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,e->{
            if(e.getCode()==javafx.scene.input.KeyCode.ENTER){
                e.consume();
                if(e.isShiftDown())messageInputField.replaceSelection("\n");else onSendMessage();
            }
            if(e.getCode()==javafx.scene.input.KeyCode.ESCAPE){
                if(voiceRecorder!=null)cancelRecording();
                else if(emojis.isVisible())Ui.show(emojis,false);
                else searchConvField.requestFocus();
            }
        });
        showEmptyChat();
        loadConversations();

        // Lắng nghe tin nhắn mới realtime
        newMessageSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.NEW_MESSAGE, packet -> {
            if (packet == null || packet.getData() == null) return;
            Message msg = packet.getDataAs(Message.class);
            if (msg != null) {
                if (currentConversation != null && msg.getConversationId() == currentConversation.getId()) {
                    boolean bottom=messagesScrollPane.getVvalue()>=0.92 || messagesContainer.getHeight()<=messagesScrollPane.getViewportBounds().getHeight();
                    Ui.show(typingLabel,false);append(msg);
                    if(bottom) scrollToBottom();
                    markSeen(currentConversation.getId());
                }
                loadConversations();
            }
        });

        // Lắng nghe trạng thái đã xem (Seen)
        messageSeenSubscription = ClientEventDispatcher.getInstance().addListener(PacketType.MESSAGE_SEEN, packet -> {
            int convId = Integer.parseInt(packet.getMessage());
            if (currentConversation != null && currentConversation.getId() == convId) {
                for(var node:messagesContainer.getChildren())
                    if(node instanceof MessageBubble bubble)bubble.markSeen();
            }
        });
        
        conversationUpdatedSubscription = ClientEventDispatcher.getInstance().addListener(
                PacketType.CONVERSATION_UPDATED, packet -> refreshConversationsAndActive());
        groupMemberRemovedSubscription = ClientEventDispatcher.getInstance().addListener(
                PacketType.GROUP_MEMBER_REMOVED, this::handleGroupMemberRemoved);
    }

    public void loadConversations() {
        loadConversations(null);
    }

    private void loadConversations(Consumer<Conversation[]> afterLoad) {
        Packet req = new Packet(PacketType.GET_CONVERSATIONS);
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    Conversation[] convs = res.getDataAs(Conversation[].class);
                    cached=convs==null?new Conversation[0]:convs;
                    renderList();
                    if (afterLoad != null) afterLoad.accept(convs != null ? convs : new Conversation[0]);
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể tải danh sách trò chuyện: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    public void openChatWithUser(User user) {
        loadConversations(conversations ->
                selectConversation(ChatTargetResolver.resolve(user, conversations)));
    }

    public void selectConversation(Conversation conv) {
        cancelRecording();Ui.show(emojis,false);
        if(currentConversation!=null)drafts.put(draftKey(currentConversation),messageInputField.getText());
        this.currentConversation = conv;
        state=null;actions.getChildren().clear();Ui.show(banner,false);Ui.show(typingLabel,false);
        messageInputField.setDisable(false);callAudioBtn.setDisable(false);callVideoBtn.setDisable(false);
        refreshInfo();
        messageInputField.setText(drafts.getOrDefault(draftKey(conv),""));
        Ui.show(older,false);Ui.show(details,false);findMessage.clear();
        history.clear();renderHistory();layoutChat();
        chatEmptyArea.setVisible(false);
        chatEmptyArea.setManaged(false);
        chatActiveArea.setVisible(true);
        chatActiveArea.setManaged(true);

        updateActiveConversationHeader(conv);

        if (conv.getId() > 0) {
            loadMessages(conv.getId(), true);
        } else {
            messagesContainer.getChildren().clear();
        }
        loadConversations();
    }

    private void updateActiveConversationHeader(Conversation conv) {
        activeAvatar.setUser(conv.isGroup()?-conv.getId():conv.getOtherUserId(), conv.getDisplayName(), conv.getDisplayAvatar(), conv.isOtherOnline());
        activeNameLabel.setText(conv.getDisplayName());
        activeStatusLabel.setText(conv.getDisplayStatus().replace("● ",""));
        activeStatusLabel.getStyleClass().add("meta");
        
        Ui.show(callVideoBtn,true);
        callAudioBtn.setVisible(true);
        callAudioBtn.setManaged(true);
        callAudioBtn.setAccessibleText(conv.isGroup()?"Gọi nhóm":"Gọi thoại");
        
        // Hiện nút thêm thành viên nếu là nhóm chat
        addMemberBtn.setVisible(conv.isGroup());
        addMemberBtn.setManaged(conv.isGroup());
        membersBtn.setVisible(conv.isGroup());
        membersBtn.setManaged(conv.isGroup());
    }

    @FXML
    public void onShowGroupMembers() {
        if (currentConversation == null || !currentConversation.isGroup()) return;
        int conversationId = currentConversation.getId();
        Packet request = new Packet(PacketType.GET_GROUP_MEMBERS);
        request.setMessage(String.valueOf(conversationId));
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (!response.isSuccess()) {
                SceneManager.showToast(response.getMessage(), true);
                return;
            }
            GroupMember[] members = response.getDataAs(GroupMember[].class);
            showGroupMembersDialog(conversationId, members == null ? List.of() : List.of(members));
        })).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast(
                    "Không thể tải thành viên nhóm: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    private void showGroupMembersDialog(int conversationId, List<GroupMember> members) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Thành viên nhóm");
        dialog.setHeaderText(currentConversation == null ? "Danh sách thành viên" : currentConversation.getDisplayName());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox rows = new VBox(8);
        int currentUserId = ClientSession.getInstance().getCurrentUser().getId();
        var actor=members.stream().filter(m->m.getUserId()==currentUserId).findFirst().orElseThrow();
        boolean owner="OWNER".equals(actor.getRole());
        var search=new TextField();search.setPromptText("Tìm thành viên");
        var settings=new javafx.scene.layout.FlowPane(8,8);
        settings.setPrefWrapLength(488);
        dialog.getDialogPane().setPrefWidth(540);
        dialog.initOwner(SceneManager.getPrimaryStage());
        if(!owner && !"ADMIN".equals(actor.getRole()))settings.getChildren().add(Ui.label("Chỉ chủ nhóm và quản trị viên được đổi tên, ảnh nhóm.","meta"));
        if(owner || "ADMIN".equals(actor.getRole())){
            settings.getChildren().add(Ui.button("edit-2","Đổi tên",()->{
                var ask=new TextInputDialog(currentConversation.getDisplayName());ask.setHeaderText("Tên nhóm mới");
                ask.showAndWait().ifPresent(name->manage(dialog,new Query("rename",conversationId,name,0)));
            }));
            settings.getChildren().add(Ui.button("image","Đổi ảnh",()->{
                var chooser=new FileChooser();chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Ảnh","*.png","*.jpg","*.jpeg"));
                var file=chooser.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
                if(file==null)return;
                if(file.length()>5*1024*1024){SceneManager.showToast("Ảnh vượt quá 5 MB.",true);return;}
                Thread.startVirtualThread(()->{
                    try{
                        String data=java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(file.toPath()));
                        Platform.runLater(()->manage(dialog,new Query("avatar",conversationId,data,file.getName().toLowerCase().endsWith(".png")?1:0)));
                    }catch(Exception ex){SceneManager.showToast("Không đọc được ảnh.",true);}
                });
            }));
        }
        settings.getChildren().add(Ui.button(owner?"trash-2":"log-out",owner?"Xóa nhóm":"Rời nhóm",()->{
            if(new Alert(Alert.AlertType.CONFIRMATION,owner?"Xóa nhóm và lịch sử trò chuyện của mọi thành viên?":"Rời nhóm này?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)
                manage(dialog,new Query(owner?"delete":"leave",conversationId));
        }));
        for (GroupMember member : members) {
            AvatarView avatar = new AvatarView();
            avatar.setUser(member.getUserId(), member.getFullName(), member.getAvatarPath(), member.isOnline());
            Label name = new Label(member.getFullName() + ("OWNER".equalsIgnoreCase(member.getRole()) ? " · Chủ nhóm" : "ADMIN".equals(member.getRole())?" · Quản trị viên":""));
            name.getStyleClass().add("strong");
            Label username = new Label("@" + member.getUsername());
            username.getStyleClass().add("meta");
            VBox identity = new VBox(2, name, username);
            HBox.setHgrow(identity, Priority.ALWAYS);
            HBox row = new HBox(10, avatar, identity);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            row.getStyleClass().add("flat");

            if (GroupMemberActions.canKick(currentUserId, members, member.getUserId())) {
                Button kick = new Button("Mời ra");
                kick.getStyleClass().add("danger");
                kick.setOnAction(event -> confirmAndRemoveMember(dialog, conversationId, member));
                row.getChildren().add(kick);
            }
            if(owner && member.getUserId()!=currentUserId){
                boolean admin="ADMIN".equals(member.getRole());
                MenuItem role=new MenuItem(admin?"Gỡ quản trị viên":"Đặt làm quản trị viên");
                role.setOnAction(e->manage(dialog,new Query(admin?"member":"admin",conversationId,"",member.getUserId())));
                MenuItem transfer=new MenuItem("Chuyển quyền chủ nhóm");
                transfer.setOnAction(e->{
                    if(new Alert(Alert.AlertType.CONFIRMATION,"Chuyển quyền cho "+member.getFullName()+"?").showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)
                        manage(dialog,new Query("owner",conversationId,"",member.getUserId()));
                });
                row.getChildren().add(new MenuButton("",Ui.icon("more-horizontal"),role,transfer));
            }
            search.textProperty().addListener((o,a,b)->Ui.show(row,(member.getFullName()+" "+member.getUsername()).toLowerCase().contains(b.toLowerCase())));
            rows.getChildren().add(row);
        }
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(Math.min(330, Math.max(120, members.size() * 70)));
        dialog.getDialogPane().setContent(new VBox(12,settings,search,scroll));
        dialog.showAndWait();
    }

    private void manage(Dialog<?> dialog,Query q){
        SocialClient.run(dialog.getDialogPane(),Packet.createRequest(PacketType.GROUP_MANAGE,q),r->{
            dialog.close();
            SceneManager.showToast("Bạn "+ChatFeedback.groupAction(q.mode())+".",false);
            if(q.mode().equals("leave") || q.mode().equals("delete"))goBack();
            refreshConversationsAndActive();
        },message->{dialog.close();SceneManager.showToast(message,true);});
    }

    private void confirmAndRemoveMember(Dialog<ButtonType> ownerDialog, int conversationId,
                                        GroupMember member) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Mời " + member.getFullName() + " ra khỏi nhóm? Liên kết mời cũ sẽ hết hiệu lực.", ButtonType.YES, ButtonType.CANCEL);
        confirm.setHeaderText("Xác nhận mời thành viên ra khỏi nhóm");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.YES) return;

        Request.RemoveGroupMemberRequest payload =
                new Request.RemoveGroupMemberRequest(conversationId, member.getUserId());
        NetworkClient.getInstance().sendRequestAsync(
                Packet.createRequest(PacketType.REMOVE_GROUP_MEMBER, payload))
                .thenAccept(response -> Platform.runLater(() -> {
                    if (response.isSuccess()) {
                        ownerDialog.close();
                        SceneManager.showToast("Đã mời " + member.getFullName() + " ra khỏi nhóm.", false);
                        refreshConversationsAndActive();
                    } else {
                        SceneManager.showToast(response.getMessage(), true);
                    }
                })).exceptionally(ex -> {
                    Platform.runLater(() -> SceneManager.showToast(
                            "Không thể mời thành viên ra khỏi nhóm: " + AsyncErrors.message(ex), true));
                    return null;
                });
    }

    private void handleGroupMemberRemoved(Packet packet) {
        GroupMemberRemovedEvent removed = packet.getDataAs(GroupMemberRemovedEvent.class);
        if (removed == null) return;
        int currentUserId = ClientSession.getInstance().getCurrentUser().getId();
        if (removed.getRemovedUserId() == currentUserId) {
            if (currentConversation != null
                    && currentConversation.getId() == removed.getConversationId()) {
                currentConversation = null;
                messagesContainer.getChildren().clear();
                showEmptyChat();
            }
            loadConversations();
            SceneManager.showToast("Bạn đã được mời ra khỏi nhóm.", true);
        } else if (currentConversation != null
                && currentConversation.getId() == removed.getConversationId()) {
            refreshConversationsAndActive();
        } else {
            loadConversations();
        }
    }

    private void refreshConversationsAndActive() {
        if (currentConversation == null || currentConversation.getId() <= 0) {
            loadConversations();
            return;
        }
        int activeConversationId = currentConversation.getId();
        loadConversations(conversations -> {
            Conversation refreshed = ChatTargetResolver.findById(activeConversationId, conversations);
            if(refreshed==null && activeConversationId>0 && currentConversation!=null && currentConversation.getId()==activeConversationId){
                goBack();return;
            }
            if (refreshed != null && currentConversation != null
                    && currentConversation.getId() == activeConversationId) {
                currentConversation = refreshed;detailsName.setText(refreshed.getDisplayName());
                updateActiveConversationHeader(refreshed);refreshInfo();
            }
        });
    }

    private void loadMessages(int convId, boolean notifySeen) {
        Packet req = new Packet(PacketType.GET_MESSAGES);
        req.setMessage(String.valueOf(convId));

        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    if(currentConversation==null || currentConversation.getId()!=convId)return;
                    Message[] msgs = res.getDataAs(Message[].class);
                    if(notifySeen)Ui.show(older,msgs.length==50);
                    for(var m:msgs)history.put(m.getId(),m);
                    renderHistory();
                    if(notifySeen || messagesScrollPane.getVvalue()>0.92)scrollToBottom();
                    if (notifySeen) markSeen(convId);
                    if (onUnreadChanged != null) onUnreadChanged.run();
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể tải tin nhắn: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    @FXML
    public void onSendMessage() {
        if (currentConversation == null) return;
        if (!ClientSession.getInstance().isLoggedIn() || !NetworkClient.getInstance().isConnected()) return;
        String text = messageInputField.getText().trim();
        if (text.isEmpty()) return;

        if(sendBtn.isDisabled())return;
        Ui.show(emojis,false);
        sendBtn.setDisable(true);

        Request.SendMessageRequest reqData = new Request.SendMessageRequest();
        reqData.setConversationId(currentConversation.getId());
        reqData.setReceiverId(receiverIdForCurrentConversation());
        reqData.setType("TEXT");
        reqData.setContent(text);

        Packet packet = Packet.createRequest(PacketType.SEND_MESSAGE, reqData);
        Conversation targetConversation = currentConversation;
        NetworkClient.getInstance().sendRequestAsync(packet).thenAccept(res -> {
            Platform.runLater(() -> {
                sendBtn.setDisable(false);
                if (res.isSuccess()) {
                    if(currentConversation==targetConversation && messageInputField.getText().strip().equals(text))messageInputField.clear();
                    Message saved = res.getDataAs(Message.class); sentNotice(saved);
                    adoptConversationId(targetConversation, saved);
                    if (currentConversation!=null && currentConversation.getId()==saved.getConversationId()) {
                        append(saved);
                        scrollToBottom();
                    }
                    loadConversations();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(()->sendBtn.setDisable(false));
            Platform.runLater(() -> SceneManager.showToast("Không thể gửi tin nhắn: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    @FXML
    public void onAddGroupMember() {
        if (currentConversation == null || !currentConversation.isGroup()) return;
        
        Packet request = new Packet(PacketType.GET_FRIENDS);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (!response.isSuccess()) { 
                SceneManager.showToast(response.getMessage(), true); 
                return; 
            }
            User[] friends = response.getDataAs(User[].class);
            if (friends == null || friends.length == 0) {
                SceneManager.showToast("Bạn không có bạn bè nào để thêm vào nhóm.", true);
                return;
            }
            showAddMemberDialog(friends);
        })).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể tải danh sách bạn bè: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    private void showAddMemberDialog(User[] friends) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Thêm thành viên vào nhóm");
        dialog.setHeaderText("Chọn bạn bè muốn thêm vào nhóm chat này");
        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        VBox content = new VBox(10);
        VBox choices = new VBox(6);
        List<CheckBox> checkBoxes = new ArrayList<>();
        
        for (User friend : friends) {
            CheckBox checkBox = new CheckBox(friend.getFullName() + " (@" + friend.getUsername() + ")");
            checkBox.setUserData(friend);
            checkBoxes.add(checkBox);
            choices.getChildren().add(checkBox);
        }
        
        content.getChildren().addAll(new Label("Danh sách bạn bè:"), choices);
        pane.setContent(content);
        
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) return;
        
        boolean hasSelection = false;
        for (CheckBox box : checkBoxes) {
            if (box.isSelected()) {
                hasSelection = true;
                User targetUser = (User) box.getUserData();
                JsonObject payload = new JsonObject();
                payload.addProperty("conversationId", currentConversation.getId());
                payload.addProperty("userId", targetUser.getId());
                
                Packet req = Packet.createRequest(PacketType.ADD_GROUP_MEMBER, payload);
                NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> Platform.runLater(() -> {
                    if (res.isSuccess()) {
                        SceneManager.showToast("Đã thêm thành viên thành công!", false);
                        refreshConversationsAndActive();
                    } else {
                        SceneManager.showToast(res.getMessage(), true);
                    }
                })).exceptionally(ex -> {
                    Platform.runLater(() -> SceneManager.showToast("Lỗi thêm thành viên: " + AsyncErrors.message(ex), true));
                    return null;
                });
            }
        }
        if (!hasSelection) {
            SceneManager.showToast("Hãy chọn ít nhất một người bạn.", true);
        }
    }

    @FXML
    public void onAttachImage() {
        if (currentConversation == null) return;

        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn hình ảnh gửi qua TCP");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Ảnh (*.png, *.jpg, *.jpeg)", "*.png", "*.jpg", "*.jpeg"));
        File file = fc.showOpenDialog(SceneManager.getPrimaryStage());

        if (file != null) {
            preview(file,"IMAGE");
        }
    }

    @FXML
    public void onAttachFile() {
        if (currentConversation == null) return;

        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn tệp tin đính kèm gửi qua TCP");
        File file = fc.showOpenDialog(SceneManager.getPrimaryStage());

        if (file != null) {
            preview(file,"FILE");
        }
    }

    @FXML
    public void onSendVoice() {
        if(currentConversation==null || voiceBtn.isDisabled())return;
        if(voiceRecorder!=null){finishVoiceRecording();return;}
        MessageBubble.pauseActiveVoice();
        var recorder=new VoiceRecorder();
        voiceRecorder=recorder;
        voiceTargetConversation=currentConversation;
        voiceBtn.setDisable(true);
        Ui.show(emojis,false);
        Thread.startVirtualThread(()->{
            try {
                recorder.start(()->Platform.runLater(()->{
                    if(voiceRecorder==recorder)finishVoiceRecording();
                }));
                Platform.runLater(()->{
                    if(voiceRecorder!=recorder){Thread.startVirtualThread(recorder::close);return;}
                    voiceBtn.setDisable(false);
                    voiceBtn.setGraphic(Ui.icon("square"));
                    voiceBtn.getStyleClass().setAll("button","danger");
                    voiceBtn.setAccessibleText("Dừng và gửi ghi âm");
                    voiceBtn.getTooltip().setText("Dừng và gửi");
                    Ui.show(recordingBar,true);
                    long start=System.nanoTime();
                    recordingTime.setText("Đang ghi âm  0:00");
                    recordingTimer.getKeyFrames().setAll(new javafx.animation.KeyFrame(javafx.util.Duration.millis(250),event->{
                        long sec=(System.nanoTime()-start)/1_000_000_000L;
                        recordingTime.setText(String.format("Đang ghi âm  %d:%02d",sec/60,sec%60));
                    }));
                    recordingTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
                    recordingTimer.playFromStart();
                });
            }catch(Exception ex){
                recorder.close();
                Platform.runLater(()->{
                    if(voiceRecorder!=recorder)return;
                    resetRecording();
                    SceneManager.showToast("Không mở được micro. "+AsyncErrors.message(ex),true);
                });
            }
        });
    }

    private void resetRecording(){
        voiceRecorder=null;
        voiceTargetConversation=null;
        recordingTimer.stop();
        Ui.show(recordingBar,false);
        voiceBtn.setDisable(false);
        voiceBtn.setGraphic(Ui.icon("mic"));
        voiceBtn.getStyleClass().setAll("button","quiet");
        voiceBtn.setAccessibleText("Ghi âm");
        voiceBtn.getTooltip().setText("Ghi âm");
    }

    void prepareForCall(){
        MessageBubble.pauseActiveVoice();
        cancelRecording();
    }
    @FXML private void cancelRecording(){
        var recorder=voiceRecorder;
        if(recorder==null)return;
        resetRecording();
        Thread.startVirtualThread(recorder::close);
        SceneManager.showToast("Đã hủy ghi âm.",false);
    }

    private void finishVoiceRecording(){
        VoiceRecorder recorder=voiceRecorder;
        if(recorder==null)return;
        Conversation target=voiceTargetConversation;
        resetRecording();
        voiceBtn.setDisable(true);
        Thread.startVirtualThread(()->{
            try{
                var recording=recorder.stop();
                FileUtils.validateAttachment("VOICE",recording.wavBytes().length);
                Platform.runLater(()->{
                    voiceBtn.setDisable(false);
                    sendRecording(target,recording);
                });
            }catch(Exception ex){
                recorder.close();
                Platform.runLater(()->{
                    voiceBtn.setDisable(false);
                    SceneManager.showToast(AsyncErrors.message(ex),true);
                });
            }
        });
    }

    private void sendRecording(Conversation targetConversation,VoiceRecorder.Recording recording){
        Request.SendMessageRequest reqData = ChatMessageRequests.voice(
                targetConversation.getId(), targetConversation.isGroup() ? 0 : targetConversation.getOtherUserId(),
                recording.wavBytes(), recording.durationMillis());
        Packet packet = Packet.createRequest(PacketType.SEND_MESSAGE, reqData);
        NetworkClient.getInstance().sendRequestAsync(packet).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    Message saved = res.getDataAs(Message.class); sentNotice(saved);
                    adoptConversationId(targetConversation, saved);
                    if (currentConversation!=null && currentConversation.getId()==saved.getConversationId()) {
                        append(saved);
                        scrollToBottom();
                    }
                    loadConversations();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể gửi tin nhắn thoại: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    @FXML
    public void onInitiateCall(){initiate(false);}
    @FXML private void onVideoCall(){initiate(true);}
    private void initiate(boolean video) {
        if (currentConversation == null) return;
        if(voiceRecorder!=null || voiceBtn.isDisabled()){
            SceneManager.showToast("Gửi hoặc hủy ghi âm trước khi gọi.",true);return;
        }
        MessageBubble.pauseActiveVoice();
        Conversation targetConversation = currentConversation;

        if (targetConversation.isGroup()) {
            Request.GroupCallSignalRequest groupRequest =
                    new Request.GroupCallSignalRequest(0, targetConversation.getId());
            groupRequest.video=video;
            NetworkClient.getInstance().sendRequestAsync(
                    Packet.createRequest(PacketType.GROUP_CALL_START, groupRequest))
                    .thenAccept(response -> Platform.runLater(() -> {
                        if (response.isSuccess()) {
                            GroupCallSession session = response.getDataAs(GroupCallSession.class);
                            if (session != null && onOutgoingGroupCall != null) {
                                onOutgoingGroupCall.open(session);
                            }
                        } else {
                            SceneManager.showToast(response.getMessage(), true);
                        }
                    })).exceptionally(ex -> {
                        Platform.runLater(() -> SceneManager.showToast(
                                "Không thể thực hiện cuộc gọi nhóm: " + AsyncErrors.message(ex), true));
                        return null;
                    });
            return;
        }

        Request.CallSignalRequest reqData = new Request.CallSignalRequest();
        reqData.setReceiverId(targetConversation.getOtherUserId());
        reqData.setCallType(video?"VIDEO":"AUDIO");
        reqData.setSignal("OFFER");

        Packet packet = Packet.createRequest(PacketType.CALL_REQUEST, reqData);
        NetworkClient.getInstance().sendRequestAsync(packet).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    int callId = res.getData().getAsInt();
                    if (onOutgoingCall != null) {
                        onOutgoingCall.open(callId, targetConversation.getOtherUserId(),
                                targetConversation.getOtherFullName(), targetConversation.getOtherAvatar(),video);
                    }
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể thực hiện cuộc gọi: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    private void preview(File file,String type){
        try{FileUtils.validateAttachment(type,file.length());}catch(Exception e){SceneManager.showToast(e.getMessage(),true);return;}
        var box=new VBox(12,new Label(file.getName()+"  ·  "+file.length()/1024+" KB"));
        if(type.equals("IMAGE"))box.getChildren().add(new javafx.scene.image.ImageView(new javafx.scene.image.Image(file.toURI().toString(),340,260,true,true,true)));
        var target=currentConversation;
        var dialog=Ui.dialog("Gửi cho "+target.getDisplayName(),box);
        var send=Ui.button("send","Gửi",()->{dialog.close();sendFileMessage(file,type,target);});
        send.getStyleClass().setAll("button","primary");box.getChildren().add(send);dialog.show();
    }
    private void sendFileMessage(File file, String type,Conversation targetConversation) {
        new Thread(() -> {
            try {
                FileUtils.validateAttachment(type, file.length());
                byte[] bytes = Files.readAllBytes(file.toPath());
                String b64 = Base64.getEncoder().encodeToString(bytes);

                Request.SendMessageRequest reqData = new Request.SendMessageRequest();
                reqData.setConversationId(targetConversation.getId());
                reqData.setReceiverId(targetConversation.isGroup() ? 0 : targetConversation.getOtherUserId());
                reqData.setType(type);
                reqData.setFileName(file.getName());
                reqData.setFileSize(file.length());
                reqData.setFileData(b64);
                reqData.setContent(type.equals("IMAGE") ? "Đã gửi 1 hình ảnh" : "Đã gửi tệp: " + file.getName());

                Packet packet = Packet.createRequest(PacketType.SEND_MESSAGE, reqData);
                NetworkClient.getInstance().sendRequestAsync(packet).thenAccept(res -> {
                    Platform.runLater(() -> {
                        if (res.isSuccess()) {
                            Message saved = res.getDataAs(Message.class); sentNotice(saved);
                            adoptConversationId(targetConversation, saved);
                            if (currentConversation!=null && currentConversation.getId()==saved.getConversationId()) {
                                append(saved);
                                scrollToBottom();
                            }
                            loadConversations();
                        } else {
                            SceneManager.showToast(res.getMessage(), true);
                        }
                    });
                }).exceptionally(ex -> {
                    Platform.runLater(() -> SceneManager.showToast("Không thể gửi tệp: " + AsyncErrors.message(ex), true));
                    return null;
                });
            } catch (Exception e) {
                Platform.runLater(() -> SceneManager.showToast("Lỗi gửi tệp: " + e.getMessage(), true));
            }
        }).start();
    }

    @FXML
    public void onCreateGroup() {
        Packet request = new Packet(PacketType.GET_FRIENDS);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (!response.isSuccess()) { SceneManager.showToast(response.getMessage(), true); return; }
            User[] friends = response.getDataAs(User[].class);
            if (friends == null || friends.length == 0) {
                SceneManager.showToast("Bạn cần có ít nhất một người bạn để tạo nhóm.", true);
                return;
            }
            showCreateGroupDialog(friends);
        })).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể tải bạn bè: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    private void showCreateGroupDialog(User[] friends) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Tạo nhóm chat");
        dialog.setHeaderText("Đặt tên và chọn thành viên");
        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        VBox content = new VBox(10);
        TextField name = new TextField();
        name.setPromptText("Tên nhóm (2–60 ký tự)");
        VBox choices = new VBox(6);
        List<CheckBox> checkBoxes = new ArrayList<>();
        for (User friend : friends) {
            CheckBox checkBox = new CheckBox(friend.getFullName() + " (@" + friend.getUsername() + ")");
            checkBox.setUserData(friend);
            checkBoxes.add(checkBox);
            choices.getChildren().add(checkBox);
        }
        var find=new TextField();find.setPromptText("Tìm bạn bè");
        find.textProperty().addListener((o,a,b)->checkBoxes.forEach(cb->Ui.show(cb,cb.getText().toLowerCase().contains(b.toLowerCase()))));
        var people=new ScrollPane(choices);people.setPrefViewportHeight(216);
        var selected=new Label("Chưa chọn thành viên");selected.setWrapText(true);
        Runnable validate=()->{
            var names=checkBoxes.stream().filter(CheckBox::isSelected).map(c->((User)c.getUserData()).getFullName()).toList();
            selected.setText(names.isEmpty()?"Chưa chọn thành viên":String.join(", ",names));
            pane.lookupButton(ButtonType.OK).setDisable(names.isEmpty() || name.getText().strip().length()<2 || name.getText().length()>60);
        };
        name.textProperty().addListener((o,a,b)->validate.run());
        checkBoxes.forEach(cb->cb.selectedProperty().addListener((o,a,b)->validate.run()));
        validate.run();
        content.getChildren().addAll(name,find,people,selected);
        pane.setContent(content);
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) return;
        List<Integer> memberIds = checkBoxes.stream().filter(CheckBox::isSelected)
                .map(box -> ((User) box.getUserData()).getId()).toList();
        Request.GroupConversationRequest payload = new Request.GroupConversationRequest(name.getText(), memberIds);
        Packet request = Packet.createRequest(PacketType.CREATE_GROUP_CONVERSATION, payload);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (response.isSuccess()) {
                Conversation group = response.getDataAs(Conversation.class);
                loadConversations(conversations -> selectConversation(group));
                SceneManager.showToast("Đã tạo nhóm " + group.getDisplayName() + ".", false);
            } else SceneManager.showToast(response.getMessage(), true);
        })).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể tạo nhóm: " + AsyncErrors.message(ex), true));
            return null;
        });
    }

    private int receiverIdForCurrentConversation() {
        return currentConversation != null && !currentConversation.isGroup()
                ? currentConversation.getOtherUserId() : 0;
    }

    private void markSeen(int convId) {
        Packet req = new Packet(PacketType.MESSAGE_SEEN);
        req.setMessage(String.valueOf(convId));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(response -> {
            if (response.isSuccess() && onUnreadChanged != null) {
                Platform.runLater(onUnreadChanged);
            }
        }).exceptionally(ex -> null);
    }

    private void adoptConversationId(Conversation targetConversation, Message saved) {
        if (targetConversation != null && saved != null && targetConversation.getId() <= 0
                && saved.getConversationId() > 0) {
            targetConversation.setId(saved.getConversationId());refreshInfo();
        }
    }

    @Override
    public void dispose() {
        typingOff.stop(); extras.forEach(ClientEventDispatcher.Subscription::close);
        if (newMessageSubscription != null) newMessageSubscription.close();
        if (messageSeenSubscription != null) messageSeenSubscription.close();
        if (conversationUpdatedSubscription != null) conversationUpdatedSubscription.close();
        if (groupMemberRemovedSubscription != null) groupMemberRemovedSubscription.close();
        cancelRecording();
    }

    private void showEmptyChat() {
        cancelRecording();Ui.show(emojis,false);
        Ui.show(details,false);layoutChat();
        chatActiveArea.setVisible(false);
        chatActiveArea.setManaged(false);
        chatEmptyArea.setVisible(true);
        chatEmptyArea.setManaged(true);
    }

    private void scrollToBottom() {
        Platform.runLater(() -> {
            messagesScrollPane.layout();
            messagesScrollPane.setVvalue(1.0);
        });
    }
}
