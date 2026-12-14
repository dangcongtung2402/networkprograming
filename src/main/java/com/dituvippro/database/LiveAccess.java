package com.dituvippro.database;

import java.sql.SQLException;
import java.util.Set;

public final class LiveAccess {
    private LiveAccess(){}
    public static Set<Integer> audience(int host)throws SQLException{
        return Set.copyOf(SocialDAO.rows("""
            SELECT contacts.uid FROM (
                SELECT user_id uid FROM follows WHERE target_id=?
                UNION SELECT user1_id FROM friendships WHERE user2_id=? AND status='FRIENDS'
                UNION SELECT user2_id FROM friendships WHERE user1_id=? AND status='FRIENDS'
            ) contacts
            WHERE contacts.uid<>? AND NOT EXISTS (
                SELECT 1 FROM user_blocks WHERE (actor=? AND target=contacts.uid)
                    OR (actor=contacts.uid AND target=?)
            )
            """,r->r.getInt(1),host,host,host,host,host,host));
    }
}
