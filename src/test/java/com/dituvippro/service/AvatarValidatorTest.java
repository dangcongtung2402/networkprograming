package com.dituvippro.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AvatarValidatorTest {

    @Test
    void acceptsPngAndJpegSignatures() {
        assertDoesNotThrow(() -> AvatarValidator.validate("me.png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 1}));
        assertDoesNotThrow(() -> AvatarValidator.validate("me.jpg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1}));
    }

    @Test
    void rejectsWrongSignatureAndOversizeImage() {
        assertThrows(IllegalArgumentException.class,
                () -> AvatarValidator.validate("me.png", new byte[]{1, 2, 3, 4}));
        assertThrows(IllegalArgumentException.class,
                () -> AvatarValidator.validate("me.gif", new byte[]{'G', 'I', 'F'}));
        assertThrows(IllegalArgumentException.class,
                () -> AvatarValidator.validate("me.jpg", new byte[AvatarValidator.MAX_BYTES + 1]));
    }
}
