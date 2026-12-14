package com.dituvippro.service;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

class GroupMemberAdditionValidatorTest {

    @Test
    void acceptsAFriendWhoIsNotYetInAGroup() {
        assertDoesNotThrow(() -> validate(true, true, false, true));
    }

    @Test
    void rejectsAddingSomeoneToADirectConversation() {
        assertThrows(IllegalArgumentException.class,
                () -> validate(false, true, false, true));
    }

    @Test
    void rejectsActorsOutsideTheGroup() {
        assertThrows(IllegalArgumentException.class,
                () -> validate(true, false, false, true));
    }

    @Test
    void rejectsExistingMembersAndNonFriends() {
        assertThrows(IllegalArgumentException.class,
                () -> validate(true, true, true, true));
        assertThrows(IllegalArgumentException.class,
                () -> validate(true, true, false, false));
    }

    private static void validate(boolean group, boolean actorMember,
                                 boolean targetMember, boolean friends) {
        try {
            Class<?> validator = Class.forName("com.dituvippro.service.GroupMemberAdditionValidator");
            Method method = validator.getDeclaredMethod(
                    "validate", boolean.class, boolean.class, boolean.class, boolean.class);
            method.setAccessible(true);
            method.invoke(null, group, actorMember, targetMember, friends);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) throw runtimeException;
            throw new RuntimeException(cause);
        } catch (ReflectiveOperationException exception) {
            fail("Chưa có bộ kiểm tra quy tắc thêm thành viên nhóm", exception);
        }
    }
}
