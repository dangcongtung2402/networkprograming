package com.dituvippro.database;

import com.dituvippro.model.FriendRequest;
import com.dituvippro.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FriendDAO {

    public String getRelationshipStatus(int currentUserId, int targetUserId) {
        if (currentUserId == targetUserId) return "SELF";

        try (Connection conn = DBConnection.getConnection()) {
            // Check if already friends
            String sqlFriend = "SELECT status FROM friendships WHERE (user1_id = ? AND user2_id = ?) OR (user1_id = ? AND user2_id = ?)";
            try (PreparedStatement ps = conn.prepareStatement(sqlFriend)) {
                ps.setInt(1, currentUserId);
                ps.setInt(2, targetUserId);
                ps.setInt(3, targetUserId);
                ps.setInt(4, currentUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getString("status"); // FRIENDS or BLOCKED
                    }
                }
            }

            // Check pending friend requests
            String sqlReq = "SELECT sender_id, receiver_id FROM friend_requests " +
                    "WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)) " +
                    "AND status = 'PENDING'";
            try (PreparedStatement ps = conn.prepareStatement(sqlReq)) {
                ps.setInt(1, currentUserId);
                ps.setInt(2, targetUserId);
                ps.setInt(3, targetUserId);
                ps.setInt(4, currentUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int sender = rs.getInt("sender_id");
                        return (sender == currentUserId) ? "PENDING_SENT" : "PENDING_RECEIVED";
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "NONE";
    }

    public boolean sendFriendRequest(int senderId, int receiverId) {
        String sql = "INSERT INTO friend_requests (sender_id, receiver_id, status) VALUES (?, ?, 'PENDING') " +
                     "ON DUPLICATE KEY UPDATE status = 'PENDING', created_at = NOW()";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean acceptFriendRequest(int senderId, int receiverId) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // Update request status
            String updateReq = "UPDATE friend_requests SET status = 'ACCEPTED' WHERE sender_id = ? AND receiver_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateReq)) {
                ps.setInt(1, senderId);
                ps.setInt(2, receiverId);
                if (ps.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // Insert into friendships (u1 < u2 to keep consistency)
            int u1 = Math.min(senderId, receiverId);
            int u2 = Math.max(senderId, receiverId);
            String insertFriend = "INSERT IGNORE INTO friendships (user1_id, user2_id, status) VALUES (?, ?, 'FRIENDS')";
            try (PreparedStatement ps = conn.prepareStatement(insertFriend)) {
                ps.setInt(1, u1);
                ps.setInt(2, u2);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
        return false;
    }

    public boolean rejectFriendRequest(int senderId, int receiverId) {
        String sql = "UPDATE friend_requests SET status = 'REJECTED' WHERE sender_id = ? AND receiver_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean removeFriend(int currentUserId, int targetUserId) {
        int u1 = Math.min(currentUserId, targetUserId);
        int u2 = Math.max(currentUserId, targetUserId);
        String sql = "DELETE FROM friendships WHERE user1_id = ? AND user2_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, u1);
            ps.setInt(2, u2);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<FriendRequest> getPendingReceivedRequests(int userId) {
        List<FriendRequest> list = new ArrayList<>();
        String sql = "SELECT fr.*, u.full_name, u.username, u.avatar_path " +
                     "FROM friend_requests fr " +
                     "JOIN users u ON fr.sender_id = u.id " +
                     "WHERE fr.receiver_id = ? AND fr.status = 'PENDING' ORDER BY fr.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FriendRequest req = new FriendRequest();
                    req.setId(rs.getInt("id"));
                    req.setSenderId(rs.getInt("sender_id"));
                    req.setReceiverId(rs.getInt("receiver_id"));
                    req.setSenderFullName(rs.getString("full_name"));
                    req.setSenderUsername(rs.getString("username"));
                    req.setSenderAvatar(rs.getString("avatar_path"));
                    req.setStatus(rs.getString("status"));
                    req.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(req);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<FriendRequest> getPendingSentRequests(int userId) {
        List<FriendRequest> list = new ArrayList<>();
        String sql = "SELECT fr.*, u.full_name, u.username, u.avatar_path " +
                     "FROM friend_requests fr " +
                     "JOIN users u ON fr.receiver_id = u.id " +
                     "WHERE fr.sender_id = ? AND fr.status = 'PENDING' ORDER BY fr.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FriendRequest req = new FriendRequest();
                    req.setId(rs.getInt("id"));
                    req.setSenderId(rs.getInt("sender_id"));
                    req.setReceiverId(rs.getInt("receiver_id"));
                    req.setReceiverFullName(rs.getString("full_name"));
                    req.setReceiverUsername(rs.getString("username"));
                    req.setReceiverAvatar(rs.getString("avatar_path"));
                    req.setStatus(rs.getString("status"));
                    req.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(req);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<User> getFriends(int userId) {
        List<User> friends = new ArrayList<>();
        String sql = "SELECT u.* FROM users u " +
                     "JOIN friendships f ON (f.user1_id = u.id AND f.user2_id = ?) " +
                     "                   OR (f.user2_id = u.id AND f.user1_id = ?) " +
                     "WHERE f.status = 'FRIENDS' ORDER BY u.full_name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setUsername(rs.getString("username"));
                    user.setFullName(rs.getString("full_name"));
                    user.setBio(rs.getString("bio"));
                    user.setAvatarPath(rs.getString("avatar_path"));
                    user.setStatus(rs.getString("status"));
                    user.setLastSeen(rs.getTimestamp("last_seen"));
                    user.setRelationshipStatus("FRIENDS");
                    friends.add(user);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return friends;
    }

    public boolean areFriends(int user1Id, int user2Id) {
        int first = Math.min(user1Id, user2Id);
        int second = Math.max(user1Id, user2Id);
        String sql = "SELECT 1 FROM friendships WHERE user1_id = ? AND user2_id = ? AND status = 'FRIENDS'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, first);
            ps.setInt(2, second);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
