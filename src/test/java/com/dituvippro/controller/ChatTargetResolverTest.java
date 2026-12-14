package com.dituvippro.controller;

import com.dituvippro.model.Conversation;
import com.dituvippro.model.User;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ChatTargetResolverTest {

    @Test
    void returnsExistingConversationForTargetUser() {
        User target = user(9, "Lan", "lan", true);
        Conversation other = conversation(4, 7);
        Conversation expected = conversation(8, 9);

        Conversation actual = ChatTargetResolver.resolve(target, new Conversation[]{other, expected});

        assertSame(expected, actual);
    }

    @Test
    void createsDraftConversationWhenTargetHasNoHistory() {
        User target = user(9, "Lan", "lan", true);

        Conversation actual = ChatTargetResolver.resolve(target, new Conversation[0]);

        assertEquals(0, actual.getId());
        assertEquals("DIRECT", actual.getType());
        assertEquals(9, actual.getOtherUserId());
        assertEquals("Lan", actual.getOtherFullName());
        assertEquals("lan", actual.getOtherUsername());
        assertEquals(true, actual.isOtherOnline());
    }

    @Test
    void findsTheFreshConversationSummaryAfterARealtimeGroupUpdate() {
        Conversation other = conversation(4, 7);
        Conversation updatedGroup = conversation(8, 0);
        updatedGroup.setType("GROUP");
        updatedGroup.setMemberCount(4);

        Conversation actual = findById(8, new Conversation[]{other, updatedGroup});

        assertSame(updatedGroup, actual);
        assertEquals(4, actual.getMemberCount());
    }

    private static Conversation findById(int conversationId, Conversation[] conversations) {
        try {
            Method method = ChatTargetResolver.class.getDeclaredMethod(
                    "findById", int.class, Conversation[].class);
            return (Conversation) method.invoke(null, conversationId, conversations);
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }

    private static User user(int id, String fullName, String username, boolean online) {
        User user = new User();
        user.setId(id);
        user.setFullName(fullName);
        user.setUsername(username);
        user.setStatus(online ? "ONLINE" : "OFFLINE");
        return user;
    }

    private static Conversation conversation(int id, int otherUserId) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setOtherUserId(otherUserId);
        return conversation;
    }
}
