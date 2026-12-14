package com.dituvippro.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GroupMemberRemovalPolicyTest {

    @Test
    void ownerCanRemoveDistinctCurrentMember() {
        assertDoesNotThrow(() -> GroupMemberRemovalPolicy.validate(
                true, "OWNER", true, 2, 9));
    }

    @Test
    void administratorCanRemoveAnotherMemberButNotSelf(){
        assertDoesNotThrow(()->GroupMemberRemovalPolicy.validate(true,"ADMIN",true,2,9));
        assertThrows(IllegalArgumentException.class,()->GroupMemberRemovalPolicy.validate(true,"ADMIN",true,2,2));
    }

    @Test
    void regularMemberCannotRemoveAnyone() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GroupMemberRemovalPolicy.validate(true, "MEMBER", true, 2, 9));
        assertEquals("Chỉ chủ nhóm hoặc quản trị viên mới có quyền mời thành viên ra khỏi nhóm.", error.getMessage());
    }

    @Test
    void ownerCannotRemoveSelf() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GroupMemberRemovalPolicy.validate(true, "OWNER", true, 2, 2));
        assertEquals("Chủ nhóm không thể tự xóa chính mình.", error.getMessage());
    }

    @Test
    void missingTargetCannotBeRemoved() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GroupMemberRemovalPolicy.validate(true, "OWNER", false, 2, 9));
        assertEquals("Thành viên không còn trong nhóm.", error.getMessage());
    }

    @Test
    void directConversationCannotUseGroupRemoval() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> GroupMemberRemovalPolicy.validate(false, "OWNER", true, 2, 9));
        assertEquals("Cuộc trò chuyện không phải nhóm.", error.getMessage());
    }
}
