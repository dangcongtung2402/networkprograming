package com.dituvippro.util;

import java.util.ArrayDeque;
import java.util.Queue;

public class ToastQueuePolicy {

    public record ToastRequest(String eventKey, String message, boolean error) {}

    private final NotificationDisplayPolicy deduplicationPolicy;
    private final Queue<ToastRequest> queue = new ArrayDeque<>();

    public ToastQueuePolicy(long deduplicationWindowMillis) {
        this.deduplicationPolicy = new NotificationDisplayPolicy(deduplicationWindowMillis);
    }

    public synchronized boolean offer(String message, boolean error, long nowMillis) {
        return offer((error ? "error:" : "info:") + message, message, error, nowMillis);
    }

    public synchronized boolean offer(String eventKey, String message, boolean error, long nowMillis) {
        if (message == null || message.isBlank()
                || deduplicationPolicy.isDuplicate(eventKey, nowMillis)) {
            return false;
        }
        queue.offer(new ToastRequest(eventKey, message, error));
        return true;
    }

    public synchronized ToastRequest poll() {
        return queue.poll();
    }

    public synchronized boolean isEmpty() {
        return queue.isEmpty();
    }
}
