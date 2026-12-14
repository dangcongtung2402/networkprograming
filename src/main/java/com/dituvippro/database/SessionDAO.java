package com.dituvippro.database;

import java.util.*;
import java.security.*;
import java.sql.*;
import com.dituvippro.model.User;
import com.dituvippro.util.PasswordUtils;

public final class SessionDAO {
    private static String hash(String token) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(token.getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
    }
    public static String issue(int id) throws Exception {
        byte[] random=new byte[32];
        new SecureRandom().nextBytes(random);
        String token=HexFormat.of().formatHex(random);
        SocialDAO.update("INSERT INTO dt_sessions(user_id,digest,expires) VALUES(?,?,DATE_ADD(NOW(),INTERVAL 7 DAY)) ON DUPLICATE KEY UPDATE digest=VALUES(digest),expires=VALUES(expires)",id,hash(token));
        return token;
    }
    public static User consume(String token)throws Exception{
        String digest=hash(token);
        var rows=SocialDAO.rows("SELECT user_id FROM dt_sessions WHERE digest=? AND expires>NOW()",r->r.getInt(1),digest);
        if(rows.isEmpty() || SocialDAO.update("DELETE FROM dt_sessions WHERE digest=? AND expires>NOW()",digest)!=1)
            throw new IllegalArgumentException("Phiên đã hết hạn. Hãy đăng nhập lại.");
        return new UserDAO().findById(rows.getFirst());
    }
    public static void revoke(int id)throws SQLException{
        SocialDAO.update("DELETE FROM dt_sessions WHERE user_id=?",id);
    }
    public static void changePassword(int id,String old,String next)throws SQLException{
        if(next.strip().length()<6 || next.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Mật khẩu phải có từ 6 ký tự và tối đa 72 byte.");
        String current=new UserDAO().findById(id).getPasswordHash();
        if(!PasswordUtils.checkPassword(old,current))throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        String digest=PasswordUtils.hashPassword(next);
        try(var c=DBConnection.getConnection()){
            c.setAutoCommit(false);
            try(var update=SocialDAO.bind(c,"UPDATE users SET password_hash=? WHERE id=? AND password_hash=?",digest,id,current);
                var clear=SocialDAO.bind(c,"DELETE FROM dt_sessions WHERE user_id=?",id)){
                if(update.executeUpdate()!=1)throw new SQLException();
                clear.executeUpdate();c.commit();
            }catch(SQLException ex){c.rollback();throw ex;}
        }
    }
}
