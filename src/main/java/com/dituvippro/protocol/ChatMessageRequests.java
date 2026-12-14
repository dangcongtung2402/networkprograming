package com.dituvippro.protocol;

import java.util.Base64;

public final class ChatMessageRequests {
    private ChatMessageRequests() {}

    public static Request.SendMessageRequest voice(int conversationId, int receiverId,
                                                   byte[] wavBytes, long durationMillis) {
        if (wavBytes == null || wavBytes.length == 0) {
            throw new IllegalArgumentException("Tin nhắn thoại không có dữ liệu.");
        }
        long totalSeconds = Math.max(1, durationMillis / 1_000);
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;

        Request.SendMessageRequest request = new Request.SendMessageRequest();
        request.setConversationId(conversationId);
        request.setReceiverId(receiverId);
        request.setType("VOICE");
        request.setContent(String.format("Tin nhắn thoại (%d:%02d)", minutes, seconds));
        request.setFileName("voice-message.wav");
        request.setFileSize(wavBytes.length);
        request.setFileData(Base64.getEncoder().encodeToString(wavBytes));
        return request;
    }
}
