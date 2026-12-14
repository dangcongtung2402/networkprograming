package com.dituvippro.service;

import java.util.Locale;

public final class AvatarValidator {
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private AvatarValidator() {}

    public static void validate(String fileName, byte[] bytes) {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new IllegalArgumentException("Ảnh đại diện phải nhỏ hơn hoặc bằng 5MB.");
        }
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        boolean pngName = lower.endsWith(".png");
        boolean jpegName = lower.endsWith(".jpg") || lower.endsWith(".jpeg");
        boolean pngSignature = bytes.length >= 4
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50
                && bytes[2] == 0x4E && bytes[3] == 0x47;
        boolean jpegSignature = bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
        if (!((pngName && pngSignature) || (jpegName && jpegSignature))) {
            throw new IllegalArgumentException("Chỉ chấp nhận ảnh PNG hoặc JPEG hợp lệ.");
        }
    }
}
