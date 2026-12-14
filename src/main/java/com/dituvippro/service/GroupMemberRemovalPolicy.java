package com.dituvippro.service;

public final class GroupMemberRemovalPolicy {
    private GroupMemberRemovalPolicy() {}

    public static void validate(boolean groupConversation, String actorRole,
                                boolean targetMember, int actorId, int targetId) {
        if (!groupConversation) {
            throw new IllegalArgumentException("Cuộc trò chuyện không phải nhóm.");
        }
        if (!"OWNER".equalsIgnoreCase(actorRole) && !"ADMIN".equalsIgnoreCase(actorRole)) {
            throw new IllegalArgumentException("Chỉ chủ nhóm hoặc quản trị viên mới có quyền mời thành viên ra khỏi nhóm.");
        }
        if (actorId <= 0 || targetId <= 0) {
            throw new IllegalArgumentException("Thành viên không hợp lệ.");
        }
        if (actorId == targetId) {
            throw new IllegalArgumentException("Chủ nhóm không thể tự xóa chính mình.");
        }
        if (!targetMember) {
            throw new IllegalArgumentException("Thành viên không còn trong nhóm.");
        }
    }
}
