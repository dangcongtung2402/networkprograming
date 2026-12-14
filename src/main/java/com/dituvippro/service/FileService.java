package com.dituvippro.service;

import com.dituvippro.database.FileDAO;
import com.dituvippro.model.FileInfo;
import com.dituvippro.util.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class FileService {
    private static final String BASE_STORAGE_DIR = "server-data";
    private static final String POSTS_STORAGE_DIR = "server-data/posts";
    private static final String CHAT_STORAGE_DIR = "server-data/chat";
    private static final String AVATAR_STORAGE_DIR = "server-data/avatars";

    private final FileDAO fileDAO;

    public FileService() {
        this.fileDAO = new FileDAO();
        FileUtils.ensureDirectoryExists(BASE_STORAGE_DIR);
        FileUtils.ensureDirectoryExists(POSTS_STORAGE_DIR);
        FileUtils.ensureDirectoryExists(CHAT_STORAGE_DIR);
        FileUtils.ensureDirectoryExists(AVATAR_STORAGE_DIR);
    }

    /**
     * Lưu file từ mảng bytes nhận được qua TCP
     */
    public FileInfo saveUploadedBytes(byte[] fileBytes, String originalFileName, int uploaderId, boolean isPostMedia) throws IOException {
        String uniqueName = FileUtils.generateUniqueFileName(originalFileName);
        String targetDir = isPostMedia ? POSTS_STORAGE_DIR : CHAT_STORAGE_DIR;
        String fullPath = targetDir + "/" + uniqueName;

        File targetFile = new File(fullPath);
        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            fos.write(fileBytes);
        }

        String mime = FileUtils.getMimeType(originalFileName);
        FileInfo info = new FileInfo(0, originalFileName, uniqueName, fullPath, fileBytes.length, mime, uploaderId);
        int fileId = fileDAO.saveFileRecord(info);
        info.setId(fileId);

        return info;
    }

    public FileInfo getFileInfo(int fileId) {
        return fileDAO.getFileById(fileId);
    }

    public byte[] readFileBytes(String relativePath) throws IOException {
        return Files.readAllBytes(Paths.get(relativePath));
    }

    public byte[] readPostImageBytes(String storedPath) throws IOException {
        if (storedPath == null || storedPath.isBlank()) {
            throw new IOException("Bài viết không có ảnh");
        }

        Path postRoot = Paths.get(POSTS_STORAGE_DIR).toAbsolutePath().normalize();
        Path requested = Paths.get(storedPath).toAbsolutePath().normalize();
        if (!requested.startsWith(postRoot)) {
            throw new SecurityException("Đường dẫn ảnh nằm ngoài vùng lưu trữ bài viết");
        }
        return Files.readAllBytes(requested);
    }

    public String saveAvatarBytes(byte[] bytes, String originalFileName, int userId) throws IOException {
        AvatarValidator.validate(originalFileName, bytes);
        String uniqueName = userId + "-" + FileUtils.generateUniqueFileName(originalFileName);
        Path avatarRoot = Paths.get(AVATAR_STORAGE_DIR).toAbsolutePath().normalize();
        Path target = avatarRoot.resolve(uniqueName).normalize();
        Files.write(target, bytes);
        return Paths.get(AVATAR_STORAGE_DIR, uniqueName).toString().replace('\\', '/');
    }

    public byte[] readAvatarBytes(String storedPath) throws IOException {
        if (storedPath == null || storedPath.isBlank() || "default_avatar.png".equals(storedPath)) {
            throw new IOException("Người dùng chưa có ảnh đại diện riêng");
        }
        Path avatarRoot = Paths.get(AVATAR_STORAGE_DIR).toAbsolutePath().normalize();
        Path requested = Paths.get(storedPath).toAbsolutePath().normalize();
        if (!requested.startsWith(avatarRoot)) {
            throw new SecurityException("Đường dẫn ảnh đại diện không hợp lệ");
        }
        return Files.readAllBytes(requested);
    }
}
