package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Conversation implements Serializable {
    private int id;
    private String type; // DIRECT, GROUP
    private String name;
    private int otherUserId;
    private String otherFullName;
    private String otherUsername;
    private String otherAvatar;
    private boolean otherOnline;
    private Timestamp otherLastSeen;
    private String lastMessage;
    private String lastMessageType;
    private Timestamp lastMessageTime;
    private int unreadCount;
    private int memberCount;

    public Conversation() {
        this.type = "DIRECT";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getOtherUserId() { return otherUserId; }
    public void setOtherUserId(int otherUserId) { this.otherUserId = otherUserId; }
    public String getOtherFullName() { return otherFullName; }
    public void setOtherFullName(String otherFullName) { this.otherFullName = otherFullName; }
    public String getOtherUsername() { return otherUsername; }
    public void setOtherUsername(String otherUsername) { this.otherUsername = otherUsername; }
    public String getOtherAvatar() { return otherAvatar; }
    public void setOtherAvatar(String otherAvatar) { this.otherAvatar = otherAvatar; }
    public boolean isOtherOnline() { return otherOnline; }
    public void setOtherOnline(boolean otherOnline) { this.otherOnline = otherOnline; }
    public Timestamp getOtherLastSeen() { return otherLastSeen; }
    public void setOtherLastSeen(Timestamp otherLastSeen) { this.otherLastSeen = otherLastSeen; }
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    public String getLastMessageType() { return lastMessageType; }
    public void setLastMessageType(String lastMessageType) { this.lastMessageType = lastMessageType; }
    public Timestamp getLastMessageTime() { return lastMessageTime; }
    public void setLastMessageTime(Timestamp lastMessageTime) { this.lastMessageTime = lastMessageTime; }
    public int getUnreadCount() { return unreadCount; }
    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }

    public boolean isGroup() { return "GROUP".equalsIgnoreCase(type); }

    public String getDisplayName() {
        if (isGroup()) return name == null || name.isBlank() ? "Nhóm chưa đặt tên" : name;
        return otherFullName == null || otherFullName.isBlank() ? "Người dùng" : otherFullName;
    }

    public String getDisplayAvatar() {
        return otherAvatar;
    }

    public String getDisplayStatus() {
        if (isGroup()) return memberCount + " thành viên";
        return otherOnline ? "● Đang hoạt động" : "Ngoại tuyến";
    }
}
