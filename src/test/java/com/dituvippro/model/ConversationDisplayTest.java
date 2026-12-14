package com.dituvippro.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConversationDisplayTest {

    @Test
    void groupUsesItsNameAndMemberCount() {
        Conversation conversation = new Conversation();
        conversation.setType("GROUP");
        conversation.setName("Team Java");
        conversation.setMemberCount(4);

        assertTrue(conversation.isGroup());
        assertEquals("Team Java", conversation.getDisplayName());
        assertEquals("4 thành viên", conversation.getDisplayStatus());
    }

    @Test
    void directUsesOtherParticipant() {
        Conversation conversation = new Conversation();
        conversation.setOtherFullName("Đặng Công Tùng");
        conversation.setOtherOnline(true);

        assertFalse(conversation.isGroup());
        assertEquals("Đặng Công Tùng", conversation.getDisplayName());
        assertEquals("● Đang hoạt động", conversation.getDisplayStatus());
    }
}
