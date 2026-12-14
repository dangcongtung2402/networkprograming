package com.dituvippro.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class GroupConversationValidator {
    private GroupConversationValidator() {}

    public record ValidatedGroup(String name, List<Integer> memberIds) {}

    public static ValidatedGroup validate(String rawName, int creatorId, List<Integer> rawMemberIds) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.length() < 2 || name.length() > 60) {
            throw new IllegalArgumentException("Tên nhóm phải từ 2 đến 60 ký tự.");
        }

        LinkedHashSet<Integer> unique = new LinkedHashSet<>();
        if (rawMemberIds != null) {
            for (Integer memberId : rawMemberIds) {
                if (memberId != null && memberId > 0 && memberId != creatorId) unique.add(memberId);
            }
        }
        if (unique.isEmpty()) {
            throw new IllegalArgumentException("Hãy chọn ít nhất một người bạn để tạo nhóm.");
        }
        return new ValidatedGroup(name, List.copyOf(new ArrayList<>(unique)));
    }
}
