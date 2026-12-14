package com.dituvippro.util;

public final class NotificationIdentity {
    private NotificationIdentity() {}

    public static String key(int userId, int senderId, String type, Integer referenceId) {
        return userId + ":" + senderId + ":" + String.valueOf(type) + ":" + String.valueOf(referenceId);
    }

    public static boolean isFriendRequestActionable(String type, String relationshipStatus) {
        return "FRIEND_REQUEST".equals(type) && "PENDING_RECEIVED".equals(relationshipStatus);
    }
}
