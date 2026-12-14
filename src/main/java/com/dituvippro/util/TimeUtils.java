package com.dituvippro.util;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Tiện ích định dạng thời gian thân thiện (Relative Time) cho giao diện mạng xã hội.
 */
public class TimeUtils {

    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm");
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    public static String formatRelativeTime(Timestamp timestamp) {
        if (timestamp == null) return "Vừa xong";
        long diff = System.currentTimeMillis() - timestamp.getTime();

        long seconds = diff / 1000;
        if (seconds < 60) {
            return "Vừa xong";
        }

        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + " phút trước";
        }

        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " giờ trước";
        }

        long days = hours / 24;
        if (days < 7) {
            return days + " ngày trước";
        }

        return DATE_FORMAT.format(new Date(timestamp.getTime()));
    }

    public static String formatTimeOnly(Timestamp timestamp) {
        if (timestamp == null) return "";
        return TIME_FORMAT.format(new Date(timestamp.getTime()));
    }

    public static String formatLastSeen(Timestamp lastSeen, String status) {
        if ("ONLINE".equalsIgnoreCase(status)) {
            return "Đang hoạt động";
        }
        if (lastSeen == null) return "Ngoại tuyến";
        return "Hoạt động " + formatRelativeTime(lastSeen);
    }
}
