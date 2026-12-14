package com.dituvippro.database;

import com.dituvippro.model.FileInfo;

import java.sql.*;

public class FileDAO {

    public int saveFileRecord(FileInfo fileInfo) {
        String sql = "INSERT INTO files (original_name, stored_name, file_path, file_size, mime_type, uploader_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fileInfo.getOriginalName());
            ps.setString(2, fileInfo.getStoredName());
            ps.setString(3, fileInfo.getFilePath());
            ps.setLong(4, fileInfo.getFileSize());
            ps.setString(5, fileInfo.getMimeType());
            ps.setInt(6, fileInfo.getUploaderId());

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    fileInfo.setId(id);
                    return id;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public FileInfo getFileById(int id) {
        String sql = "SELECT * FROM files WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    FileInfo f = new FileInfo();
                    f.setId(rs.getInt("id"));
                    f.setOriginalName(rs.getString("original_name"));
                    f.setStoredName(rs.getString("stored_name"));
                    f.setFilePath(rs.getString("file_path"));
                    f.setFileSize(rs.getLong("file_size"));
                    f.setMimeType(rs.getString("mime_type"));
                    f.setUploaderId(rs.getInt("uploader_id"));
                    f.setCreatedAt(rs.getTimestamp("created_at"));
                    return f;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
