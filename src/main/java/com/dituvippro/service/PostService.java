package com.dituvippro.service;

import com.dituvippro.database.CommentDAO;
import com.dituvippro.database.NotificationDAO;
import com.dituvippro.database.PostDAO;
import com.dituvippro.database.UserDAO;
import com.dituvippro.model.Comment;
import com.dituvippro.model.Notification;
import com.dituvippro.model.Post;
import com.dituvippro.model.User;

import java.util.List;

public class PostService {
    public record LikeActionResult(boolean liked, Notification notification) {}
    public record CommentActionResult(Comment comment, Notification notification) {}

    private final PostDAO postDAO;
    private final CommentDAO commentDAO;
    private final NotificationDAO notificationDAO;
    private final UserDAO userDAO;

    public PostService() {
        this.postDAO = new PostDAO();
        this.commentDAO = new CommentDAO();
        this.notificationDAO = new NotificationDAO();
        this.userDAO = new UserDAO();
    }

    public List<Post> getFeed(int userId) {
        return postDAO.getFeed(userId);
    }

    public Post createPost(int userId, String content, String audience, List<String> paths) throws Exception {
        String imagePath=paths.isEmpty()?null:paths.getFirst();
        boolean hasText = content != null && !content.trim().isEmpty();
        boolean hasImage = imagePath != null && !imagePath.trim().isEmpty();

        if (!hasText && !hasImage) {
            throw new IllegalArgumentException("Bài viết phải có ít nhất nội dung văn bản hoặc hình ảnh!");
        }

        Post post = new Post();
        post.setUserId(userId);
        post.setContent(content != null ? content.trim() : "");
        post.setImagePath(imagePath);

        post.audience=audience;
        boolean ok = postDAO.createPost(post,paths);
        if (!ok) {
            throw new Exception("Lỗi khi tạo bài viết!");
        }

        return postDAO.getPostById(post.getId(), userId);
    }

    public Post getVisiblePost(int postId, int viewerId) {
        return postDAO.getVisiblePostById(postId, viewerId);
    }

    public boolean deletePost(int postId, int requestingUserId, boolean isAdmin) {
        return postDAO.deletePost(postId, requestingUserId, isAdmin);
    }

    public LikeActionResult toggleLike(int postId, int userId) {
        boolean liked = postDAO.toggleLike(postId, userId);
        Notification createdNotification = null;
        if (liked) {
            Post post = postDAO.getPostById(postId, userId);
            if (post != null && post.getUserId() != userId) {
                User sender = userDAO.findById(userId);
                String name = (sender != null) ? sender.getFullName() : "Một người dùng";

                Notification n = new Notification();
                n.setUserId(post.getUserId());
                n.setSenderId(userId);
                n.setType("POST_LIKE");
                n.setContent(name + " đã thích bài viết của bạn.");
                n.setReferenceId(postId);
                notificationDAO.createNotification(n);
                createdNotification = n;
            }
        }
        return new LikeActionResult(liked, createdNotification);
    }

    public List<Comment> getComments(int postId,int viewer,int offset) {
        return commentDAO.getCommentsByPostId(postId,viewer,offset);
    }

    public CommentActionResult addComment(int postId, int userId, String text,int parent) throws Exception {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Bình luận không được để trống!");
        }

        Comment c = new Comment();
        if(text.length()>2000) throw new IllegalArgumentException("Tối đa 2.000 ký tự.");
        if(parent!=0) SocialService.require(com.dituvippro.database.SocialDAO.exists("SELECT 1 FROM comments WHERE id=? AND post_id=?",parent,postId));
        c.parent=parent;
        c.setPostId(postId);
        c.setUserId(userId);
        c.setContent(text.trim());

        boolean ok = commentDAO.addComment(c);
        if (!ok) {
            throw new Exception("Không thể đăng bình luận!");
        }

        // Tạo thông báo cho chủ bài
        Post post = postDAO.getPostById(postId, userId);
        Notification createdNotification = null;
        if (post != null && post.getUserId() != userId) {
            User sender = userDAO.findById(userId);
            String name = (sender != null) ? sender.getFullName() : "Một người dùng";

            Notification n = new Notification();
            n.setUserId(post.getUserId());
            n.setSenderId(userId);
            n.setType("POST_COMMENT");
            n.setContent(name + " đã bình luận về bài viết của bạn: \"" + (text.length() > 30 ? text.substring(0, 30) + "..." : text) + "\"");
            n.setReferenceId(postId);
            notificationDAO.createNotification(n);
            createdNotification = n;
        }

        User u = userDAO.findById(userId);
        if (u != null) {
            c.setUserFullName(u.getFullName());
            c.setUsername(u.getUsername());
            c.setUserAvatar(u.getAvatarPath());
        }
        return new CommentActionResult(c, createdNotification);
    }

    public boolean deleteComment(int commentId, int requestingUserId, boolean isAdmin) {
        return commentDAO.deleteComment(commentId, requestingUserId, isAdmin);
    }
}
