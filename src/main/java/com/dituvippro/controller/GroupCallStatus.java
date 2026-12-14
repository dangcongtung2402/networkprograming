package com.dituvippro.controller;

public final class GroupCallStatus {
    private GroupCallStatus() {}

    public static String statusText(boolean connected, int seconds) {
        if (!connected) return "Đang chờ thành viên tham gia";
        int safeSeconds = Math.max(0, seconds);
        return String.format("Đang đàm thoại • %02d:%02d", safeSeconds / 60, safeSeconds % 60);
    }

    public static String participantText(int participantCount) {
        return Math.max(0, participantCount) + " người tham gia";
    }
}
