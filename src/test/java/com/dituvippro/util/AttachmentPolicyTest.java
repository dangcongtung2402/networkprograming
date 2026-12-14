package com.dituvippro.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttachmentPolicyTest {

    @Test
    void acceptsEachAttachmentAtItsLimit() {
        assertDoesNotThrow(() -> FileUtils.validateAttachment("IMAGE", FileUtils.MAX_IMAGE_SIZE));
        assertDoesNotThrow(() -> FileUtils.validateAttachment("VOICE", FileUtils.MAX_VOICE_SIZE));
        assertDoesNotThrow(() -> FileUtils.validateAttachment("FILE", FileUtils.MAX_FILE_SIZE));
    }

    @Test
    void rejectsOversizeAndEmptyAttachments() {
        assertThrows(IllegalArgumentException.class,
                () -> FileUtils.validateAttachment("IMAGE", FileUtils.MAX_IMAGE_SIZE + 1));
        assertThrows(IllegalArgumentException.class,
                () -> FileUtils.validateAttachment("VOICE", 0));
    }
}
