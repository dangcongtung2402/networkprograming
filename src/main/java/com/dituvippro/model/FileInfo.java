package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class FileInfo implements Serializable {
    private int id;
    private String originalName;
    private String storedName;
    private String filePath;
    private long fileSize;
    private String mimeType;
    private int uploaderId;
    private Timestamp createdAt;

    public FileInfo() {}

    public FileInfo(int id, String originalName, String storedName, String filePath, long fileSize, String mimeType, int uploaderId) {
        this.id = id;
        this.originalName = originalName;
        this.storedName = storedName;
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.mimeType = mimeType;
        this.uploaderId = uploaderId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public int getUploaderId() { return uploaderId; }
    public void setUploaderId(int uploaderId) { this.uploaderId = uploaderId; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
