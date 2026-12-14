package com.dituvippro.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ResourceLocatorTest {

    @TempDir
    Path projectDirectory;

    @Test
    void loadsFromSourceResourcesWhenIdeSkippedCopyingResources() throws Exception {
        Path fxml = projectDirectory.resolve("src/main/resources/fxml/ide-only-login.fxml");
        Files.createDirectories(fxml.getParent());
        Files.writeString(fxml, "<StackPane />");

        URL located = locate("/fxml/ide-only-login.fxml", projectDirectory);

        assertNotNull(located, "Phải tìm được FXML trong src/main/resources khi IDE chưa copy resource");
        assertEquals(fxml.toUri(), located.toURI());
    }

    private URL locate(String resourcePath, Path workingDirectory) {
        try {
            Class<?> locatorClass = Class.forName("com.dituvippro.util.ResourceLocator");
            Method method = locatorClass.getDeclaredMethod("find", String.class, Class.class, Path.class);
            method.setAccessible(true);
            return (URL) method.invoke(null, resourcePath, SceneManager.class, workingDirectory);
        } catch (ReflectiveOperationException exception) {
            return null;
        }
    }
}
