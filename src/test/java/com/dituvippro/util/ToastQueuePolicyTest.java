package com.dituvippro.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToastQueuePolicyTest {

    @Test
    void queuesDistinctToastsInOrderAndSuppressesAnImmediateDuplicate() {
        ToastQueuePolicy queue = new ToastQueuePolicy(3_000);

        assertTrue(queue.offer("Đã gửi", false, 1_000));
        assertFalse(queue.offer("Đã gửi", false, 1_500));
        assertTrue(queue.offer("Có tin nhắn mới", false, 1_600));

        assertEquals("Đã gửi", queue.poll().message());
        assertEquals("Có tin nhắn mới", queue.poll().message());
        assertTrue(queue.isEmpty());
    }

    @Test
    void allowsTheSameToastAgainAfterTheDeduplicationWindow() {
        ToastQueuePolicy queue = new ToastQueuePolicy(3_000);

        assertTrue(queue.offer("Mất kết nối", true, 1_000));
        queue.poll();
        assertTrue(queue.offer("Mất kết nối", true, 4_001));
    }

    @Test
    void preservesDistinctEventsThatHaveTheSameMessage() {
        ToastQueuePolicy queue = new ToastQueuePolicy(3_000);

        assertTrue(queue.offer("event-1", "Cùng nội dung", false, 1_000));
        assertTrue(queue.offer("event-2", "Cùng nội dung", false, 1_100));

        assertEquals("Cùng nội dung", queue.poll().message());
        assertEquals("Cùng nội dung", queue.poll().message());
    }
}
