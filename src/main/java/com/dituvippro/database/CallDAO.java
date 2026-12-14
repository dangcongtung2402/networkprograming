package com.dituvippro.database;

import com.dituvippro.model.Call;

import java.sql.*;

public class CallDAO {

    public int createCall(int callerId, int receiverId) {
        String sql = "INSERT INTO calls (caller_id, receiver_id, status, started_at) VALUES (?, ?, 'CALLING', NOW())";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, callerId);
            ps.setInt(2, receiverId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public void updateCallStatus(int callId, String status, int duration) {
        String sql = "UPDATE calls SET status = ?, duration = ?, " +
                "ended_at = CASE WHEN ? IN ('REJECTED', 'MISSED', 'ENDED') THEN NOW() ELSE ended_at END WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, duration);
            ps.setString(3, status);
            ps.setInt(4, callId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean hasParticipants(int callId, int userId, int peerId) {
        String sql = "SELECT 1 FROM calls WHERE id = ? AND " +
                "((caller_id = ? AND receiver_id = ?) OR (caller_id = ? AND receiver_id = ?))";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, callId);
            ps.setInt(2, userId);
            ps.setInt(3, peerId);
            ps.setInt(4, peerId);
            ps.setInt(5, userId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
