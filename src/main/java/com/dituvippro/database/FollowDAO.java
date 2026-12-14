package com.dituvippro.database;

import java.sql.*;
import com.dituvippro.model.Social.Query;
import static com.dituvippro.service.SocialService.require;

public final class FollowDAO {
    private FollowDAO(){}
    public record Result(String state, boolean changed){}
    public static boolean restricted(int target,int viewer) throws SQLException {
        return viewer!=target && SocialDAO.exists("""
            SELECT 1 FROM users u WHERE u.id=? AND u.private_account=1
            AND NOT EXISTS(SELECT 1 FROM follows WHERE user_id=? AND target_id=u.id)
            """,target,viewer);
    }
    private static int run(Connection c,String sql,Object... args)throws SQLException {
        try(var s=SocialDAO.bind(c,sql,args)){return s.executeUpdate();}
    }
    public static Result change(int me,Query q)throws SQLException{
        boolean review="accept".equals(q.mode()) || "reject".equals(q.mode()) || "dismiss".equals(q.mode());
        int user=review?q.id():me, target=review?me:q.id();
        if("add".equals(q.mode()))require(!ChatExtras.blocked(user,target));
        require(user>0 && target>0 && user!=target);
        try(var c=DBConnection.getConnection()){
            c.setAutoCommit(false);
            try{
                boolean locked;
                try(var s=SocialDAO.bind(c,"SELECT private_account FROM users WHERE id=? FOR UPDATE",target);
                    var rs=s.executeQuery()){require(rs.next());locked=rs.getBoolean(1);}
                String state="none";
                int changed;
                if(q.mode().equals("add")){
                    try(var s=SocialDAO.bind(c,"SELECT 1 FROM follows WHERE user_id=? AND target_id=?",user,target);
                        var r=s.executeQuery()){
                        if(r.next()){c.commit();return new Result("following",false);}
                    }
                    if(locked){
                        changed=run(c,"INSERT IGNORE INTO follow_requests(user_id,target_id) VALUES(?,?)",user,target);
                        state="pending";
                    }else{
                        run(c,"DELETE FROM follow_requests WHERE user_id=? AND target_id=?",user,target);
                        changed=run(c,"INSERT IGNORE INTO follows(user_id,target_id) VALUES(?,?)",user,target);
                        state="following";
                    }
                }else if(q.mode().equals("remove") || q.mode().equals("dismiss")){
                    changed=run(c,"DELETE FROM follow_requests WHERE user_id=? AND target_id=?",user,target);
                    changed+=run(c,"DELETE FROM follows WHERE user_id=? AND target_id=?",user,target);
                }else{
                    require(review);
                    changed=run(c,"DELETE FROM follow_requests WHERE user_id=? AND target_id=?",user,target);
                    require(changed==1);
                    if(q.mode().equals("accept")){
                        run(c,"INSERT INTO follows(user_id,target_id) VALUES(?,?)",user,target);
                        state="accepted";
                    }
                }
                c.commit();
                return new Result(state,changed!=0);
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
