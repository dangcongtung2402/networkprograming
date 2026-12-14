package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Notification implements Serializable {
    private int id;
    private int userId;
    private int senderId;
    private String senderFullName;
    private String senderAvatar;
    private String type; // FRIEND_REQUEST, FRIEND_ACCEPTED, POST_LIKE, POST_COMMENT, NEW_MESSAGE, MISSED_CALL, SYSTEM
    private String content;
    private Integer referenceId;
    private boolean isRead;
    private Timestamp createdAt;

    // Trạng thái phụ để UI biết có nên hiện nút bấm hay không
    private boolean actionable = true;

    public Notification() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public String getSenderFullName() { return senderFullName; }
    public void setSenderFullName(String senderFullName) { this.senderFullName = senderFullName; }
    public String getSenderAvatar() { return senderAvatar; }
    public void setSenderAvatar(String senderAvatar) { this.senderAvatar = senderAvatar; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Integer getReferenceId() { return referenceId; }
    public void setReferenceId(Integer referenceId) { this.referenceId = referenceId; }
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public boolean isActionable() { return actionable; }
    public void setActionable(boolean actionable) { this.actionable = actionable; }
}
