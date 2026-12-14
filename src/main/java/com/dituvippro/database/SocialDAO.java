package com.dituvippro.database;

import com.dituvippro.model.Social.*;
import java.sql.*;
import java.util.*;

public final class SocialDAO {
    @FunctionalInterface interface Mapper<T> { T map(ResultSet r) throws SQLException; }

    static PreparedStatement bind(Connection c,String sql,Object... values) throws SQLException {
        PreparedStatement s=c.prepareStatement(sql);
        for(int i=0;i<values.length;i++) s.setObject(i+1,values[i]);
        return s;
    }
    static <T> List<T> rows(String sql,Mapper<T> map,Object... values) throws SQLException {
        List<T> items=new ArrayList<>();
        try(var c=DBConnection.getConnection();var s=bind(c,sql,values);var r=s.executeQuery()){
            while(r.next()) items.add(map.map(r));
        }
        return items;
    }
    public static int update(String sql,Object... values) throws SQLException {
        try(var c=DBConnection.getConnection();var s=bind(c,sql,values)){ return s.executeUpdate(); }
    }
    public static int commentAuthor(int id){
        try{return rows("SELECT user_id FROM comments WHERE id=?",r->r.getInt(1),id).stream().findFirst().orElse(0);}
        catch(SQLException e){return 0;}
    }
    public static boolean exists(String sql,Object... values) throws SQLException {
        return !rows(sql,r->true,values).isEmpty();
    }
    public static List<Person> people(int viewer, Query q) throws SQLException {
        if(("followers".equals(q.mode()) || "following".equals(q.mode())) && FollowDAO.restricted(q.id(),viewer))return List.of();
        if("requests".equals(q.mode()) && q.id()!=viewer)return List.of();
        String filter=switch(q.mode()){
            case "requests" -> "u.id IN(SELECT user_id FROM follow_requests WHERE target_id=?)";
            case "profile" -> "u.id=?";
            case "followers" -> "u.id IN(SELECT user_id FROM follows WHERE target_id=?)";
            case "following" -> "u.id IN(SELECT target_id FROM follows WHERE user_id=?)";
            case "viewers" -> "u.id IN(SELECT v.user_id FROM story_views v JOIN stories t ON t.id=v.story_id WHERE t.id=? AND t.user_id="+viewer+")";
            case "suggest" -> "u.id<>? AND NOT EXISTS(SELECT 1 FROM follows f WHERE f.user_id="+viewer+" AND f.target_id=u.id)";
            default -> "u.id<>?";
        };
        String term="%"+q.text().strip().replaceFirst("^@","")+"%";
        String sql="""
            SELECT u.id,u.full_name,u.username,u.avatar_path,u.bio,
              (SELECT COUNT(*) FROM posts p WHERE p.user_id=u.id AND
            """+PostDAO.visible(viewer)+"""
              ),(SELECT COUNT(*) FROM follows WHERE target_id=u.id),
              (SELECT COUNT(*) FROM follows WHERE user_id=u.id),
              EXISTS(SELECT 1 FROM follows WHERE user_id=? AND target_id=u.id),u.private_account,
              EXISTS(SELECT 1 FROM follow_requests WHERE user_id=? AND target_id=u.id)
            FROM users u WHERE
            """+filter+" AND (u.username LIKE ? OR u.full_name LIKE ?) AND u.id>? ORDER BY u.id LIMIT 40";
        return rows(sql,r->new Person(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),
                r.getBoolean(10) && !r.getBoolean(9) && r.getInt(1)!=viewer ? "" : r.getString(5),
                r.getInt(6),r.getInt(7),r.getInt(8),r.getBoolean(9),r.getBoolean(10),r.getBoolean(11)),viewer,viewer,q.id(),term,term,q.before());
    }
    private static final String AVAILABLE="""
        t.created_at>DATE_SUB(NOW(),INTERVAL 24 HOUR)
        AND (t.user_id=? OR EXISTS(SELECT 1 FROM follows WHERE user_id=? AND target_id=t.user_id))
        """;
    public static List<Story> stories(int user) throws SQLException {
        return rows("""
            SELECT t.id,t.user_id,u.username,u.full_name,u.avatar_path,t.caption,
              EXISTS(SELECT 1 FROM story_views WHERE user_id=? AND story_id=t.id),t.path LIKE '%.mp4',t.path=''
            FROM stories t JOIN users u ON t.user_id=u.id WHERE
            """+AVAILABLE+" AND NOT EXISTS(SELECT 1 FROM user_blocks x WHERE (x.actor=t.user_id AND x.target="+user+") OR (x.actor="+user+" AND x.target=t.user_id)) ORDER BY t.user_id=? DESC,t.id DESC LIMIT 80",
            r->new Story(r.getInt(1),r.getInt(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getBoolean(7),r.getBoolean(8),r.getBoolean(9)),
            user,user,user,user);
    }
    public static String storyImage(int user,int id) throws SQLException {
        var paths=rows("SELECT t.path FROM stories t WHERE t.id=? AND "+AVAILABLE,r->r.getString(1),id,user,user);
        if(paths.isEmpty()) throw new IllegalArgumentException("Tin đã hết hạn hoặc không còn khả dụng.");
        update("INSERT IGNORE INTO story_views(story_id,user_id) VALUES(?,?)",id,user);
        return paths.getFirst();
    }
    public static String photo(int id,int position) throws SQLException {
        return rows("SELECT path FROM post_media WHERE post_id=? AND position_no=?",r->r.getString(1),id,position)
            .stream().findFirst().orElseThrow();
    }
}
