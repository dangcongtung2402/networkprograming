package com.dituvippro.controller;

import com.dituvippro.model.Conversation;
import com.dituvippro.model.User;

public final class ChatTargetResolver {

    private ChatTargetResolver() {}

    public static Conversation resolve(User target, Conversation[] conversations) {
        if (target == null) {
            throw new IllegalArgumentException("Người nhận không hợp lệ");
        }

        if (conversations != null) {
            for (Conversation conversation : conversations) {
                if (conversation != null && conversation.getOtherUserId() == target.getId()) {
                    return conversation;
                }
            }
        }

        Conversation draft = new Conversation();
        draft.setId(0);
        draft.setType("DIRECT");
        draft.setOtherUserId(target.getId());
        draft.setOtherFullName(target.getFullName());
        draft.setOtherUsername(target.getUsername());
        draft.setOtherAvatar(target.getAvatarPath());
        draft.setOtherOnline(target.isOnline());
        return draft;
    }

    public static Conversation findById(int conversationId, Conversation[] conversations) {
        if (conversationId <= 0 || conversations == null) return null;
        for (Conversation conversation : conversations) {
            if (conversation != null && conversation.getId() == conversationId) {
                return conversation;
            }
        }
        return null;
    }
}
