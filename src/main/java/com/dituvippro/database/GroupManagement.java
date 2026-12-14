package com.dituvippro.database;

import com.dituvippro.model.Social.Query;
import com.dituvippro.service.SocialService;
import java.sql.*;
import java.util.*;

public final class GroupManagement {
    private static void write(Connection c,String sql,Object... args)throws SQLException{
        try(var s=SocialDAO.bind(c,sql,args)){s.executeUpdate();}
    }
    public static void apply(int actor, Query q,String avatar)throws SQLException{
        int group=q.id(),target=q.before();
        try(var c=DBConnection.getConnection()){
            c.setAutoCommit(false);
            try {
                Map<Integer,String> roles=new HashMap<>();
                try(var s=SocialDAO.bind(c,"SELECT m.user_id,m.role,m.is_admin FROM conversation_members m JOIN conversations g ON g.id=m.conversation_id WHERE g.type='GROUP' AND g.id=? FOR UPDATE",group);
                    var rows=s.executeQuery()){
                    while(rows.next())roles.put(rows.getInt(1),rows.getBoolean(3)?"ADMIN":rows.getString(2));
                }
                SocialService.require(roles.containsKey(actor));
                boolean owner="OWNER".equals(roles.get(actor));
                switch(q.mode()){
                    case "leave" -> {
                        if(owner)throw new IllegalArgumentException("Hãy chuyển quyền chủ nhóm hoặc xóa nhóm trước.");
                        write(c,"DELETE FROM conversation_members WHERE conversation_id=? AND user_id=?",group,actor);
                        write(c,"DELETE FROM conversation_reads WHERE conversation_id=? AND user_id=?",group,actor);
                    }
                    case "delete" -> {
                        SocialService.require(owner);
                        write(c,"DELETE FROM conversations WHERE id=?",group);
                    }
                    case "rename","avatar" -> {
                        SocialService.require(owner || "ADMIN".equals(roles.get(actor)));
                        if(q.mode().equals("rename")){
                            String name=q.text().strip();
                            if(name.length()<2 || name.length()>60)throw new IllegalArgumentException("Tên nhóm cần từ 2 đến 60 ký tự.");
                            write(c,"UPDATE conversations SET name=? WHERE id=?",name,group);
                        }else{
                            SocialService.require(avatar!=null);
                            write(c,"UPDATE conversations SET avatar_path=? WHERE id=?",avatar,group);
                        }
                    }
                    case "admin","member","owner" -> {
                        SocialService.require(owner && target!=actor && roles.containsKey(target));
                        if("owner".equals(q.mode())){
                            write(c,"UPDATE conversation_members SET role='MEMBER' WHERE user_id=? AND conversation_id=?",actor,group);
                            write(c,"UPDATE conversation_members SET role='OWNER',is_admin=0 WHERE user_id=? AND conversation_id=?",target,group);
                        }else write(c,"UPDATE conversation_members SET is_admin=? WHERE user_id=? AND conversation_id=?","admin".equals(q.mode()),target,group);
                    }
                    default -> throw new IllegalArgumentException("Thao tác không hợp lệ.");
                }
                c.commit();
            } catch(SQLException | RuntimeException e){c.rollback();throw e;}
        }
    }
}
