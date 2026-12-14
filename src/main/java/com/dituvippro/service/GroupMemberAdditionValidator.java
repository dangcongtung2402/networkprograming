package com.dituvippro.service;

final class GroupMemberAdditionValidator {

    private GroupMemberAdditionValidator() {
    }

    static void validate(boolean groupConversation, boolean actorMember,
                         boolean targetAlreadyMember, boolean friends) {
        if (!groupConversation) {
            throw new IllegalArgumentException("Chỉ có thể thêm thành viên vào nhóm chat.");
        }
        if (!actorMember) {
            throw new IllegalArgumentException("Bạn không có quyền thêm thành viên vào nhóm này.");
        }
        if (targetAlreadyMember) {
            throw new IllegalArgumentException("Người này đã ở trong nhóm.");
        }
        if (!friends) {
            throw new IllegalArgumentException("Chỉ có thể thêm bạn bè vào nhóm.");
        }
    }
}
