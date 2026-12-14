package com.dituvippro.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NotificationIdentityTest {

    @Test
    void equivalentNotificationsShareIdentityButDifferentReferencesDoNot() {
        assertEquals(
                NotificationIdentity.key(2, 1, "POST_LIKE", 9),
                NotificationIdentity.key(2, 1, "POST_LIKE", 9));
        assertNotEquals(
                NotificationIdentity.key(2, 1, "POST_LIKE", 9),
                NotificationIdentity.key(2, 1, "POST_LIKE", 10));
    }

    @Test
    void onlyPendingReceivedFriendRequestIsActionable() {
        assertTrue(NotificationIdentity.isFriendRequestActionable("FRIEND_REQUEST", "PENDING_RECEIVED"));
        assertFalse(NotificationIdentity.isFriendRequestActionable("FRIEND_REQUEST", "FRIENDS"));
        assertFalse(NotificationIdentity.isFriendRequestActionable("POST_LIKE", "PENDING_RECEIVED"));
    }
}
