package com.dituvippro.util;

import com.dituvippro.protocol.PacketType;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class NotificationDisplayPolicy {

    private final long deduplicationWindowMillis;
    private final Map<String, Long> displayedEvents = new HashMap<>();

    public NotificationDisplayPolicy(long deduplicationWindowMillis) {
        if (deduplicationWindowMillis < 0) {
            throw new IllegalArgumentException("Khoảng chống lặp không được âm");
        }
        this.deduplicationWindowMillis = deduplicationWindowMillis;
    }

    public boolean shouldToast(PacketType type, String activeView) {
        if (type == PacketType.NEW_MESSAGE) {
            return !"/fxml/chat.fxml".equals(activeView);
        }
        if (type == PacketType.NEW_NOTIFICATION) {
            return !"/fxml/notifications.fxml".equals(activeView);
        }
        return true;
    }

    public synchronized boolean isDuplicate(String eventKey, long nowMillis) {
        if (eventKey == null || eventKey.isBlank()) {
            return false;
        }

        Iterator<Map.Entry<String, Long>> iterator = displayedEvents.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Long> entry = iterator.next();
            if (nowMillis - entry.getValue() > deduplicationWindowMillis) {
                iterator.remove();
            }
        }

        Long lastDisplayed = displayedEvents.get(eventKey);
        if (lastDisplayed != null && nowMillis - lastDisplayed <= deduplicationWindowMillis) {
            return true;
        }

        displayedEvents.put(eventKey, nowMillis);
        return false;
    }
}
