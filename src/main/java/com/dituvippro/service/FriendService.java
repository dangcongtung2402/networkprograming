package com.dituvippro.service;

import com.dituvippro.database.FriendDAO;
import com.dituvippro.database.NotificationDAO;
import com.dituvippro.database.UserDAO;
import com.dituvippro.model.FriendRequest;
import com.dituvippro.model.Notification;
import com.dituvippro.model.User;

import java.util.List;

public class FriendService {
    public record FriendActionResult(boolean success, Notification notification) {}

    private final FriendDAO friendDAO;
    private final NotificationDAO notificationDAO;
    private final UserDAO userDAO;

    public FriendService() {
        this.friendDAO = new FriendDAO();
        this.notificationDAO = new NotificationDAO();
        this.userDAO = new UserDAO();
    }

    public FriendActionResult sendFriendRequest(int senderId, int receiverId) throws Exception {
        if (senderId == receiverId) {
            throw new IllegalArgumentException("Không thể gửi kết bạn cho chính mình!");
        }
        String relationship = friendDAO.getRelationshipStatus(senderId, receiverId);
        if (!"NONE".equals(relationship)) {
            throw new IllegalArgumentException("Hai tài khoản đã có quan hệ kết bạn hoặc lời mời đang chờ.");
        }
        boolean ok = friendDAO.sendFriendRequest(senderId, receiverId);
        if (ok) {
            User sender = userDAO.findById(senderId);
            String name = (sender != null) ? sender.getFullName() : "Một người dùng";

            Notification n = new Notification();
            n.setUserId(receiverId);
            n.setSenderId(senderId);
            n.setType("FRIEND_REQUEST");
            n.setContent(name + " đã gửi lời mời kết bạn cho bạn.");
            n.setReferenceId(senderId);
            notificationDAO.createNotification(n);
            return new FriendActionResult(true, n);
        }
        return new FriendActionResult(false, null);
    }

    public FriendActionResult acceptFriendRequest(int senderId, int receiverId) throws Exception {
        boolean ok = friendDAO.acceptFriendRequest(senderId, receiverId);
        if (ok) {
            User receiver = userDAO.findById(receiverId);
            String name = (receiver != null) ? receiver.getFullName() : "Một người dùng";

            Notification n = new Notification();
            n.setUserId(senderId);
            n.setSenderId(receiverId);
            n.setType("FRIEND_ACCEPTED");
            n.setContent(name + " đã đồng ý lời mời kết bạn của bạn.");
            n.setReferenceId(receiverId);
            notificationDAO.createNotification(n);
            return new FriendActionResult(true, n);
        }
        return new FriendActionResult(false, null);
    }

    public boolean rejectFriendRequest(int senderId, int receiverId) {
        return friendDAO.rejectFriendRequest(senderId, receiverId);
    }

    public boolean removeFriend(int currentUserId, int targetUserId) {
        return friendDAO.removeFriend(currentUserId, targetUserId);
    }

    public List<FriendRequest> getPendingReceivedRequests(int userId) {
        return friendDAO.getPendingReceivedRequests(userId);
    }

    public List<FriendRequest> getPendingSentRequests(int userId) {
        return friendDAO.getPendingSentRequests(userId);
    }

    public List<User> getFriends(int userId) {
        return friendDAO.getFriends(userId);
    }
}
