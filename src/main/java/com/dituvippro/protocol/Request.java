package com.dituvippro.protocol;

import java.util.Base64;
import java.util.List;

/**
 * Các lớp DTO Request tiện ích cho Client
 */
public class Request {

    public static class LoginRequest {
        private String username;
        private String password;

        public LoginRequest() {}

        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegisterRequest {
        private String fullName;
        private String username;
        private String password;

        private String email;
        public void setEmail(String value) { email=value; }
        public String getEmail() { return email; }
        public RegisterRequest() {}

        public RegisterRequest(String fullName, String username, String password) {
            this.fullName = fullName;
            this.username = username;
            this.password = password;
        }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class PostCreateRequest {
        private String content;
        private String imageFileName;
        private String imageBase64; // Or file UUID uploaded

        public PostCreateRequest() {}

        public PostCreateRequest(String content, String imageFileName, String imageBase64) {
            this.content = content;
            this.imageFileName = imageFileName;
            this.imageBase64 = imageBase64;
        }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getImageFileName() { return imageFileName; }
        public void setImageFileName(String imageFileName) { this.imageFileName = imageFileName; }
        public String getImageBase64() { return imageBase64; }
        public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }
    }

    public static class SendMessageRequest {
        public boolean liveInvite;
        private int conversationId;
        private int receiverId; // For direct message
        private String type;    // TEXT, IMAGE, FILE, VOICE, CALL
        private String content;
        private String fileName;
        private String fileData; // Base64 or reference
        private long fileSize;

        public SendMessageRequest() {}

        public int getConversationId() { return conversationId; }
        public void setConversationId(int conversationId) { this.conversationId = conversationId; }
        public int getReceiverId() { return receiverId; }
        public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getFileData() { return fileData; }
        public void setFileData(String fileData) { this.fileData = fileData; }
        public long getFileSize() { return fileSize; }
        public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    }

    public static class CallSignalRequest {
        private int callId;
        private int receiverId;
        private String callType; // AUDIO, VIDEO
        private String signal;   // OFFER, ANSWER, ICE, END, REJECT
        private int durationSeconds;

        public CallSignalRequest() {}

        public int getCallId() { return callId; }
        public void setCallId(int callId) { this.callId = callId; }
        public int getReceiverId() { return receiverId; }
        public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
        public String getCallType() { return callType; }
        public void setCallType(String callType) { this.callType = callType; }
        public String getSignal() { return signal; }
        public void setSignal(String signal) { this.signal = signal; }
        public int getDurationSeconds() { return durationSeconds; }
        public void setDurationSeconds(int durationSeconds) { this.durationSeconds = durationSeconds; }
    }

    public static class CallAudioFrame {
        private int callId;
        private int receiverId;
        private String audioBase64;

        public CallAudioFrame() {}

        public CallAudioFrame(int callId, int receiverId, String audioBase64) {
            this.callId = callId;
            this.receiverId = receiverId;
            this.audioBase64 = audioBase64;
        }

        public int getCallId() { return callId; }
        public void setCallId(int callId) { this.callId = callId; }
        public int getReceiverId() { return receiverId; }
        public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
        public String getAudioBase64() { return audioBase64; }
        public void setAudioBase64(String audioBase64) { this.audioBase64 = audioBase64; }

        public byte[] decodeAudio() {
            return Base64.getDecoder().decode(audioBase64);
        }

        public boolean isValid(int maxBytes) {
            if (callId <= 0 || receiverId <= 0 || audioBase64 == null || audioBase64.isBlank()) return false;
            try {
                byte[] bytes = decodeAudio();
                return bytes.length > 0 && bytes.length <= maxBytes;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
    }

    public static class GroupCallSignalRequest {
        public boolean video;
        private int callId;
        private int conversationId;

        public GroupCallSignalRequest() {}

        public GroupCallSignalRequest(int callId, int conversationId) {
            this.callId = callId;
            this.conversationId = conversationId;
        }

        public int getCallId() { return callId; }
        public void setCallId(int callId) { this.callId = callId; }
        public int getConversationId() { return conversationId; }
        public void setConversationId(int conversationId) { this.conversationId = conversationId; }
    }

    public static class GroupCallAudioFrame {
        private int callId;
        private int senderId;
        private String audioBase64;

        public GroupCallAudioFrame() {}

        public GroupCallAudioFrame(int callId, String audioBase64) {
            this.callId = callId;
            this.audioBase64 = audioBase64;
        }

        public int getCallId() { return callId; }
        public void setCallId(int callId) { this.callId = callId; }
        public int getSenderId() { return senderId; }
        public void setSenderId(int senderId) { this.senderId = senderId; }
        public String getAudioBase64() { return audioBase64; }
        public void setAudioBase64(String audioBase64) { this.audioBase64 = audioBase64; }

        public byte[] decodeAudio() {
            return Base64.getDecoder().decode(audioBase64);
        }

        public boolean isValidClientFrame(int maxBytes) {
            if (callId <= 0 || maxBytes <= 0 || audioBase64 == null || audioBase64.isBlank()) return false;
            try {
                byte[] bytes = decodeAudio();
                return bytes.length > 0 && bytes.length <= maxBytes;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        public boolean isValidServerFrame(int maxBytes) {
            return senderId > 0 && isValidClientFrame(maxBytes);
        }
    }

    public static class RemoveGroupMemberRequest {
        private int conversationId;
        private int userId;

        public RemoveGroupMemberRequest() {}

        public RemoveGroupMemberRequest(int conversationId, int userId) {
            this.conversationId = conversationId;
            this.userId = userId;
        }

        public int getConversationId() { return conversationId; }
        public void setConversationId(int conversationId) { this.conversationId = conversationId; }
        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
    }

    public static class GroupConversationRequest {
        private String name;
        private List<Integer> memberIds;

        public GroupConversationRequest() {}

        public GroupConversationRequest(String name, List<Integer> memberIds) {
            this.name = name;
            this.memberIds = memberIds;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<Integer> getMemberIds() { return memberIds; }
        public void setMemberIds(List<Integer> memberIds) { this.memberIds = memberIds; }
    }
}
