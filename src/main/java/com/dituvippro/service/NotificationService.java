package com.dituvippro.service;

import com.dituvippro.database.NotificationDAO;
import com.dituvippro.database.MessageDAO;
import com.dituvippro.database.FriendDAO;
import com.dituvippro.model.Notification;
import com.dituvippro.protocol.Response;

import java.util.List;

public class NotificationService {
    private final NotificationDAO notificationDAO;
    private final MessageDAO messageDAO;
    private final FriendDAO friendDAO;

    public NotificationService() {
        this.notificationDAO = new NotificationDAO();
        this.messageDAO = new MessageDAO();
        this.friendDAO = new FriendDAO();
    }

    public List<Notification> getNotifications(int userId) {
        List<Notification> notifications = notificationDAO.getNotificationsForUser(userId);
        for (Notification notification : notifications) {
            if ("FRIEND_REQUEST".equals(notification.getType())) {
                String relationship = friendDAO.getRelationshipStatus(userId, notification.getSenderId());
                notification.setActionable("PENDING_RECEIVED".equals(relationship));
            }
        }
        return notifications;
    }

    public void markAsRead(int notificationId, int userId) {
        notificationDAO.markAsRead(notificationId, userId);
    }

    public void markAllAsRead(int userId) {
        notificationDAO.markAllAsRead(userId);
    }

    public int getUnreadCount(int userId) {
        return notificationDAO.getUnreadCount(userId);
    }

    public Response.UnreadCountsResponse getUnreadCounts(int userId) {
        return new Response.UnreadCountsResponse(
                messageDAO.getUnreadCount(userId),
                notificationDAO.getUnreadCount(userId));
    }
}
