package com.dituvippro.util;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.util.UUID;

/**
 * Xử lý lưu trữ file, đọc ghi luồng nhị phân TCP, tính toán dung lượng.
 */
public class FileUtils {

    public static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    public static final long MAX_FILE_SIZE = 25 * 1024 * 1024;  // 25MB
    public static final long MAX_VOICE_SIZE = 10 * 1024 * 1024; // 10MB

    public static void validateAttachment(String type, long size) {
        if (size <= 0) throw new IllegalArgumentException("Tệp đính kèm đang trống.");
        long limit;
        if ("IMAGE".equalsIgnoreCase(type)) limit = MAX_IMAGE_SIZE;
        else if ("VOICE".equalsIgnoreCase(type)) limit = MAX_VOICE_SIZE;
        else limit = MAX_FILE_SIZE;
        if (size > limit) {
            throw new IllegalArgumentException("Tệp vượt quá dung lượng cho phép: " + formatFileSize(limit));
        }
    }

    /**
     * Định dạng kích thước file sang KB, MB dễ đọc
     */
    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[] { "B", "KB", "MB", "GB" };
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return new DecimalFormat("#,##0.#").format(bytes / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }

    /**
     * Lấy đuôi mở rộng file (.png, .docx, .zip)
     */
    public static String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "";
        return fileName.substring(fileName.lastIndexOf(".")).toLowerCase();
    }

    /**
     * Sinh tên file ngẫu nhiên UUID để tránh trùng lặp
     */
    public static String generateUniqueFileName(String originalFileName) {
        String ext = getFileExtension(originalFileName);
        return UUID.randomUUID().toString() + ext;
    }

    /**
     * Đảm bảo thư mục tồn tại
     */
    public static void ensureDirectoryExists(String dirPath) {
        try {
            Path path = Paths.get(dirPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        } catch (IOException e) {
            System.err.println("Không thể tạo thư mục: " + dirPath + " - " + e.getMessage());
        }
    }

    /**
     * Xác định kiểu MIME
     */
    public static String getMimeType(String fileName) {
        String ext = getFileExtension(fileName);
        switch (ext) {
            case ".mp4": return "video/mp4";
            case ".jpg":
            case ".jpeg":
                return "image/jpeg";
            case ".png":
                return "image/png";
            case ".gif":
                return "image/gif";
            case ".pdf":
                return "application/pdf";
            case ".docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case ".zip":
                return "application/zip";
            case ".mp3":
                return "audio/mpeg";
            case ".wav":
                return "audio/wav";
            case ".txt":
                return "text/plain";
            default:
                return "application/octet-stream";
        }
    }
}
