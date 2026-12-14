package com.dituvippro.database;

import com.dituvippro.model.Conversation;
import com.dituvippro.model.GroupMember;
import com.dituvippro.model.Message;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {
    private static volatile boolean conversationReadsReady;
    private static volatile boolean groupRolesReady;

    public MessageDAO() {
        ensureConversationReadsTable();
        ensureGroupRolesSchema();
    }

    private static synchronized void ensureGroupRolesSchema() {
        if (groupRolesReady) return;
        try (Connection conn = DBConnection.getConnection()) {
            boolean roleColumnExists;
            try (ResultSet columns = conn.getMetaData().getColumns(
                    conn.getCatalog(), null, "conversation_members", "role")) {
                roleColumnExists = columns.next();
            }
            if (!roleColumnExists) {
                try (Statement statement = conn.createStatement()) {
                    statement.executeUpdate("ALTER TABLE conversation_members " +
                            "ADD COLUMN role ENUM('OWNER','MEMBER') NOT NULL DEFAULT 'MEMBER' AFTER user_id");
                }
            }

            String normalizeOwners = "UPDATE conversation_members member " +
                    "JOIN conversations conversation ON conversation.id = member.conversation_id " +
                    "JOIN (SELECT grouped.conversation_id, " +
                    "COALESCE(MIN(CASE WHEN grouped.role = 'OWNER' THEN grouped.id END), MIN(grouped.id)) AS owner_membership_id " +
                    "FROM conversation_members grouped " +
                    "JOIN conversations groups_table ON groups_table.id = grouped.conversation_id " +
                    "WHERE groups_table.type = 'GROUP' GROUP BY grouped.conversation_id) chosen " +
                    "ON chosen.conversation_id = member.conversation_id " +
                    "SET member.role = CASE WHEN member.id = chosen.owner_membership_id THEN 'OWNER' ELSE 'MEMBER' END " +
                    "WHERE conversation.type = 'GROUP'";
            try (Statement statement = conn.createStatement()) {
                statement.executeUpdate(normalizeOwners);
            }
            groupRolesReady = true;
        } catch (SQLException e) {
            System.err.println("[MessageDAO] Không thể nâng cấp quyền nhóm: " + e.getMessage());
        }
    }

    private static synchronized void ensureConversationReadsTable() {
        if (conversationReadsReady) return;
        String sql = "CREATE TABLE IF NOT EXISTS conversation_reads (" +
                "conversation_id INT NOT NULL, user_id INT NOT NULL, last_read_message_id INT NOT NULL DEFAULT 0, " +
                "PRIMARY KEY (conversation_id, user_id), " +
                "FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE, " +
                "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE) " +
                "ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";
        try (Connection conn = DBConnection.getConnection(); Statement statement = conn.createStatement()) {
            statement.execute(sql);
            conversationReadsReady = true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Conversation> getConversationsForUser(int userId) {
        List<Conversation> list = new ArrayList<>();
        String sql = "SELECT c.id, c.type, c.name, c.avatar_path, m.content AS last_content, " +
                     "m.type AS last_type, m.created_at AS last_time, " +
                     "(SELECT COUNT(*) FROM messages unread WHERE unread.conversation_id = c.id " +
                     "AND unread.sender_id != ? AND unread.id > COALESCE((" +
                     "SELECT cr.last_read_message_id FROM conversation_reads cr " +
                     "WHERE cr.conversation_id = c.id AND cr.user_id = ?), 0)) AS unread_count, " +
                     "(SELECT COUNT(*) FROM conversation_members members WHERE members.conversation_id = c.id) AS member_count " +
                     "FROM conversations c " +
                     "JOIN conversation_members mine ON mine.conversation_id = c.id AND mine.user_id = ? " +
                     "LEFT JOIN messages m ON m.id = c.last_message_id " +
                     "ORDER BY c.updated_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Conversation conv = new Conversation();
                    conv.setId(rs.getInt("id"));
                    conv.setType(rs.getString("type"));
                    conv.setName(rs.getString("name"));
                    conv.setOtherAvatar(rs.getString("avatar_path"));
                    conv.setMemberCount(rs.getInt("member_count"));
                    if (!conv.isGroup()) populateOtherParticipant(conn, conv, userId);
                    conv.setLastMessage(rs.getString("last_content"));
                    conv.setLastMessageType(rs.getString("last_type"));
                    conv.setLastMessageTime(rs.getTimestamp("last_time"));
                    conv.setUnreadCount(rs.getInt("unread_count"));
                    list.add(conv);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private void populateOtherParticipant(Connection conn, Conversation conv, int currentUserId) throws SQLException {
        String sql = "SELECT u.id, u.full_name, u.username, u.avatar_path, u.status, u.last_seen " +
                "FROM conversation_members cm JOIN users u ON u.id = cm.user_id " +
                "WHERE cm.conversation_id = ? AND cm.user_id != ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conv.getId());
            ps.setInt(2, currentUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    conv.setOtherUserId(rs.getInt("id"));
                    conv.setOtherFullName(rs.getString("full_name"));
                    conv.setOtherUsername(rs.getString("username"));
                    conv.setOtherAvatar(rs.getString("avatar_path"));
                    conv.setOtherOnline("ONLINE".equalsIgnoreCase(rs.getString("status")));
                    conv.setOtherLastSeen(rs.getTimestamp("last_seen"));
                }
            }
        }
    }

    public int createGroupConversation(int creatorId, String name, List<Integer> memberIds) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            int conversationId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO conversations (type, name) VALUES ('GROUP', ?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("Không lấy được mã nhóm");
                    conversationId = rs.getInt(1);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO conversation_members (conversation_id, user_id, role) VALUES (?, ?, ?)")) {
                ps.setInt(1, conversationId);
                ps.setInt(2, creatorId);
                ps.setString(3, "OWNER");
                ps.addBatch();
                for (Integer memberId : memberIds) {
                    ps.setInt(1, conversationId);
                    ps.setInt(2, memberId);
                    ps.setString(3, "MEMBER");
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            conn.commit();
            return conversationId;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            return -1;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
        }
    }

    public boolean addGroupMember(int conversationId, int userId) {
        String sql = "INSERT IGNORE INTO conversation_members (conversation_id, user_id, role) VALUES (?, ?, 'MEMBER')";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<GroupMember> getGroupMembers(int conversationId) {
        List<GroupMember> members = new ArrayList<>();
        String sql = "SELECT u.id, u.full_name, u.username, u.avatar_path, u.status, IF(cm.is_admin,'ADMIN',cm.role) AS role " +
                "FROM conversation_members cm JOIN users u ON u.id = cm.user_id " +
                "WHERE cm.conversation_id = ? " +
                "ORDER BY CASE WHEN cm.role = 'OWNER' THEN 0 ELSE 1 END, cm.joined_at, cm.id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    members.add(new GroupMember(
                            rs.getInt("id"), rs.getString("full_name"), rs.getString("username"),
                            rs.getString("avatar_path"), rs.getString("role"),
                            "ONLINE".equalsIgnoreCase(rs.getString("status"))));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return members;
    }

    public String getGroupRole(int conversationId, int userId) {
        String sql = "SELECT IF(is_admin,'ADMIN',role) AS role FROM conversation_members WHERE conversation_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("role") : null;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean removeGroupMemberAsOwner(int conversationId, int actorId, int targetId) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            try(var lock=conn.prepareStatement("UPDATE conversations SET invite_code=NULL,invite_until=NULL WHERE id=?")){
                lock.setInt(1,conversationId);
                lock.executeUpdate();
            }
            String deleteMember = "DELETE target FROM conversation_members target " +
                    "JOIN conversation_members actor ON actor.conversation_id = target.conversation_id " +
                    "JOIN conversations conversation ON conversation.id = target.conversation_id " +
                    "WHERE target.conversation_id = ? AND target.user_id = ? " +
                    "AND actor.user_id = ? AND (actor.role = 'OWNER' OR (actor.is_admin=1 AND target.is_admin=0)) " +
                    "AND target.role = 'MEMBER' AND conversation.type = 'GROUP'";
            int removed;
            try (PreparedStatement ps = conn.prepareStatement(deleteMember)) {
                ps.setInt(1, conversationId);
                ps.setInt(2, targetId);
                ps.setInt(3, actorId);
                removed = ps.executeUpdate();
            }
            if (removed == 0) {
                conn.rollback();
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM conversation_reads WHERE conversation_id = ? AND user_id = ?")) {
                ps.setInt(1, conversationId);
                ps.setInt(2, targetId);
                ps.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ignored) {}
            e.printStackTrace();
            return false;
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
        }
    }

    public boolean isGroupConversation(int conversationId) {
        String sql = "SELECT 1 FROM conversations WHERE id = ? AND type = 'GROUP'";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean isMember(int conversationId, int userId) {
        String sql = "SELECT 1 FROM conversation_members WHERE conversation_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Integer> getParticipantIds(int conversationId) {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT user_id FROM conversation_members WHERE conversation_id = ?";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ids;
    }

    public int getOrCreateDirectConversation(int user1Id, int user2Id) {
        // Tìm cuộc trò chuyện 1-1 đã tồn tại
        String findSql = "SELECT cm1.conversation_id FROM conversation_members cm1 " +
                         "JOIN conversation_members cm2 ON cm1.conversation_id = cm2.conversation_id " +
                         "JOIN conversations c ON c.id = cm1.conversation_id " +
                         "WHERE c.type = 'DIRECT' AND cm1.user_id = ? AND cm2.user_id = ? LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setInt(1, user1Id);
            ps.setInt(2, user2Id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            // Nếu chưa có, tạo mới
            String insertConv = "INSERT INTO conversations (type) VALUES ('DIRECT')";
            try (PreparedStatement insertPs = conn.prepareStatement(insertConv, Statement.RETURN_GENERATED_KEYS)) {
                insertPs.executeUpdate();
                try (ResultSet genRs = insertPs.getGeneratedKeys()) {
                    if (genRs.next()) {
                        int convId = genRs.getInt(1);
                        String insertMember = "INSERT INTO conversation_members (conversation_id, user_id) VALUES (?, ?), (?, ?)";
                        try (PreparedStatement memPs = conn.prepareStatement(insertMember)) {
                            memPs.setInt(1, convId);
                            memPs.setInt(2, user1Id);
                            memPs.setInt(3, convId);
                            memPs.setInt(4, user2Id);
                            memPs.executeUpdate();
                        }
                        return convId;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public List<Message> getMessages(int conversationId,int limit){return getMessages(conversationId,limit,Integer.MAX_VALUE);}
    public List<Message> getMessages(int conversationId, int limit,int before) {
        return queryMessages(conversationId,limit,before,"");
    }
    List<Message> queryMessages(int conversationId,int limit,int before,String filter) {
        List<Message> list = new ArrayList<>();
        String sql = "SELECT m.*, u.full_name, u.username, u.avatar_path, " +
                     "f.original_name, f.file_size,(SELECT GROUP_CONCAT(mr.emoji ORDER BY mr.emoji SEPARATOR '') FROM message_reactions mr WHERE mr.message_id=m.id) reactions " +
                     "FROM messages m " +
                     "JOIN users u ON m.sender_id = u.id " +
                     "LEFT JOIN files f ON m.file_id = f.id " +
                     "WHERE m.conversation_id = ? " +
                     "AND m.id<? "+filter+" ORDER BY m.id DESC LIMIT ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2,before);ps.setInt(3,limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Message m = new Message();
                    m.setId(rs.getInt("id"));
                    m.setConversationId(rs.getInt("conversation_id"));
                    m.setSenderId(rs.getInt("sender_id"));
                    m.setSenderFullName(rs.getString("full_name"));
                    m.setSenderUsername(rs.getString("username"));
                    m.setSenderAvatar(rs.getString("avatar_path"));
                    m.setType(rs.getString("type"));
                    m.reactions=rs.getString("reactions");
                    m.edited=rs.getBoolean("edited");m.pinned=rs.getBoolean("pinned");m.recalled=rs.getBoolean("recalled");
                    m.setContent(rs.getString("content"));
                    int fid = rs.getInt("file_id");
                    if (!rs.wasNull()) {
                        m.setFileId(fid);
                        m.setFileName(rs.getString("original_name"));
                        m.setFileSize(rs.getLong("file_size"));
                    }
                    m.setStatus(rs.getString("status"));
                    m.setCreatedAt(rs.getTimestamp("created_at"));
                    list.addFirst(m);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean saveMessage(Message msg) {
        String sql = "INSERT INTO messages (conversation_id, sender_id, type, content, file_id, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, msg.getConversationId());
            ps.setInt(2, msg.getSenderId());
            ps.setString(3, msg.getType());
            ps.setString(4, msg.getContent());
            if (msg.getFileId() != null) {
                ps.setInt(5, msg.getFileId());
            } else {
                ps.setNull(5, Types.INTEGER);
            }
            ps.setString(6, msg.getStatus() != null ? msg.getStatus() : "SENT");

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        msg.setId(rs.getInt(1));
                    }
                }
                // Cập nhật last_message_id vào bảng conversations
                String updateConv = "UPDATE conversations SET last_message_id = ?, updated_at = NOW() WHERE id = ?";
                try (PreparedStatement uPs = conn.prepareStatement(updateConv)) {
                    uPs.setInt(1, msg.getId());
                    uPs.setInt(2, msg.getConversationId());
                    uPs.executeUpdate();
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void markMessagesAsSeen(int conversationId, int currentUserId) {
        String readSql = "INSERT INTO conversation_reads (conversation_id, user_id, last_read_message_id) " +
                "SELECT ?, ?, COALESCE(MAX(id), 0) FROM messages WHERE conversation_id = ? " +
                "ON DUPLICATE KEY UPDATE last_read_message_id = VALUES(last_read_message_id)";
        String sql = "UPDATE messages SET status = 'SEEN' WHERE conversation_id = ? AND sender_id != ? AND status != 'SEEN'";
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement readPs = conn.prepareStatement(readSql)) {
                readPs.setInt(1, conversationId);
                readPs.setInt(2, currentUserId);
                readPs.setInt(3, conversationId);
                readPs.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, conversationId);
                ps.setInt(2, currentUserId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public int getOtherParticipant(int conversationId, int currentUserId) {
        String sql = "SELECT user_id FROM conversation_members WHERE conversation_id = ? AND user_id != ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, currentUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public int getUnreadCount(int userId) {
        String sql = "SELECT COUNT(*) FROM messages m " +
                     "JOIN conversation_members cm ON cm.conversation_id = m.conversation_id " +
                     "LEFT JOIN conversation_reads cr ON cr.conversation_id = m.conversation_id AND cr.user_id = cm.user_id " +
                     "WHERE cm.user_id = ? AND cm.muted=0 AND m.sender_id != ? " +
                     "AND m.id > COALESCE(cr.last_read_message_id, 0)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
