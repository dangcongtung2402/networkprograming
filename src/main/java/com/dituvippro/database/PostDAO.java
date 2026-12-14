package com.dituvippro.database;

import com.dituvippro.model.Post;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PostDAO {

    // viewer is the authenticated numeric server identity, never a client expression.
    static String visible(int viewer) {
        return "(NOT EXISTS(SELECT 1 FROM user_blocks bx WHERE (bx.actor="+viewer+" AND bx.target=p.user_id) OR (bx.actor=p.user_id AND bx.target="+viewer+")) AND (p.user_id="+viewer+" OR ((NOT EXISTS(SELECT 1 FROM users priv WHERE priv.id=p.user_id AND priv.private_account=1) OR "
            +following(viewer)+") AND (p.audience='PUBLIC' OR (p.audience='FOLLOWERS' AND "+following(viewer)
            +") OR (p.audience='FRIENDS' AND "+friends(viewer)+")))))";
    }
    static String following(int id){
        return "EXISTS(SELECT 1 FROM follows WHERE user_id="+id+" AND target_id=p.user_id)";
    }
    static String friends(int id){
        return "EXISTS(SELECT 1 FROM friendships WHERE status='FRIENDS' AND ((user1_id="+id+" AND user2_id=p.user_id) OR (user2_id="+id+" AND user1_id=p.user_id)))";
    }
    public List<Post> page(int viewer, com.dituvippro.model.Social.Query q) {
        String where=switch(q.mode()){
            case "explore" -> "u.private_account=0 AND p.audience='PUBLIC'";
            case "tag" -> "TRUE";
            case "profile" -> "p.user_id="+q.id();
            case "detail" -> "p.id="+q.id();
            case "search" -> "TRUE";
            case "saved" -> "EXISTS(SELECT 1 FROM saved_posts WHERE post_id=p.id AND user_id="+viewer+")";
            default -> "(p.user_id="+viewer+" OR "+following(viewer)+" OR "+friends(viewer)+")";
        };
        String term=q.text();
        boolean hashtag=(q.mode().equals("tag") || q.mode().equals("search")) && term.startsWith("#")
                && com.dituvippro.util.Hashtags.parse(term).contains(term.toLowerCase(java.util.Locale.ROOT));
        String comparison=hashtag?" REGEXP ? ":" LIKE ? ";
        if(hashtag)term="(^|[^[:alnum:]_#])"+term.toLowerCase(java.util.Locale.ROOT)+"([^[:alnum:]_]|$)";
        else term="%"+term+"%";
        String sql="""
            SELECT p.*, u.full_name,u.username,u.avatar_path,
            (SELECT COUNT(*) FROM post_media WHERE post_id=p.id) AS extras,
            (SELECT COUNT(*) FROM post_likes WHERE post_id=p.id) AS like_count,
            (SELECT COUNT(*) FROM comments WHERE post_id=p.id) AS comment_count,
            EXISTS(SELECT 1 FROM saved_posts WHERE post_id=p.id AND user_id=?) AS saved,
            EXISTS(SELECT 1 FROM post_likes WHERE post_id=p.id AND user_id=?) AS liked_by_me
            FROM posts p JOIN users u ON p.user_id=u.id WHERE
            """+visible(viewer)+" AND "+where+" AND p.id<? AND LOWER(COALESCE(p.content,''))"+comparison+" ORDER BY p.id DESC LIMIT 12";
        try {
            return SocialDAO.rows(sql,this::mapRowToPost,viewer,viewer,q.before()>0?q.before():Integer.MAX_VALUE,term);
        } catch(SQLException e){ throw new IllegalStateException("Không tải được bài viết.",e); }
    }
    public List<String> topics(int viewer)throws SQLException{
        var entries=SocialDAO.rows("SELECT p.content FROM posts p WHERE "+visible(viewer)+
            " AND p.content LIKE '%#%' ORDER BY p.id DESC LIMIT 1000",rs->rs.getString(1));
        var counts=new java.util.LinkedHashMap<String,Integer>();
        for(String text:entries)for(String tag:com.dituvippro.util.Hashtags.parse(text))counts.merge(tag,1,Integer::sum);
        return counts.entrySet().stream().sorted(java.util.Map.Entry.<String,Integer>comparingByValue().reversed())
            .limit(24).map(java.util.Map.Entry::getKey).toList();
    }
    public void repost(int user,int source,String note)throws SQLException{
        var post=getVisiblePostById(source,user);
        if(post!=null && post.originalId>0)post=getVisiblePostById(post.originalId,user);
        if(post==null || !"PUBLIC".equals(post.audience) || post.originalId>0 ||
           SocialDAO.exists("SELECT 1 FROM users WHERE id=? AND private_account=1",post.getUserId()))
            throw new IllegalArgumentException("Chỉ đăng lại được bài công khai của tài khoản công khai.");
        if(note.length()>2000)throw new IllegalArgumentException("Lời nhắn quá dài.");
        SocialDAO.update("INSERT INTO posts(user_id,content,audience,original_id) VALUES(?,?,'PUBLIC',?)",
            user,note.isBlank()?"Đã đăng lại một bài viết.":note,post.getId());
    }

    public List<Post> getFeed(int userId){ return page(userId,new com.dituvippro.model.Social.Query("home",0)); }
    public Post getPostById(int id,int viewer){ return getVisiblePostById(id,viewer); }
    public Post getVisiblePostById(int id,int viewer){
        return page(viewer,new com.dituvippro.model.Social.Query("detail",id)).stream().findFirst().orElse(null);
    }
    public boolean createPost(Post post,List<String> paths) throws SQLException {
        String sql="INSERT INTO posts(user_id,content,image_path,audience) VALUES(?,?,?,?)";
        try(var c=DBConnection.getConnection();var ps=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            c.setAutoCommit(false);
            try {
                ps.setInt(1,post.getUserId());ps.setString(2,post.getContent());
                ps.setString(3,post.getImagePath());ps.setString(4,post.audience);
                ps.executeUpdate();
                try(var keys=ps.getGeneratedKeys()){keys.next();post.setId(keys.getInt(1));}
                for(int i=1;i<paths.size();i++){
                    try(var add=SocialDAO.bind(c,"INSERT INTO post_media VALUES(?,?,?)",post.getId(),i,paths.get(i))){add.executeUpdate();}
                }
                c.commit();
                return true;
            } catch(SQLException e){ c.rollback();throw e; }
        }
    }

    public boolean deletePost(int postId, int requestingUserId, boolean isAdmin) {
        String sql = isAdmin ? "DELETE FROM posts WHERE id = ?" : "DELETE FROM posts WHERE id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, postId);
            if (!isAdmin) {
                ps.setInt(2, requestingUserId);
            }
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean toggleLike(int postId, int userId) {
        // Kiểm tra đã like chưa
        String checkSql = "SELECT 1 FROM post_likes WHERE post_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setInt(1, postId);
            checkPs.setInt(2, userId);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next()) {
                    // Đã like -> Unlike
                    String delSql = "DELETE FROM post_likes WHERE post_id = ? AND user_id = ?";
                    try (PreparedStatement delPs = conn.prepareStatement(delSql)) {
                        delPs.setInt(1, postId);
                        delPs.setInt(2, userId);
                        delPs.executeUpdate();
                        return false; // Result is now unliked
                    }
                } else {
                    // Chưa like -> Like
                    String insSql = "INSERT INTO post_likes (post_id, user_id) VALUES (?, ?)";
                    try (PreparedStatement insPs = conn.prepareStatement(insSql)) {
                        insPs.setInt(1, postId);
                        insPs.setInt(2, userId);
                        insPs.executeUpdate();
                        return true; // Result is now liked
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        throw new IllegalStateException("Không cập nhật được lượt thích.");
    }

    private Post mapRowToPost(ResultSet rs) throws SQLException {
        Post post = new Post();
        post.setId(rs.getInt("id"));
        post.audience=rs.getString("audience");
        post.originalId=rs.getInt("original_id");
        post.saved=rs.getBoolean("saved");
        post.photoCount=(rs.getString("image_path")==null?0:1)+rs.getInt("extras");
        post.setUserId(rs.getInt("user_id"));
        post.setUserFullName(rs.getString("full_name"));
        post.setUsername(rs.getString("username"));
        post.setUserAvatar(rs.getString("avatar_path"));
        post.setContent(rs.getString("content"));
        post.setImagePath(rs.getString("image_path"));
        post.setCreatedAt(rs.getTimestamp("created_at"));
        post.setLikeCount(rs.getInt("like_count"));
        post.setCommentCount(rs.getInt("comment_count"));
        post.setLikedByCurrentUser(rs.getBoolean("liked_by_me"));
        return post;
    }
}
