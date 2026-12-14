package com.dituvippro.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostImageResponseTest {

    @Test
    void readsPostImageOnlyFromThePostStorageDirectory() throws Exception {
        Path directory = Path.of("server-data", "posts");
        Files.createDirectories(directory);
        Path image = Files.createTempFile(directory, "post-image-test-", ".png");
        byte[] expected = new byte[]{1, 3, 5, 7};
        Files.write(image, expected);

        try {
            FileService service = new FileService();
            assertArrayEquals(expected, service.readPostImageBytes(image.toString()));
            assertThrows(SecurityException.class, () -> service.readPostImageBytes("pom.xml"));
        } finally {
            Files.deleteIfExists(image);
        }
    }

    @Test
    void missingPostImageProducesAnIoFailure() {
        FileService service = new FileService();

        assertThrows(IOException.class,
                () -> service.readPostImageBytes("server-data/posts/definitely-missing.png"));
    }
}
