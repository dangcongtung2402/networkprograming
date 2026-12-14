package com.dituvippro.server;
import com.dituvippro.database.ChatExtras;

import com.dituvippro.model.*;
import com.dituvippro.model.Social.*;
import com.dituvippro.database.SocialDAO;
import com.dituvippro.database.PostDAO;
import com.dituvippro.database.SessionDAO;
import com.dituvippro.protocol.*;
import com.dituvippro.service.*;
import com.dituvippro.util.FileUtils;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Xử lý giao tiếp TCP Socket 2 chiều với một Client cụ thể trên luồng riêng biệt.
 * Bảo đảm Server luôn xác thực `authenticatedUserId` và không tin tưởng dữ liệu client tự nhận.
 */
public class ClientHandler implements Runnable {

    private static final GroupCallRegistry GROUP_CALLS = GroupCallRegistry.getInstance();
    private static final GroupCallPacketRouter GROUP_CALL_ROUTER = new GroupCallPacketRouter();

    private final Socket socket;
    private final ServerManager serverManager;
    private final Gson gson = new Gson();

    private BufferedReader reader;
    private BufferedWriter writer;
    private volatile boolean isRunning = true;
    private volatile boolean cleanedUp;
    private int authenticatedUserId = -1;

    // Services
    private final AuthService authService = new AuthService();
    private final UserService userService = new UserService();
    private final FriendService friendService = new FriendService();
    private final PostService postService = new PostService();
    private final ChatService chatService = new ChatService();
    private final NotificationService notificationService = new NotificationService();
    private final FileService fileService = new FileService();
    private final CallService callService = new CallService();

    public ClientHandler(Socket socket, ServerManager serverManager) {
        this.socket = socket;
        this.serverManager = serverManager;
    }

