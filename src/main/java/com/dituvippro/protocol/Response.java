package com.dituvippro.protocol;

import java.util.Base64;

/**
 * Các lớp DTO Response tiện ích
 */
public class Response {

    public static class LoginResponse {
        private int userId;
        private String username;
        private String fullName;
        private String bio;
        private String avatarPath;
        private String role;

        public String token;
        public LoginResponse() {}

        public LoginResponse(int userId, String username, String fullName, String bio, String avatarPath, String role) {
            this.userId = userId;
            this.username = username;
            this.fullName = fullName;
            this.bio = bio;
            this.avatarPath = avatarPath;
            this.role = role;
        }

        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getBio() { return bio; }
        public void setBio(String bio) { this.bio = bio; }
        public String getAvatarPath() { return avatarPath; }
        public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    public static class FileUploadResponse {
        private int fileId;
        private String fileName;
        private String fileUrl;
        private long fileSize;

        public FileUploadResponse() {}

        public FileUploadResponse(int fileId, String fileName, String fileUrl, long fileSize) {
            this.fileId = fileId;
            this.fileName = fileName;
            this.fileUrl = fileUrl;
            this.fileSize = fileSize;
        }

        public int getFileId() { return fileId; }
        public void setFileId(int fileId) { this.fileId = fileId; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
        public long getFileSize() { return fileSize; }
        public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    }

    public static class PostImageResponse {
        private String base64Data;
        private String mimeType;

        public PostImageResponse() {}

        public PostImageResponse(byte[] bytes, String mimeType) {
            this.base64Data = Base64.getEncoder().encodeToString(bytes);
            this.mimeType = mimeType;
        }

        public String getBase64Data() { return base64Data; }
        public void setBase64Data(String base64Data) { this.base64Data = base64Data; }
        public String getMimeType() { return mimeType; }
        public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    }

    public static class UnreadCountsResponse {
        private int messages;
        private int notifications;

        public UnreadCountsResponse() {}

        public UnreadCountsResponse(int messages, int notifications) {
            this.messages = Math.max(0, messages);
            this.notifications = Math.max(0, notifications);
        }

        public int getMessages() { return messages; }
        public void setMessages(int messages) { this.messages = Math.max(0, messages); }
        public int getNotifications() { return notifications; }
        public void setNotifications(int notifications) { this.notifications = Math.max(0, notifications); }
    }
}
