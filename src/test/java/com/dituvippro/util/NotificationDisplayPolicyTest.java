package com.dituvippro.util;

import com.dituvippro.protocol.PacketType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationDisplayPolicyTest {

    @Test
    void suppressesToastOnItsDestinationView() {
        NotificationDisplayPolicy policy = new NotificationDisplayPolicy(3_000);

        assertFalse(policy.shouldToast(PacketType.NEW_MESSAGE, "/fxml/chat.fxml"));
        assertFalse(policy.shouldToast(PacketType.NEW_NOTIFICATION, "/fxml/notifications.fxml"));
        assertTrue(policy.shouldToast(PacketType.NEW_MESSAGE, "/fxml/feed.fxml"));
        assertTrue(policy.shouldToast(PacketType.NEW_NOTIFICATION, "/fxml/friends.fxml"));
    }

    @Test
    void suppressesOnlyTheSameEventInsideTheDeduplicationWindow() {
        NotificationDisplayPolicy policy = new NotificationDisplayPolicy(3_000);

        assertFalse(policy.isDuplicate("message:42", 1_000));
        assertTrue(policy.isDuplicate("message:42", 2_000));
        assertFalse(policy.isDuplicate("message:43", 2_000));
        assertFalse(policy.isDuplicate("message:42", 4_001));
    }
}
