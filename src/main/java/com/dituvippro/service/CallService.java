package com.dituvippro.service;

import com.dituvippro.database.CallDAO;
import com.dituvippro.database.NotificationDAO;
import com.dituvippro.database.UserDAO;
import com.dituvippro.model.Notification;
import com.dituvippro.model.User;

public class CallService {
    private final CallDAO callDAO;
    private final NotificationDAO notificationDAO;
    private final UserDAO userDAO;

    public CallService() {
        this.callDAO = new CallDAO();
        this.notificationDAO = new NotificationDAO();
        this.userDAO = new UserDAO();
    }

    public int initiateCall(int callerId, int receiverId) {
        return callDAO.createCall(callerId, receiverId);
    }

    public void updateCallStatus(int callId, String status, int duration, int callerId, int receiverId) {
        callDAO.updateCallStatus(callId, status, duration);

        if ("MISSED".equalsIgnoreCase(status) || "REJECTED".equalsIgnoreCase(status)) {
            User caller = userDAO.findById(callerId);
            String name = (caller != null) ? caller.getFullName() : "Một người dùng";

            Notification n = new Notification();
            n.setUserId(receiverId);
            n.setSenderId(callerId);
            n.setType("MISSED_CALL");
            n.setContent("Cuộc gọi nhỡ từ " + name);
            n.setReferenceId(callId);
            notificationDAO.createNotification(n);
        }
    }

    public boolean hasParticipants(int callId, int userId, int peerId) {
        return callDAO.hasParticipants(callId, userId, peerId);
    }
}
