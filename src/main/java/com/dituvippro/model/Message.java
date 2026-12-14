package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Message implements Serializable {
    private int id;
    private int conversationId;
    private int senderId;
    public boolean edited,recalled,pinned,muted;
    public String reactions;
    private String senderFullName;
    private String senderUsername;
    private String senderAvatar;
    private String type; // TEXT, IMAGE, FILE, VOICE, CALL, SYSTEM
    private String content;
    private Integer fileId;
    private String fileName;
    private Long fileSize;
    private String fileUrl;
    private String status; // SENT, DELIVERED, SEEN
    private Timestamp createdAt;

    public Message() {
        this.type = "TEXT";
        this.status = "SENT";
    }

    public Message(int conversationId, int senderId, String type, String content) {
        this();
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.type = type;
        this.content = content;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getConversationId() { return conversationId; }
    public void setConversationId(int conversationId) { this.conversationId = conversationId; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public String getSenderFullName() { return senderFullName; }
    public void setSenderFullName(String senderFullName) { this.senderFullName = senderFullName; }
    public String getSenderUsername() { return senderUsername; }
    public void setSenderUsername(String senderUsername) { this.senderUsername = senderUsername; }
    public String getSenderAvatar() { return senderAvatar; }
    public void setSenderAvatar(String senderAvatar) { this.senderAvatar = senderAvatar; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Integer getFileId() { return fileId; }
    public void setFileId(Integer fileId) { this.fileId = fileId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
