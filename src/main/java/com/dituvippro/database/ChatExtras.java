package com.dituvippro.database;

import com.dituvippro.model.*;
import com.dituvippro.model.Social.Query;
import java.sql.*;
import java.util.*;
import static com.dituvippro.database.SocialDAO.*;
import static com.dituvippro.service.SocialService.require;

public final class ChatExtras {
    private ChatExtras(){}
    public static boolean blocked(int a,int b){
        if(a==b)return false;
        try{return exists("SELECT 1 FROM user_blocks WHERE (actor=? AND target=?) OR (actor=? AND target=?)",a,b,b,a);}
        catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được quyền liên hệ.",ex);}
    }
    public static List<Query> acknowledgeInbox(int user)throws SQLException{
        var pending=rows("""
            SELECT m.conversation_id, MAX(m.id) FROM messages m
            JOIN conversation_members cm ON cm.conversation_id=m.conversation_id
            WHERE cm.user_id=? AND m.sender_id<>? AND m.status='SENT'
            GROUP BY m.conversation_id
            """,r->new Query("sync",r.getInt(1),"",r.getInt(2)),user,user);
        for(var q:pending)update("""
            UPDATE messages SET status='DELIVERED' WHERE conversation_id=? AND id<=?
            AND sender_id<>? AND status='SENT'
            """,q.id(),q.before(),user);
        return pending;
    }
    public static boolean muted(int id,int user){
        try{return exists("SELECT 1 FROM conversation_members WHERE conversation_id=? AND user_id=? AND muted=1",id,user);}
        catch(SQLException e){return true;}
    }
    public static boolean admin(int id,int user)throws SQLException{
        return exists("SELECT 1 FROM conversation_members WHERE conversation_id=? AND user_id=? AND (role='OWNER' OR is_admin=1)",id,user);
    }
    public static void block(int me,int other,boolean enabled)throws SQLException{
        require(other!=me && other>0 && exists("SELECT 1 FROM users WHERE id=?",other));
        if(!enabled){update("DELETE FROM user_blocks WHERE actor=? AND target=?",me,other);return;}
        try(var c=DBConnection.getConnection()){
            c.setAutoCommit(false);
            try{
                try(var s=bind(c,"INSERT IGNORE INTO user_blocks(actor,target) VALUES(?,?)",me,other)){s.executeUpdate();}
                for(String table:List.of("follows","follow_requests"))
                    try(var s=bind(c,"DELETE FROM "+table+" WHERE (user_id=? AND target_id=?) OR (user_id=? AND target_id=?)",me,other,other,me)){s.executeUpdate();}
                c.commit();
            }catch(SQLException e){c.rollback();throw e;}
        }
    }
    public static int join(int user,String link)throws SQLException{
        String token=link.strip().replaceFirst("^dtpro://join/","");
        if(!token.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("Liên kết mời không hợp lệ.");
        try(var c=DBConnection.getConnection()){
            c.setAutoCommit(false);
            try(var s=bind(c,"SELECT id FROM conversations WHERE type='GROUP' AND invite_code=? AND invite_until>NOW() FOR UPDATE",token);
                var rs=s.executeQuery()){
                if(!rs.next())throw new IllegalArgumentException("Liên kết đã bị thu hồi hoặc hết hạn.");
                int id=rs.getInt(1);
                try(var insert=bind(c,"INSERT IGNORE INTO conversation_members(conversation_id,user_id,role) VALUES(?,?,'MEMBER')",id,user)){
                    if(insert.executeUpdate()==0)throw new IllegalArgumentException("Bạn đã ở trong nhóm.");
                }
                c.commit();return id;
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    public static Object action(int user,Query q,MessageDAO dao)throws SQLException{
        int id=q.id(),mid=q.before();
        String text=Objects.toString(q.text(),"").strip();
        require(id>0 && dao.isMember(id,user));
        boolean group=dao.isGroupConversation(id);
        boolean manager=group && admin(id,user);
        int peer=group?0:dao.getOtherParticipant(id,user);
        boolean locked=!group && blocked(user,peer);
        if("info".equals(q.mode())){
            var pins=dao.queryMessages(id,1,Integer.MAX_VALUE," AND m.pinned=1 ");
            String notice=rows("SELECT COALESCE(announcement,'') FROM conversations WHERE id=?",r->r.getString(1),id).getFirst();
            return new ChatState(group,manager,muted(id,user),notice,pins.isEmpty()?null:pins.getFirst(),
                locked && exists("SELECT 1 FROM user_blocks WHERE actor=? AND target=?",user,peer),locked);
        }
        if("media".equals(q.mode()))return dao.queryMessages(id,40,mid>0?mid:Integer.MAX_VALUE," AND m.file_id IS NOT NULL AND m.recalled=0 ");
        require(!locked);
        switch(q.mode()){
            case "mute" -> {
                require(group);update("UPDATE conversation_members SET muted=? WHERE conversation_id=? AND user_id=?","on".equals(text),id,user);
            }
            case "notice" -> {
                require(manager && text.length()<=500);
                update("UPDATE conversations SET announcement=? WHERE id=?",text,id);
            }
            case "invite","revoke" -> {
                require(manager);
                String token=q.mode().equals("invite")?UUID.randomUUID().toString().replace("-",""):null;
                update("UPDATE conversations SET invite_code=?,invite_until=DATE_ADD(NOW(),INTERVAL 7 DAY) WHERE id=?",token,id);
                return token==null?"":"dtpro://join/"+token;
            }
            case "edit","recall","react","pin","unpin" -> {
                require(mid>0);
                try(var c=DBConnection.getConnection()){
                    c.setAutoCommit(false);
                    try{
                        try(var lock=bind(c,"SELECT id FROM conversations WHERE id=? FOR UPDATE",id);var rs=lock.executeQuery()){require(rs.next());}
                        try(var lock=bind(c,"SELECT role,is_admin FROM conversation_members WHERE conversation_id=? AND user_id=? FOR UPDATE",id,user);
                            var rs=lock.executeQuery()){require(rs.next());manager="OWNER".equals(rs.getString(1)) || rs.getBoolean(2);}
                        boolean own;
                        String kind;
                        try(var lock=bind(c,"SELECT sender_id,type FROM messages WHERE id=? AND conversation_id=? AND recalled=0 FOR UPDATE",mid,id);
                            var rs=lock.executeQuery()){require(rs.next());own=rs.getInt(1)==user;kind=rs.getString(2);}
                        require(!"SYSTEM".equals(kind));
                        switch(q.mode()){
                            case "edit" -> {
                                require(own && "TEXT".equals(kind) && !text.isEmpty() && text.length()<=10000);
                                run(c,"UPDATE messages SET content=?,edited=1 WHERE id=?",text,mid);
                            }
                            case "recall" -> {
                                require(own);
                                run(c,"DELETE FROM message_reactions WHERE message_id=?",mid);
                                run(c,"UPDATE messages SET type='TEXT',content='Tin nhắn đã được thu hồi',file_id=NULL,recalled=1,pinned=0,edited=0 WHERE id=?",mid);
                            }
                            case "react" -> {
                                require(List.of("❤","👍","😂","😮","😢","😡","").contains(text));
                                run(c,"DELETE FROM message_reactions WHERE message_id=? AND user_id=?",mid,user);
                                if(!text.isEmpty())run(c,"INSERT INTO message_reactions VALUES(?,?,?)",mid,user,text);
                            }
                            default -> {
                                require(!group || manager);
                                run(c,"UPDATE messages SET pinned=0 WHERE conversation_id=? AND pinned=1",id);
                                if(q.mode().equals("pin"))run(c,"UPDATE messages SET pinned=1 WHERE id=?",mid);
                            }
                        }
                        c.commit();
                    }catch(SQLException|RuntimeException e){c.rollback();throw e;}
                }
                return dao.queryMessages(id,1,mid+1,"").getFirst();
            }
            default -> throw new IllegalArgumentException("Thao tác không hợp lệ.");
        }
        return true;
    }
    private static void run(Connection c,String sql,Object... args)throws SQLException{
        try(var s=bind(c,sql,args)){s.executeUpdate();}
    }
}
