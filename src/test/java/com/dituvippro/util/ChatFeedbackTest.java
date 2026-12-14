package com.dituvippro.util;

import org.junit.jupiter.api.Test;
import com.dituvippro.model.Message;
import static org.junit.jupiter.api.Assertions.*;

class ChatFeedbackTest {
    @Test void emojiAndText(){
        assertTrue(ChatFeedback.emojiOnly("👍 ❤️ 😀"));
        assertFalse(ChatFeedback.emojiOnly("OK 👍"));
        assertFalse(ChatFeedback.emojiOnly(" "));
        assertEquals("😂".repeat(55)+"…",ChatFeedback.shorten("😂".repeat(70)));
    }
    @Test void describesEachAction(){
        Message m=new Message();
        m.setType("FILE");m.setFileName("do-an.pdf");
        assertEquals("đã gửi tệp do-an.pdf",ChatFeedback.action(m));
        m.setType("VOICE");assertEquals("đã gửi tin nhắn thoại",ChatFeedback.action(m));
        m.setType("IMAGE");assertEquals("đã gửi ảnh",ChatFeedback.action(m));
        assertEquals("đã đổi ảnh nhóm",ChatFeedback.groupAction("avatar"));
    }
}
