package com.dituvippro.database;

import com.dituvippro.model.Notification;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public List<Notification> getNotificationsForUser(int userId) {
        List<Notification> list = new ArrayList<>();
        String sql = "SELECT n.*, u.full_name, u.avatar_path " +
                     "FROM notifications n " +
                     "JOIN users u ON n.sender_id = u.id " +
                     "WHERE n.user_id = ? AND n.id IN (" +
                     "SELECT MAX(n2.id) FROM notifications n2 WHERE n2.user_id = ? " +
                     "GROUP BY n2.sender_id, n2.type, COALESCE(n2.reference_id, -1)) " +
                     "ORDER BY n.created_at DESC LIMIT 40";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getInt("id"));
                    n.setUserId(rs.getInt("user_id"));
                    n.setSenderId(rs.getInt("sender_id"));
                    n.setSenderFullName(rs.getString("full_name"));
                    n.setSenderAvatar(rs.getString("avatar_path"));
                    n.setType(rs.getString("type"));
                    n.setContent(rs.getString("content"));
                    int refId = rs.getInt("reference_id");
                    if (!rs.wasNull()) {
                        n.setReferenceId(refId);
                    }
                    n.setRead(rs.getBoolean("is_read"));
                    n.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(n);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean createNotification(Notification n) {
        String find = "SELECT id FROM notifications WHERE user_id = ? AND sender_id = ? AND type = ? " +
                "AND reference_id <=> ? ORDER BY id DESC LIMIT 1";
        String update = "UPDATE notifications SET content = ?, is_read = FALSE, created_at = NOW() WHERE id = ?";
        String insert = "INSERT INTO notifications (user_id, sender_id, type, content, reference_id, is_read) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(find)) {
                ps.setInt(1, n.getUserId());
                ps.setInt(2, n.getSenderId());
                ps.setString(3, n.getType());
                if (n.getReferenceId() != null) ps.setInt(4, n.getReferenceId());
                else ps.setNull(4, Types.INTEGER);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int existingId = rs.getInt(1);
                        try (PreparedStatement updatePs = conn.prepareStatement(update)) {
                            updatePs.setString(1, n.getContent());
                            updatePs.setInt(2, existingId);
                            updatePs.executeUpdate();
                        }
                        n.setId(existingId);
                        n.setRead(false);
                        return true;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, n.getUserId());
            ps.setInt(2, n.getSenderId());
            ps.setString(3, n.getType());
            ps.setString(4, n.getContent());
            if (n.getReferenceId() != null) {
                ps.setInt(5, n.getReferenceId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setBoolean(6, n.isRead());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        n.setId(rs.getInt(1));
                    }
                }
                return true;
            }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void markAsRead(int notificationId, int userId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void markAllAsRead(int userId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public int getUnreadCount(int userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
