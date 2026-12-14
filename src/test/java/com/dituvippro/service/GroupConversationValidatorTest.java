package com.dituvippro.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroupConversationValidatorTest {

    @Test
    void trimsNameAndRemovesCreatorAndDuplicateMembers() {
        GroupConversationValidator.ValidatedGroup group =
                GroupConversationValidator.validate("  Nhóm học Java  ", 1, List.of(2, 2, 1, 3));

        assertEquals("Nhóm học Java", group.name());
        assertEquals(List.of(2, 3), group.memberIds());
    }

    @Test
    void rejectsShortNameAndNoFriend() {
        assertThrows(IllegalArgumentException.class,
                () -> GroupConversationValidator.validate("A", 1, List.of(2)));
        assertThrows(IllegalArgumentException.class,
                () -> GroupConversationValidator.validate("Nhóm", 1, List.of(1, 1)));
    }
}
