package com.dituvippro.controller;

import com.dituvippro.model.GroupMember;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroupMemberActionsTest {
    private final List<GroupMember> members = List.of(
            member(2, "OWNER"), member(9, "MEMBER"), member(11, "MEMBER"));

    @Test
    void ownerCanKickDistinctMember() {
        assertTrue(GroupMemberActions.canKick(2, members, 9));
    }

    @Test
    void regularMemberCannotKickAnyone() {
        assertFalse(GroupMemberActions.canKick(9, members, 11));
    }

    @Test
    void nobodyCanKickOwnerSelfOrMissingMember() {
        assertFalse(GroupMemberActions.canKick(2, members, 2));
        assertFalse(GroupMemberActions.canKick(2, members, 99));
        assertFalse(GroupMemberActions.canKick(9, members, 2));
    }

    private GroupMember member(int id, String role) {
        return new GroupMember(id, "User " + id, "user" + id,
                null, role, true);
    }
}