    @Override
    public void run() {
        String clientIp = socket.getInetAddress().getHostAddress();
        int clientPort = socket.getPort();
        System.out.println("[ClientHandler] Client mới kết nối từ IP: " + clientIp + ":" + clientPort);

        try {
            if(socket instanceof javax.net.ssl.SSLSocket tls){
                tls.setSoTimeout(8000);
                tls.startHandshake();
                tls.setSoTimeout(0);
            }
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"));

            String line;
            while (isRunning && (line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                handleRawJsonPacket(line);
            }
        } catch (SocketException e) {
            System.out.println("[ClientHandler] Socket đóng từ client: " + clientIp + " (" + e.getMessage() + ")");
        } catch (Exception e) {
            System.err.println("[ClientHandler] Lỗi luồng client " + clientIp + ": " + e.getMessage());
        } finally {
            cleanup();
        }
    }

    private void handleRawJsonPacket(String rawJson) {
        try {
            Packet packet = Packet.fromJson(rawJson);
            if (packet == null || packet.getType() == null) return;

            // Kiểm tra bảo mật: yêu cầu đăng nhập đối với các gói tin nhạy cảm
            if (packet.getType() != PacketType.LOGIN && 
                packet.getType() != PacketType.REGISTER &&
                packet.getType() != PacketType.RESUME && 
                packet.getType() != PacketType.PING) {
                if (authenticatedUserId <= 0) {
                    sendPacket(Packet.createErrorResponse(packet.getRequestId(), packet.getType(), "Phiên làm việc hết hạn hoặc chưa đăng nhập!"));
                    return;
                }
            }

            dispatchPacket(packet);
        } catch (Exception e) {
            e.printStackTrace();
            sendPacket(Packet.createErrorResponse("SYS", PacketType.PING, "Lỗi phân tích cú pháp gói tin: " + e.getMessage()));
        }
    }

    private void dispatchPacket(Packet packet) {
        String reqId = packet.getRequestId();
        PacketType type = packet.getType();

        try {
            switch (type) {
                case PING:
                    sendPacket(Packet.createSuccessResponse(reqId, PacketType.PONG, "PONG", null));
                    break;

                case CHANGE_PASSWORD:
                    var passwords=packet.getData().getAsJsonObject();
                    SessionDAO.changePassword(authenticatedUserId,passwords.get("old").getAsString(),passwords.get("next").getAsString());
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",true));
                    break;
                case REVOKE_SESSION:
                    SessionDAO.revoke(authenticatedUserId);
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",true));
                    break;
                case RESUME:
                case LOGIN:
                    handleLogin(packet);
                    break;

                case REGISTER:
                    handleRegister(packet);
                    break;

                case LOGOUT:
                    handleLogout(packet);
                    break;

                case SEARCH_USERS:
                    handleSearchUsers(packet);
                    break;

                case GET_PROFILE:
                    handleGetProfile(packet);
                    break;

                case UPDATE_PROFILE:
                    handleUpdateProfile(packet);
                    break;

                case GET_AVATAR_IMAGE:
                    handleGetAvatarImage(packet);
                    break;

                case SEND_FRIEND_REQUEST:
                    handleSendFriendRequest(packet);
                    break;

                case GET_FRIEND_REQUESTS:
                    handleGetFriendRequests(packet);
                    break;

                case GET_SENT_FRIEND_REQUESTS:
                    handleGetSentFriendRequests(packet);
                    break;

                case ACCEPT_FRIEND_REQUEST:
                    handleAcceptFriendRequest(packet);
                    break;

                case REJECT_FRIEND_REQUEST:
                    handleRejectFriendRequest(packet);
                    break;

                case REMOVE_FRIEND:
                    handleRemoveFriend(packet);
                    break;

                case GET_FRIENDS:
                    handleGetFriends(packet);
                    break;

                case PRIVACY: case PEOPLE: case FOLLOW: case SAVE_POST: case EDIT_POST: case COMMENT_LIKE:
                case CREATE_STORY: case STORIES: case STORY_IMAGE: case DELETE_STORY:
                    Object result=new SocialService().handle(packet,authenticatedUserId,this::pushNotification);
                    if(type==PacketType.FOLLOW || type==PacketType.PRIVACY)LiveRooms.refresh(authenticatedUserId);
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",result));
                    break;
                case LIVE_CONTROL: {
                    var request=packet.getDataAs(Query.class);
                    var info=LiveRooms.control(authenticatedUserId,request);
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",info));break;
                }
                case LIVE_AUDIO: case LIVE_FRAME:
                    live.relay(authenticatedUserId,packet);break;
                case DISCOVER:
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",new com.dituvippro.database.PostDAO().topics(authenticatedUserId)));
                    break;
                case REPOST: {
                    var src=packet.getDataAs(Query.class);
                    new com.dituvippro.database.PostDAO().repost(authenticatedUserId,src.id(),src.text().strip());
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",true));break;
                }
                case GET_FEED:
                    handleGetFeed(packet);
                    break;

                case GET_POST_IMAGE:
                    handleGetPostImage(packet);
                    break;

                case CREATE_POST:
                    handleCreatePost(packet);
                    break;

                case DELETE_POST:
                    handleDeletePost(packet);
                    break;

                case LIKE_POST:
                    handleLikePost(packet);
                    break;

                case GET_COMMENTS:
                    handleGetComments(packet);
                    break;

                case ADD_COMMENT:
                    handleAddComment(packet);
                    break;

                case DELETE_COMMENT:
                    handleDeleteComment(packet);
                    break;

                case CHAT_ACTION: {
                    Query q=packet.getDataAs(Query.class);
                    int user=authenticatedUserId;
                    Object outcome;
                    if(q.mode().equals("join")){
                        int joined=ChatExtras.join(user,q.text());
                        outcome=joined;
                        groupEvent(joined,"đã tham gia bằng liên kết mời.");
                        refreshGroup(joined);
                    }else if(q.mode().equals("block") || q.mode().equals("unblock")){
                        boolean enable=q.mode().equals("block");
                        ChatExtras.block(user,q.id(),enable);
                        LiveRooms.refresh(user);
                        if(enable){
                            for(var call:DirectCalls.detachPair(user,q.id())){
                                var end=new Request.CallSignalRequest();end.setCallId(call.id());end.setReceiverId(q.id());
                                OnlineUserManager.sendToUser(q.id(),Packet.createEvent(PacketType.CALL_END,end));
                            }
                        }
                        outcome=true;
                        OnlineUserManager.sendToUser(q.id(),Packet.createEvent(PacketType.CHAT_SETTINGS,0));
                    }else if(q.mode().equals("blocked")){
                        outcome=SocialDAO.exists("SELECT 1 FROM user_blocks WHERE actor=? AND target=?",user,q.id());
                    }else{
                        outcome=ChatExtras.action(user,q,new com.dituvippro.database.MessageDAO());
                        if(outcome instanceof Message updated){
                            for(int member:chatService.getParticipantIds(q.id()))
                                OnlineUserManager.sendToUser(member,Packet.createEvent(PacketType.MESSAGE_CHANGED,updated));
                        }else if(q.mode().equals("notice")){
                            groupEvent(q.id(),q.text().isBlank()?"đã bỏ ghim thông báo.":"đã ghim thông báo nhóm.");
                            refreshGroup(q.id());
                        }
                    }
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",outcome));
                    break;
                }
                case CHAT_TYPING: {
                    int cid=Integer.parseInt(packet.getMessage());
                    if(!chatService.isMember(cid,authenticatedUserId))break;
                    boolean group=new com.dituvippro.database.MessageDAO().isGroupConversation(cid);
                    var note=new Query("typing",cid,displayName(authenticatedUserId),authenticatedUserId);
                    for(int member:chatService.getParticipantIds(cid))if(member!=authenticatedUserId &&
                        (group || !ChatExtras.blocked(member,authenticatedUserId)))
                        OnlineUserManager.sendToUser(member,Packet.createEvent(type,note));
                    break;
                }
                case MESSAGE_DELIVERED: {
                    Query q=packet.getDataAs(Query.class);
                    if("sync".equals(q.mode())){
                        for(var cutoff:ChatExtras.acknowledgeInbox(authenticatedUserId))
                            for(int peer:chatService.getParticipantIds(cutoff.id()))if(peer!=authenticatedUserId)
                                OnlineUserManager.sendToUser(peer,Packet.createEvent(type,cutoff));
                        break;
                    }
                    if(chatService.isMember(q.id(),authenticatedUserId) && SocialDAO.update(
                        "UPDATE messages SET status='DELIVERED' WHERE conversation_id=? AND id=? AND sender_id<>? AND status='SENT'",
                        q.id(),q.before(),authenticatedUserId)>0){
                        for(int u:chatService.getParticipantIds(q.id()))if(u!=authenticatedUserId)
                            OnlineUserManager.sendToUser(u,Packet.createEvent(type,new Query("delivered",q.id(),"",q.before())));
                    }
                    break;
                }
                case GET_CONVERSATIONS:
                    handleGetConversations(packet);
                    break;

                case GET_MESSAGES:
                    handleGetMessages(packet);
                    break;

                case SEND_MESSAGE:
                    handleSendMessage(packet);
                    break;

                case GROUP_AVATAR: {
                    int id=Integer.parseInt(packet.getMessage());
                    SocialService.require(chatService.isMember(id,authenticatedUserId));
                    var group=chatService.getConversations(authenticatedUserId).stream().filter(c->c.isGroup() && c.getId()==id).findFirst().orElseThrow();
                    byte[] bytes=fileService.readAvatarBytes(group.getDisplayAvatar());
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",new Response.PostImageResponse(bytes,FileUtils.getMimeType(group.getDisplayAvatar()))));
                    break;
                }
                case GROUP_MANAGE: {
                    Query q=packet.getDataAs(Query.class);
                    SocialService.require(chatService.isMember(q.id(),authenticatedUserId));
                    var recipients=chatService.getParticipantIds(q.id());
                    var groupName=chatService.getConversations(authenticatedUserId).stream()
                        .filter(c->c.getId()==q.id() && c.isGroup()).findFirst().orElseThrow().getDisplayName();
                    String path=null;
                    if(q.mode().equals("avatar")){
                        var role=chatService.getGroupMembers(q.id(),authenticatedUserId).stream()
                            .filter(m->m.getUserId()==authenticatedUserId).findFirst().orElseThrow().getRole();
                        SocialService.require(Set.of("OWNER","ADMIN").contains(role) && q.text().length()<7000000);
                        path=fileService.saveAvatarBytes(Base64.getDecoder().decode(q.text()),q.before()==1?"group.png":"group.jpg",authenticatedUserId);
                    }
                    com.dituvippro.database.GroupManagement.apply(authenticatedUserId,q,path);
                    sendPacket(Packet.createSuccessResponse(reqId,type,"OK",true));
                    String actor=new com.dituvippro.database.UserDAO().findById(authenticatedUserId).getFullName();
                    String action=com.dituvippro.util.ChatFeedback.groupAction(q.mode());
                    if(!Set.of("leave","delete").contains(q.mode()))
                        groupEvent(q.id(),action+("rename".equals(q.mode())?" thành “"+q.text().strip()+"”":q.before()>0 && !q.mode().equals("avatar")?" · "+displayName(q.before()):"")+".");
                    if("delete".equals(q.mode()))broadcastGroupCallChange(GROUP_CALLS.endConversation(q.id()));
                    if("leave".equals(q.mode()))broadcastGroupCallChange(GROUP_CALLS.removeMember(q.id(),authenticatedUserId));
                    for(int member:recipients){
                        OnlineUserManager.sendToUser(member,Packet.createEvent(PacketType.CONVERSATION_UPDATED,q.id()));
                        if(member!=authenticatedUserId && (!ChatExtras.muted(q.id(),member) || q.mode().equals("delete")))notifyMember(member,q.mode().equals("delete")?"SYSTEM":"NEW_MESSAGE",q.id(),actor+" "+action+" “"+groupName+"”"+("rename".equals(q.mode())?" thành “"+q.text().strip()+"”":"")+".");
                    }
                    break;
                }
                case CREATE_GROUP_CONVERSATION:
                    handleCreateGroupConversation(packet);
                    break;

                case ADD_GROUP_MEMBER:
                    handleUnpackAddGroupMember(packet);
                    break;

                case GET_GROUP_MEMBERS:
                    handleGetGroupMembers(packet);
                    break;

                case REMOVE_GROUP_MEMBER:
                    handleRemoveGroupMember(packet);
                    break;

                case MESSAGE_SEEN:
                    handleMessageSeen(packet);
                    break;

                case UPLOAD_FILE:
                    handleUploadFile(packet);
                    break;

                case DOWNLOAD_FILE:
                    handleDownloadFile(packet);
                    break;

                case GET_NOTIFICATIONS:
                    handleGetNotifications(packet);
                    break;

                case GET_UNREAD_COUNTS:
                    handleGetUnreadCounts(packet);
                    break;

                case MARK_NOTIFICATION_READ:
                    handleMarkNotificationRead(packet);
                    break;

                case MARK_ALL_NOTIFICATIONS_READ:
                    handleMarkAllNotificationsRead(packet);
                    break;

                case CALL_REQUEST:
                case CALL_ACCEPT:
                case CALL_REJECT:
                case CALL_END:
                    handleCallSignaling(packet);
                    break;

                case CALL_VIDEO_FRAME:
                    handleVideo(packet);
                    break;
                case CALL_AUDIO_FRAME:
                    handleCallAudioFrame(packet);
                    break;

                case GROUP_CALL_START:
                case GROUP_CALL_JOIN:
                case GROUP_CALL_REJECT:
                case GROUP_CALL_LEAVE:
                    handleGroupCallSignal(packet);
                    break;

                case GROUP_VIDEO:
                handleGroupVideo(packet);
                break;
            case GROUP_CALL_AUDIO_FRAME:
                    handleGroupCallAudioFrame(packet);
                    break;

                default:
                    sendPacket(Packet.createErrorResponse(reqId, type, "Không hỗ trợ loại gói tin này!"));
                    break;
            }
        } catch (Exception e) {
            String message=e instanceof java.sql.SQLException ? "Không thể cập nhật dữ liệu." : e.getMessage();
            sendPacket(Packet.createErrorResponse(reqId,type,message==null?"Yêu cầu không hợp lệ.":message));
        }
    }

    private void handleLogin(Packet packet) {
        try {
            if(authenticatedUserId>0)throw new IllegalArgumentException("Hãy đăng xuất trước.");
            Response.LoginResponse res;
            boolean resume=packet.getType()==PacketType.RESUME;
            if(resume){
                User u=SessionDAO.consume(packet.getMessage());
                res=new Response.LoginResponse(u.getId(),u.getUsername(),u.getFullName(),u.getBio(),u.getAvatarPath(),u.getRole());
                new com.dituvippro.database.UserDAO().updateStatus(u.getId(),"ONLINE");
            }else{
                Request.LoginRequest req=packet.getDataAs(Request.LoginRequest.class);
                res=authService.login(req.getUsername(),req.getPassword());
            }
            if(resume || "remember".equals(packet.getMessage())) res.token=SessionDAO.issue(res.getUserId());
            else SessionDAO.revoke(res.getUserId());
            this.authenticatedUserId = res.getUserId();

            // Đăng ký vào bảng quản lý Online
            OnlineUserManager.registerUser(this.authenticatedUserId, this);

            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.LOGIN_SUCCESS, "Đăng nhập thành công!", res));
        } catch (Exception e) {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.LOGIN_FAILED, e.getMessage()));
        }
    }

    private void handleRegister(Packet packet) {
        try {
            Request.RegisterRequest req = packet.getDataAs(Request.RegisterRequest.class);
            User user = authService.register(req);
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.REGISTER, "Đăng ký tài khoản thành công!", user));
        } catch (Exception e) {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.REGISTER, e.getMessage()));
        }
    }

    private void handleLogout(Packet packet) throws Exception {
        if(authenticatedUserId>0) SessionDAO.revoke(authenticatedUserId);
        if (authenticatedUserId > 0) {
            leaveDirectCalls();
            OnlineUserManager.unregisterUser(authenticatedUserId,this);
            if(!OnlineUserManager.isOnline(authenticatedUserId))authService.logout(authenticatedUserId);
            this.authenticatedUserId = -1;
        }
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.LOGOUT, "Đăng xuất thành công!", null));
    }

    private void handleSearchUsers(Packet packet) {
        String keyword = packet.getMessage() != null ? packet.getMessage() : "";
        List<User> list = userService.searchUsers(keyword, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.SEARCH_USERS, "OK", list));
    }

    private void handleGetProfile(Packet packet) {
        int targetId = Integer.parseInt(packet.getMessage());
        User u = userService.getProfile(targetId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_PROFILE, "OK", u));
    }

    private void handleUpdateProfile(Packet packet) throws Exception {
        JsonObject obj = packet.getData().getAsJsonObject();
        String fullName = obj.get("fullName").getAsString();
        String bio = obj.has("bio") ? obj.get("bio").getAsString() : "";
        String avatar = null;
        if (obj.has("avatarData") && obj.has("avatarName")) {
            String encoded = obj.get("avatarData").getAsString();
            if (encoded.length() > ((AvatarValidator.MAX_BYTES + 2L) / 3L) * 4L) {
                throw new IllegalArgumentException("Ảnh đại diện phải nhỏ hơn hoặc bằng 5MB.");
            }
            byte[] bytes = Base64.getDecoder().decode(encoded);
            avatar = fileService.saveAvatarBytes(bytes, obj.get("avatarName").getAsString(), authenticatedUserId);
        }

        userService.updateProfile(authenticatedUserId, fullName, bio, avatar);
        User updated = userService.getProfile(authenticatedUserId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.UPDATE_PROFILE, "Cập nhật thành công!", updated));
    }

    private void handleGetAvatarImage(Packet packet) throws Exception {
        int userId = Integer.parseInt(packet.getMessage());
        User user = userService.getProfile(userId, authenticatedUserId);
        if (user == null) {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.GET_AVATAR_IMAGE,
                    "Không tìm thấy người dùng."));
            return;
        }
        byte[] bytes = fileService.readAvatarBytes(user.getAvatarPath());
        String mimeType = FileUtils.getMimeType(user.getAvatarPath());
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_AVATAR_IMAGE,
                "OK", new Response.PostImageResponse(bytes, mimeType)));
    }

    private void handleSendFriendRequest(Packet packet) throws Exception {
        int targetUserId = Integer.parseInt(packet.getMessage());
        SocialService.require(!ChatExtras.blocked(authenticatedUserId,targetUserId));
        FriendService.FriendActionResult result = friendService.sendFriendRequest(authenticatedUserId, targetUserId);
        if (result.success()) {
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.SEND_FRIEND_REQUEST, "Đã gửi lời mời kết bạn!", null));
            pushNotification(result.notification());
            OnlineUserManager.sendToUser(targetUserId,
                    Packet.createEvent(PacketType.FRIEND_REQUEST_RECEIVED, result.notification()));
        } else {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.SEND_FRIEND_REQUEST, "Không thể gửi lời mời kết bạn!"));
        }
    }

    private void handleGetFriendRequests(Packet packet) {
        List<FriendRequest> received = friendService.getPendingReceivedRequests(authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_FRIEND_REQUESTS, "OK", received));
    }

    private void handleGetSentFriendRequests(Packet packet) {
        List<FriendRequest> sent = friendService.getPendingSentRequests(authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_SENT_FRIEND_REQUESTS, "OK", sent));
    }

    private void handleAcceptFriendRequest(Packet packet) throws Exception {
        int senderId = Integer.parseInt(packet.getMessage());
        SocialService.require(!ChatExtras.blocked(authenticatedUserId,senderId));
        FriendService.FriendActionResult result = friendService.acceptFriendRequest(senderId, authenticatedUserId);
        if (result.success()) {
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.ACCEPT_FRIEND_REQUEST, "Đã chấp nhận kết bạn!", null));
            pushNotification(result.notification());
            Packet accepted = Packet.createEvent(PacketType.FRIEND_ACCEPTED, result.notification());
            OnlineUserManager.sendToUser(senderId, accepted);
            LiveRooms.refresh(authenticatedUserId);
        } else {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.ACCEPT_FRIEND_REQUEST, "Lỗi khi chấp nhận kết bạn!"));
        }
    }

    private void handleRejectFriendRequest(Packet packet) {
        int senderId = Integer.parseInt(packet.getMessage());
        boolean ok = friendService.rejectFriendRequest(senderId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.REJECT_FRIEND_REQUEST, "Đã từ chối lời mời!", ok));
    }

    private void handleRemoveFriend(Packet packet) throws Exception {
        int targetId = Integer.parseInt(packet.getMessage());
        boolean ok = friendService.removeFriend(authenticatedUserId, targetId);
        if(ok)LiveRooms.refresh(authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.REMOVE_FRIEND, "Đã hủy kết bạn!", ok));
    }

    private void handleGetFriends(Packet packet) {
        List<User> friends = friendService.getFriends(authenticatedUserId);
        // Cập nhật trạng thái online thực tế
        for (User f : friends) {
            f.setStatus(OnlineUserManager.isOnline(f.getId()) ? "ONLINE" : "OFFLINE");
        }
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_FRIENDS, "OK", friends));
    }

    private void handleGetFeed(Packet packet) {
        List<Post> feed = packet.getData()==null ? postService.getFeed(authenticatedUserId)
                : new PostDAO().page(authenticatedUserId,packet.getDataAs(Query.class));
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_FEED, "OK", feed));
    }

    private void handleGetPostImage(Packet packet) throws Exception {
        int postId = Integer.parseInt(packet.getMessage());
        Post post = postService.getVisiblePost(postId, authenticatedUserId);
        if (post == null || post.getImagePath() == null || post.getImagePath().isBlank()) {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.GET_POST_IMAGE,
                    "Không tìm thấy ảnh hoặc bạn không có quyền xem bài viết này."));
            return;
        }

        int index=packet.getData()==null?0:packet.getData().getAsInt();
        String path=index==0?post.getImagePath():SocialDAO.photo(postId,index);
        byte[] bytes = fileService.readPostImageBytes(path);
        Response.PostImageResponse response = new Response.PostImageResponse(
                bytes, FileUtils.getMimeType(path));
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_POST_IMAGE, "OK", response));
    }

    private void notifyMember(int recipient,String type,int ref,String message) {
        if(recipient<=0 || recipient==authenticatedUserId)return;
        Notification n=new Notification();
        n.setUserId(recipient);n.setSenderId(authenticatedUserId);n.setType(type);n.setReferenceId(ref);
        n.setContent(message);
        new com.dituvippro.database.NotificationDAO().createNotification(n);
        pushNotification(n);
    }

    private void notifyMentions(Post post){
        var matcher=java.util.regex.Pattern.compile("(?<![\\p{L}\\d_])@([\\p{L}\\d_.]{3,50})").matcher(post.getContent());
        var names=new LinkedHashSet<String>();
        while(matcher.find() && names.size()<20)names.add(matcher.group(1));
        for(String name:names){
            var u=new com.dituvippro.database.UserDAO().findByUsername(name);
            if(u!=null && postService.getVisiblePost(post.getId(),u.getId())!=null)
                notifyMember(u.getId(),"POST_COMMENT",post.getId(),post.getUserFullName()+" đã nhắc đến bạn trong bài viết.");
        }
    }

    private void handleCreatePost(Packet packet) throws Exception {
        Draft d=packet.getDataAs(Draft.class);
        if(d.photos()==null){
            var old=packet.getDataAs(Request.PostCreateRequest.class);
            d=new Draft(old.getContent(),"FRIENDS",old.getImageBase64()==null?List.of():List.of(new Photo(old.getImageFileName(),old.getImageBase64())));
        }
        var paths=SocialService.upload(d,authenticatedUserId,fileService);
        Post created=postService.createPost(authenticatedUserId,d.content(),d.audience(),paths);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.CREATE_POST, "Đăng bài thành công!", created));
        notifyMentions(created);
    }

    private void handleDeletePost(Packet packet) {
        int postId = Integer.parseInt(packet.getMessage());
        boolean ok = postService.deletePost(postId, authenticatedUserId, false);
        if (ok) {
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.DELETE_POST, "Đã xóa bài viết!", postId));
        } else {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.DELETE_POST, "Bạn không có quyền xóa bài viết này!"));
        }
    }

    private void handleLikePost(Packet packet) {
        int postId = Integer.parseInt(packet.getMessage());
        SocialService.require(postService.getVisiblePost(postId,authenticatedUserId)!=null);
        PostService.LikeActionResult result = postService.toggleLike(postId, authenticatedUserId);
        JsonObject res = new JsonObject();
        res.addProperty("postId", postId);
        res.addProperty("liked", result.liked());
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.LIKE_POST, "OK", res));
        pushNotification(result.notification());
    }

    private void handleGetComments(Packet packet) {
        int postId = Integer.parseInt(packet.getMessage());
        SocialService.require(postService.getVisiblePost(postId,authenticatedUserId)!=null);
        List<Comment> comments = postService.getComments(postId,authenticatedUserId,packet.getData()==null?0:packet.getData().getAsInt());
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_COMMENTS, "OK", comments));
    }

    private void handleAddComment(Packet packet) throws Exception {
        JsonObject obj = packet.getData().getAsJsonObject();
        int postId = obj.get("postId").getAsInt();
        String text = obj.get("content").getAsString();

        SocialService.require(postService.getVisiblePost(postId,authenticatedUserId)!=null);
        PostService.CommentActionResult result = postService.addComment(postId, authenticatedUserId, text,obj.has("parent")?obj.get("parent").getAsInt():0);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.ADD_COMMENT, "Bình luận thành công!", result.comment()));
        pushNotification(result.notification());
        if(result.comment().parent!=0){
            int author=com.dituvippro.database.SocialDAO.commentAuthor(result.comment().parent);
            if(result.notification()==null || result.notification().getUserId()!=author)
                notifyMember(author,"POST_COMMENT",postId,result.comment().getUserFullName()+" đã trả lời bình luận của bạn.");
        }
    }

    private void handleDeleteComment(Packet packet) {
        int commentId = Integer.parseInt(packet.getMessage());
        boolean ok = postService.deleteComment(commentId, authenticatedUserId, false);
        SocialService.require(ok);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.DELETE_COMMENT, "OK", ok));
    }

    private String displayName(int id){
        User user=new com.dituvippro.database.UserDAO().findById(id);
        return user==null?"Thành viên":user.getFullName();
    }
    private void refreshGroup(int id){
        for(int user:chatService.getParticipantIds(id))
            OnlineUserManager.sendToUser(user,Packet.createEvent(PacketType.CONVERSATION_UPDATED,id));
    }
    private void groupEvent(int id,String description){
        try{
            var event=chatService.sendMessage(authenticatedUserId,id,0,"SYSTEM",displayName(authenticatedUserId)+" "+description,null,null,null);
            for(int user:chatService.getParticipantIds(id)){
                event.muted=true;
                OnlineUserManager.sendToUser(user,Packet.createEvent(PacketType.NEW_MESSAGE,event));
            }
        }catch(Exception ex){System.err.println("Không lưu được sự kiện nhóm: "+ex.getMessage());}
    }

    private void handleGetConversations(Packet packet) {
        List<Conversation> list = chatService.getConversations(authenticatedUserId);
        for (Conversation c : list) {
            if (!c.isGroup()) c.setOtherOnline(OnlineUserManager.isOnline(c.getOtherUserId()));
        }
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_CONVERSATIONS, "OK", list));
    }

    private void handleGetMessages(Packet packet) {
        int conversationId = Integer.parseInt(packet.getMessage());
        int before=packet.getData()==null?Integer.MAX_VALUE:packet.getData().getAsInt();
        SocialService.require(chatService.isMember(conversationId,authenticatedUserId));
        List<Message> msgs = new com.dituvippro.database.MessageDAO().getMessages(conversationId,50,before);
        // Đánh dấu đã xem
        chatService.markSeen(conversationId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_MESSAGES, "OK", msgs));
    }

    private void handleSendMessage(Packet packet) throws Exception {
        Request.SendMessageRequest req = packet.getDataAs(Request.SendMessageRequest.class);
        Integer fileId = null;
        SocialService.require(Set.of("TEXT","FILE","VOICE","IMAGE").contains(req.getType()));
        boolean group=new com.dituvippro.database.MessageDAO().isGroupConversation(req.getConversationId());
        int peer=req.getConversationId()>0?chatService.getOtherParticipant(req.getConversationId(),authenticatedUserId):req.getReceiverId();
        if(!group && ChatExtras.blocked(authenticatedUserId,peer))throw new IllegalArgumentException("Không thể gửi tin nhắn khi đang chặn liên hệ.");
        if("TEXT".equals(req.getType()) && req.getContent()!=null && req.getContent().matches("dtpro://post/[0-9]+")){
            int pid=Integer.parseInt(req.getContent().substring(13));
            var dao=new com.dituvippro.database.PostDAO();
            SocialService.require(dao.getVisiblePostById(pid,authenticatedUserId)!=null);
            if(!group && dao.getVisiblePostById(pid,peer)==null)throw new IllegalArgumentException("Người nhận chưa có quyền xem bài này.");
        }

        int streamId="TEXT".equals(req.getType())?com.dituvippro.model.LiveRoom.linkId(req.getContent()):0;
        if(streamId!=0)LiveRooms.verifyShare(streamId,authenticatedUserId,group?0:peer,req.liveInvite);
        // Xử lý gửi ảnh / file / voice đính kèm qua TCP
        if(req.getConversationId()>0) SocialService.require(chatService.isMember(req.getConversationId(),authenticatedUserId));
        if("TEXT".equals(req.getType()) && (req.getContent()==null || req.getContent().isBlank() || req.getContent().length()>10000))
            throw new IllegalArgumentException("Tin nhắn phải có từ 1 đến 10.000 ký tự.");
        if (req.getFileData() != null && !req.getFileData().isEmpty()) {
            long estimatedBytes = (req.getFileData().length() * 3L) / 4L;
            FileUtils.validateAttachment(req.getType(), estimatedBytes);
            byte[] bytes = Base64.getDecoder().decode(req.getFileData());
            FileUtils.validateAttachment(req.getType(), bytes.length);
            FileInfo fileInfo = fileService.saveUploadedBytes(bytes, req.getFileName() != null ? req.getFileName() : "file.bin", authenticatedUserId, false);
            fileId = fileInfo.getId();
        }

        Message msg = chatService.sendMessage(
                authenticatedUserId,
                req.getConversationId(),
                req.getReceiverId(),
                req.getType(),
                req.getContent(),
                fileId,
                req.getFileName(),
                req.getFileSize()
        );

        // Phản hồi cho người gửi
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.SEND_MESSAGE, "Đã gửi tin nhắn!", msg));

        if(streamId!=0 && !group)LiveRooms.invited(streamId,authenticatedUserId,peer,displayName(authenticatedUserId),req.liveInvite);
        // Realtime push cho người nhận nếu đang online

        for (Integer participantId : chatService.getParticipantIds(msg.getConversationId())) {
            if (participantId != authenticatedUserId && OnlineUserManager.isOnline(participantId)) {
                msg.muted=group && ChatExtras.muted(msg.getConversationId(),participantId);
                OnlineUserManager.sendToUser(participantId,Packet.createEvent(PacketType.NEW_MESSAGE,msg));
            }
        }
    }

    private void handleCreateGroupConversation(Packet packet) {
        Request.GroupConversationRequest request = packet.getDataAs(Request.GroupConversationRequest.class);
        Conversation group = chatService.createGroupConversation(
                authenticatedUserId, request.getName(), request.getMemberIds());
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.CREATE_GROUP_CONVERSATION,
                "Đã tạo nhóm chat!", group));
        for (Integer participantId : chatService.getParticipantIds(group.getId())) {
            notifyMember(participantId,"NEW_MESSAGE",group.getId(),"Bạn đã được thêm vào nhóm "+group.getName()+".");
            if (participantId != authenticatedUserId && OnlineUserManager.isOnline(participantId)) {
                OnlineUserManager.sendToUser(participantId,
                        Packet.createEvent(PacketType.CONVERSATION_UPDATED, group));
            }
        }
    }

    private void handleUnpackAddGroupMember(Packet packet) {
        JsonObject data = packet.getData().getAsJsonObject();
        int conversationId = data.get("conversationId").getAsInt();
        int userId = data.get("userId").getAsInt();
        
        boolean ok = chatService.addGroupMember(conversationId, userId, authenticatedUserId);
        if (ok) {
            groupEvent(conversationId,"đã thêm "+displayName(userId)+" vào nhóm.");
            notifyMember(userId,"NEW_MESSAGE",conversationId,"Bạn đã được thêm vào một nhóm trò chuyện.");
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.ADD_GROUP_MEMBER, "Thêm thành viên thành công!", true));
            // Thông báo realtime cập nhật cho mọi thành viên nhóm
            for (Integer pId : chatService.getParticipantIds(conversationId)) {
                if (OnlineUserManager.isOnline(pId)) {
                    OnlineUserManager.sendToUser(pId, Packet.createEvent(PacketType.CONVERSATION_UPDATED, conversationId));
                }
            }
        } else {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.ADD_GROUP_MEMBER, "Không thể thêm thành viên này hoặc họ đã ở trong nhóm."));
        }
    }

    private void handleMessageSeen(Packet packet) {
        int conversationId = Integer.parseInt(packet.getMessage());
        if (!chatService.isMember(conversationId, authenticatedUserId)) {
            throw new IllegalArgumentException("Bạn không phải thành viên của cuộc trò chuyện này.");
        }
        chatService.markSeen(conversationId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.MESSAGE_SEEN, "OK", conversationId));
        for (Integer participantId : chatService.getParticipantIds(conversationId)) {
            if (participantId != authenticatedUserId && OnlineUserManager.isOnline(participantId)) {
                OnlineUserManager.sendToUser(participantId, RealtimePackets.messageSeen(conversationId));
            }
        }
    }

    private void handleUploadFile(Packet packet) throws Exception {
        JsonObject obj = packet.getData().getAsJsonObject();
        String name = obj.get("fileName").getAsString();
        String b64 = obj.get("data").getAsString();
        byte[] bytes = Base64.getDecoder().decode(b64);

        FileInfo f = fileService.saveUploadedBytes(bytes, name, authenticatedUserId, false);
        Response.FileUploadResponse res = new Response.FileUploadResponse(f.getId(), f.getOriginalName(), f.getFilePath(), f.getFileSize());
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.UPLOAD_FILE, "Tải lên thành công!", res));
    }

    private void handleDownloadFile(Packet packet) throws Exception {
        int fileId = Integer.parseInt(packet.getMessage());
        SocialService.require(SocialDAO.exists("SELECT 1 FROM messages m JOIN conversation_members cm ON m.conversation_id=cm.conversation_id WHERE m.file_id=? AND cm.user_id=?",fileId,authenticatedUserId));
        FileInfo f = fileService.getFileInfo(fileId);
        if (f == null) {
            sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.DOWNLOAD_FILE, "Không tìm thấy file trên máy chủ!"));
            return;
        }

        byte[] bytes = fileService.readFileBytes(f.getFilePath());
        String b64 = Base64.getEncoder().encodeToString(bytes);

        JsonObject data = new JsonObject();
        data.addProperty("fileId", f.getId());
        data.addProperty("fileName", f.getOriginalName());
        data.addProperty("mimeType", f.getMimeType());
        data.addProperty("fileSize", f.getFileSize());
        data.addProperty("base64Data", b64);

        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.DOWNLOAD_FILE, "OK", data));
    }

    private void handleGetNotifications(Packet packet) {
        List<Notification> list = notificationService.getNotifications(authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_NOTIFICATIONS, "OK", list));
    }

    private void handleGetUnreadCounts(Packet packet) {
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_UNREAD_COUNTS,
                "OK", notificationService.getUnreadCounts(authenticatedUserId)));
    }

    private void pushNotification(Notification notification) {
        if (notification == null) return;
        Packet push = Packet.createEvent(PacketType.NEW_NOTIFICATION, notification);
        push.setMessage(notification.getContent());
        OnlineUserManager.sendToUser(notification.getUserId(), push);
    }

    private void handleMarkNotificationRead(Packet packet) {
        int notifId = Integer.parseInt(packet.getMessage());
        notificationService.markAsRead(notifId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.MARK_NOTIFICATION_READ, "OK", notifId));
    }

    private void handleMarkAllNotificationsRead(Packet packet) {
        notificationService.markAllAsRead(authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.MARK_ALL_NOTIFICATIONS_READ, "OK", null));
    }

    private void handleCallSignaling(Packet packet) {
        Request.CallSignalRequest req = packet.getDataAs(Request.CallSignalRequest.class);
        int targetUserId = req.getReceiverId();

        if (packet.getType() == PacketType.CALL_REQUEST) {
            SocialService.require(targetUserId>0 && targetUserId!=authenticatedUserId && Set.of("AUDIO","VIDEO").contains(req.getCallType()));
            if(ChatExtras.blocked(authenticatedUserId,targetUserId))throw new IllegalArgumentException("Không thể gọi khi đang chặn liên hệ.");
            int callId = callService.initiateCall(authenticatedUserId, targetUserId);
            // Gửi tín hiệu gọi đến người nhận
            if (OnlineUserManager.isOnline(targetUserId)) {
                DirectCalls.offer(callId,authenticatedUserId,targetUserId,"VIDEO".equals(req.getCallType()));
                JsonObject signalObj = new JsonObject();
                signalObj.addProperty("callId", callId);
                signalObj.addProperty("callerId", authenticatedUserId);
                signalObj.addProperty("callType", req.getCallType());
                User caller = userService.getProfile(authenticatedUserId, targetUserId);
                if (caller != null) {
                    signalObj.addProperty("callerName", caller.getFullName());
                    signalObj.addProperty("callerAvatar", caller.getAvatarPath());
                }
                Packet incoming = Packet.createEvent(PacketType.CALL_INCOMING, signalObj);
                OnlineUserManager.sendToUser(targetUserId, incoming);
                sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.CALL_REQUEST, "Đang đổ chuông...", callId));
            } else {
                callService.updateCallStatus(callId, "MISSED", 0, authenticatedUserId, targetUserId);
                sendPacket(Packet.createErrorResponse(packet.getRequestId(), PacketType.CALL_REQUEST, "Người dùng hiện đang ngoại tuyến!"));
            }
        } else if (packet.getType() == PacketType.CALL_ACCEPT || packet.getType() == PacketType.CALL_REJECT || packet.getType() == PacketType.CALL_END) {
            if (!callService.hasParticipants(req.getCallId(), authenticatedUserId, targetUserId)) {
                sendPacket(Packet.createErrorResponse(packet.getRequestId(), packet.getType(), "Cuộc gọi không hợp lệ."));
                return;
            }
            DirectCalls.signal(packet.getType(),req.getCallId(),authenticatedUserId,targetUserId);
            String status = packet.getType() == PacketType.CALL_ACCEPT ? "CONNECTED"
                    : packet.getType() == PacketType.CALL_REJECT ? "REJECTED" : "ENDED";
            callService.updateCallStatus(req.getCallId(), status, Math.max(0, req.getDurationSeconds()),
                    packet.getType() == PacketType.CALL_REJECT ? targetUserId : authenticatedUserId,
                    packet.getType() == PacketType.CALL_REJECT ? authenticatedUserId : targetUserId);
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), packet.getType(), "OK", req));
            if (OnlineUserManager.isOnline(targetUserId)) {
                OnlineUserManager.sendToUser(targetUserId, Packet.createEvent(packet.getType(), req));
            }
        }
    }

    private final LiveRooms live=new LiveRooms();
    private long lastVideo;
    private void handleVideo(Packet packet){
        var frame=packet.getDataAs(VideoFrame.class);
        if(frame==null || !DirectCalls.allowed(frame.callId(),authenticatedUserId,frame.receiverId(),true))return;
        long now=System.nanoTime();
        if(now-lastVideo<50_000_000L || frame.decode()==null)return;
        lastVideo=now;
        OnlineUserManager.sendToUser(frame.receiverId(),Packet.createEvent(PacketType.CALL_VIDEO_FRAME,frame));
    }
    private void leaveDirectCalls(){
        LiveRooms.disconnect(authenticatedUserId);
        for(var call:DirectCalls.detach(authenticatedUserId)){
            int peer=call.caller()==authenticatedUserId?call.callee():call.caller();
            var end=new Request.CallSignalRequest();
            end.setCallId(call.id());end.setReceiverId(peer);end.setSignal("END");
            OnlineUserManager.sendToUser(peer,Packet.createEvent(PacketType.CALL_END,end));
            callService.updateCallStatus(call.id(),"ENDED",0,call.caller(),call.callee());
        }
    }
    private void handleCallAudioFrame(Packet packet) {
        Request.CallAudioFrame frame = packet.getDataAs(Request.CallAudioFrame.class);
        if (frame == null || !frame.isValid(8_192)) return;
        if (!DirectCalls.allowed(frame.getCallId(),authenticatedUserId,frame.getReceiverId(),false)) return;
        if (OnlineUserManager.isOnline(frame.getReceiverId())) {
            OnlineUserManager.sendToUser(frame.getReceiverId(),
                    Packet.createEvent(PacketType.CALL_AUDIO_FRAME, frame));
        }
    }

    private void handleGetGroupMembers(Packet packet) {
        int conversationId = Integer.parseInt(packet.getMessage());
        List<GroupMember> members = chatService.getGroupMembers(conversationId, authenticatedUserId);
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GET_GROUP_MEMBERS,
                "OK", members));
    }

    private void handleRemoveGroupMember(Packet packet) throws Exception {
        Request.RemoveGroupMemberRequest request = packet.getDataAs(Request.RemoveGroupMemberRequest.class);
        if (request == null) throw new IllegalArgumentException("Yêu cầu xóa thành viên không hợp lệ.");
        int conversationId = request.getConversationId();
        int targetUserId = request.getUserId();
        List<Integer> recipients = chatService.getParticipantIds(conversationId);

        String removedFrom=chatService.getConversations(authenticatedUserId).stream()
            .filter(g->g.isGroup() && g.getId()==conversationId).map(Conversation::getDisplayName).findFirst().orElse("nhóm");
        chatService.removeGroupMember(conversationId, authenticatedUserId, targetUserId);
        groupEvent(conversationId,"đã mời "+displayName(targetUserId)+" ra khỏi nhóm.");
        notifyMember(targetUserId,"SYSTEM",conversationId,displayName(authenticatedUserId)+" đã mời bạn ra khỏi nhóm “"+removedFrom+"”.");
        GroupCallRegistry.SessionChange callChange = GROUP_CALLS.removeMember(conversationId, targetUserId);

        GroupMemberRemovedEvent event = new GroupMemberRemovedEvent(conversationId, targetUserId);
        LinkedHashSet<Integer> eventRecipients = new LinkedHashSet<>(recipients);
        eventRecipients.add(targetUserId);
        sendRouted(GROUP_CALL_ROUTER.memberRemoved(event, eventRecipients));
        broadcastGroupCallChange(callChange);

        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.REMOVE_GROUP_MEMBER,
                "Đã mời thành viên ra khỏi nhóm.", event));
    }

    private void handleGroupCallSignal(Packet packet) {
        Request.GroupCallSignalRequest request = packet.getDataAs(Request.GroupCallSignalRequest.class);
        if (request == null || request.getConversationId() <= 0) {
            throw new IllegalArgumentException("Yêu cầu cuộc gọi nhóm không hợp lệ.");
        }
        int conversationId = request.getConversationId();
        if (!chatService.isMember(conversationId, authenticatedUserId)) {
            throw new IllegalArgumentException("Bạn không phải thành viên của nhóm này.");
        }

        if (packet.getType() == PacketType.GROUP_CALL_START) {
            Conversation group = chatService.getConversations(authenticatedUserId).stream()
                    .filter(conversation -> conversation.getId() == conversationId && conversation.isGroup())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Cuộc trò chuyện không phải nhóm."));
            Set<Integer> onlineUsers = OnlineUserManager.getOnlineUserIds();
            List<Integer> eligibleOnlineMembers = chatService.getParticipantIds(conversationId).stream()
                    .filter(onlineUsers::contains)
                    .filter(id->id==authenticatedUserId || (!ChatExtras.blocked(id,authenticatedUserId)
                            && !ChatExtras.muted(conversationId,id)))
                    .toList();
            if(eligibleOnlineMembers.size()<2)throw new IllegalArgumentException("Chưa có thành viên nào sẵn sàng nhận cuộc gọi.");
            GroupCallRegistry.StartResult result = GROUP_CALLS.start(
                    conversationId, group.getDisplayName(), authenticatedUserId, eligibleOnlineMembers,request.video);
            if (!chatService.isMember(conversationId, authenticatedUserId)) {
                GroupCallRegistry.SessionChange rollback =
                        GROUP_CALLS.removeMember(conversationId, authenticatedUserId);
                if (!result.created()) broadcastGroupCallChange(rollback);
                throw new IllegalArgumentException("Bạn không còn là thành viên của nhóm này.");
            }
            sendPacket(Packet.createSuccessResponse(packet.getRequestId(), PacketType.GROUP_CALL_START,
                    result.created() ? "Đã bắt đầu cuộc gọi nhóm." : "Đã tham gia cuộc gọi nhóm.",
                    result.session()));
            if (result.created()) {
                sendRouted(GROUP_CALL_ROUTER.incoming(result.session(), result.invitedUserIds()));
            }
            LinkedHashSet<Integer> stateRecipients = new LinkedHashSet<>(
                    result.session().getParticipantIds());
            stateRecipients.addAll(result.invitedUserIds());
            sendRouted(GROUP_CALL_ROUTER.state(result.session(), stateRecipients));
            return;
        }

        if (request.getCallId() <= 0) {
            throw new IllegalArgumentException("Mã cuộc gọi nhóm không hợp lệ.");
        }
        GroupCallRegistry.SessionChange change;
        if (packet.getType() == PacketType.GROUP_CALL_JOIN) {
            change = GROUP_CALLS.join(request.getCallId(), authenticatedUserId);
        } else if (packet.getType() == PacketType.GROUP_CALL_REJECT) {
            change = GROUP_CALLS.reject(request.getCallId(), authenticatedUserId);
        } else {
            change = GROUP_CALLS.end(request.getCallId(),authenticatedUserId);
        }
        sendPacket(Packet.createSuccessResponse(packet.getRequestId(), packet.getType(), "OK", change.session()));
        broadcastGroupCallChange(change);
    }

    private void handleGroupVideo(Packet packet){
        VideoFrame frame=packet.getDataAs(VideoFrame.class);
        if(frame==null)return;
        var session=GROUP_CALLS.find(frame.callId()).orElse(null);
        if(session==null || !session.video || !session.getParticipantIds().contains(authenticatedUserId))return;
        long now=System.nanoTime();
        if(now-lastVideo<50_000_000L || frame.decode()==null)return;
        lastVideo=now;
        var relay=new VideoFrame(frame.callId(),authenticatedUserId,frame.jpeg());
        for(int id:GROUP_CALLS.audioRecipients(frame.callId(),authenticatedUserId))
            OnlineUserManager.sendToUser(id,Packet.createEvent(PacketType.GROUP_VIDEO,relay));
    }

    private void handleGroupCallAudioFrame(Packet packet) {
        Request.GroupCallAudioFrame frame = packet.getDataAs(Request.GroupCallAudioFrame.class);
        if (frame == null || !frame.isValidClientFrame(8_192)) return;
        GroupCallSession session = GROUP_CALLS.find(frame.getCallId()).orElse(null);
        if (session == null || !session.getParticipantIds().contains(authenticatedUserId)) return;
        Set<Integer> recipients = GROUP_CALLS.audioRecipients(frame.getCallId(), authenticatedUserId);
        sendRouted(GROUP_CALL_ROUTER.audio(frame, authenticatedUserId, recipients));
    }

    private void broadcastGroupCallChange(GroupCallRegistry.SessionChange change) {
        if (change == null || change.session() == null) return;
        if (change.ended()) {
            sendRouted(GROUP_CALL_ROUTER.ended(change.session(), change.notifyUserIds()));
        } else {
            sendRouted(GROUP_CALL_ROUTER.state(change.session(), change.notifyUserIds()));
        }
    }

    private void sendRouted(Map<Integer, Packet> packets) {
        for (Map.Entry<Integer, Packet> entry : packets.entrySet()) {
            OnlineUserManager.sendToUser(entry.getKey(), entry.getValue());
        }
    }

    public synchronized void sendPacket(Packet packet) {
        if (!isRunning || writer == null) return;
        try {
            String json = packet.toJson();
            writer.write(json);
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            System.err.println("[ClientHandler] Lỗi gửi packet tới Client ID " + authenticatedUserId + ": " + e.getMessage());
            cleanup();
        }
    }

    public boolean isConnected() {
        return isRunning && socket != null && !socket.isClosed() && socket.isConnected();
    }

    public void closeConnection(String reason) {
        try {
            if (writer != null) {
                Packet disconnect = Packet.createEvent(PacketType.LOGOUT, reason);
                writer.write(disconnect.toJson());
                writer.newLine();
                writer.flush();
            }
        } catch (Exception ignored) {}
        cleanup();
    }

    private synchronized void cleanup() {
        if (cleanedUp) return;
        cleanedUp = true;
        isRunning = false;
        if (authenticatedUserId > 0) {
            for (GroupCallRegistry.SessionChange change : GROUP_CALLS.disconnect(authenticatedUserId)) {
                if (change == null) continue;
                LinkedHashSet<Integer> recipients = new LinkedHashSet<>(change.notifyUserIds());
                recipients.remove(authenticatedUserId);
                GroupCallRegistry.SessionChange filtered = new GroupCallRegistry.SessionChange(
                        change.session(), recipients, change.ended());
                broadcastGroupCallChange(filtered);
            }
            leaveDirectCalls();
            OnlineUserManager.unregisterUser(authenticatedUserId,this);
            if(!OnlineUserManager.isOnline(authenticatedUserId))authService.logout(authenticatedUserId);
        }
        try {
            if (socket != null) socket.close();
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }

    public int getAuthenticatedUserId() {
        return authenticatedUserId;
    }
}
