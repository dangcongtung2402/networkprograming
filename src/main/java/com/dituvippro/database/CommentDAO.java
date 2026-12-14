package com.dituvippro.database;

import com.dituvippro.model.Comment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CommentDAO {

    public List<Comment> getCommentsByPostId(int postId,int viewer,int offset) {
        List<Comment> list = new ArrayList<>();
        String sql = "SELECT c.*, (SELECT COUNT(*) FROM comment_likes WHERE comment_id=c.id) likes, EXISTS(SELECT 1 FROM comment_likes WHERE comment_id=c.id AND user_id=?) liked, u.full_name, u.username, u.avatar_path " +
                     "FROM comments c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "WHERE c.post_id = ? ORDER BY c.id DESC LIMIT 20 OFFSET ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1,viewer);ps.setInt(2,postId);ps.setInt(3,Math.max(0,offset));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Comment comment = new Comment();
                    comment.setId(rs.getInt("id"));
                    comment.setPostId(rs.getInt("post_id"));
                    comment.setUserId(rs.getInt("user_id"));
                    comment.setUserFullName(rs.getString("full_name"));
                    comment.setUsername(rs.getString("username"));
                    comment.setUserAvatar(rs.getString("avatar_path"));
                    comment.setContent(rs.getString("content"));
                    comment.setCreatedAt(rs.getTimestamp("created_at"));
                    comment.parent=rs.getInt("parent_id");
                    comment.likes=rs.getInt("likes");
                    comment.liked=rs.getBoolean("liked");
                    list.add(comment);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean addComment(Comment comment) {
        String sql = "INSERT INTO comments (post_id, user_id, content,parent_id) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, comment.getPostId());
            ps.setInt(2, comment.getUserId());
            ps.setString(3, comment.getContent());
            ps.setObject(4,comment.parent==0?null:comment.parent);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        comment.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean deleteComment(int commentId, int requestingUserId, boolean isAdmin) {
        String sql = isAdmin ? "DELETE FROM comments WHERE id = ?" : "DELETE FROM comments WHERE id = ? AND (user_id = ? OR post_id IN(SELECT id FROM posts WHERE user_id=?))";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, commentId);
            if (!isAdmin) {
                ps.setInt(2, requestingUserId);ps.setInt(3, requestingUserId);
            }
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
