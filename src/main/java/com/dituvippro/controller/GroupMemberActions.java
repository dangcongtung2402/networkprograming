package com.dituvippro.controller;

import com.dituvippro.model.GroupMember;

import java.util.List;

public final class GroupMemberActions {
    private GroupMemberActions() {}

    public static boolean canKick(int currentUserId, List<GroupMember> members, int targetUserId) {
        if (currentUserId <= 0 || targetUserId <= 0 || currentUserId == targetUserId || members == null) {
            return false;
        }
        GroupMember actor = members.stream()
                .filter(member -> member.getUserId() == currentUserId)
                .findFirst().orElse(null);
        GroupMember target = members.stream()
                .filter(member -> member.getUserId() == targetUserId)
                .findFirst().orElse(null);
        return actor != null && ("OWNER".equalsIgnoreCase(actor.getRole()) || "ADMIN".equalsIgnoreCase(actor.getRole()))
                && target != null && "MEMBER".equalsIgnoreCase(target.getRole());
    }
}
