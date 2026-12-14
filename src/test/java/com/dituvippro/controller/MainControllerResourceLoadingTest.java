package com.dituvippro.controller;

import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URL;

import com.dituvippro.util.SceneManager;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MainControllerResourceLoadingTest {

    @TempDir
    Path projectDirectory;

    @Test
    void loadsNestedViewFromSourceResourcesWhenIdeSkippedCopyingResources() throws Exception {
        Path fxml = projectDirectory.resolve("src/main/resources/fxml/ide-only-view.fxml");
        Files.createDirectories(fxml.getParent());
        Files.writeString(fxml, """
                <?xml version="1.0" encoding="UTF-8"?>
                <?import javafx.scene.layout.StackPane?>
                <StackPane xmlns:fx="http://javafx.com/fxml/1" />
                """);

        MainController controller = new MainController();
        StackPane contentArea = new StackPane();
        Field contentAreaField = MainController.class.getDeclaredField("contentArea");
        contentAreaField.setAccessible(true);
        contentAreaField.set(controller, contentArea);

        String originalWorkingDirectory = System.getProperty("user.dir");
        System.setProperty("user.dir", projectDirectory.toString());
        try {
            assertDoesNotThrow(() -> controller.loadView("/fxml/ide-only-view.fxml", null));
            assertEquals(1, contentArea.getChildren().size(),
                    "Màn hình con phải được gắn vào vùng nội dung");
        } finally {
            System.setProperty("user.dir", originalWorkingDirectory);
        }
    }

    @Test
    void declaresGroupCallFxmlWithItsControllerContract() throws Exception {
        URL fxml = SceneManager.findResource("/fxml/group-call.fxml");
        assertNotNull(fxml, "Phải đóng gói giao diện gọi nhóm");

        String markup = Files.readString(Path.of(fxml.toURI()));
        assertEquals(true, markup.contains(
                "fx:controller=\"com.dituvippro.controller.GroupCallController\""));
        assertEquals(true, markup.contains("onAction=\"#onAcceptCall\""));
        assertEquals(true, markup.contains("onAction=\"#onRejectCall\""));
        assertEquals(true, markup.contains("onAction=\"#onLeaveCall\""));
        assertDoesNotThrow(() -> GroupCallController.class.getDeclaredMethod("onAcceptCall"));
        assertDoesNotThrow(() -> GroupCallController.class.getDeclaredMethod("onRejectCall"));
        assertDoesNotThrow(() -> GroupCallController.class.getDeclaredMethod("onLeaveCall"));
    }
}
