package com.dituvippro.util;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.nio.file.Path;

/**
 * Quản lý chuyển đổi cảnh (Scene) và hiển thị Toast Notifications trong JavaFX
 */
public class SceneManager {

    private static Stage primaryStage;
    private static StackPane rootContainer;
    private static final ToastQueuePolicy TOAST_QUEUE = new ToastQueuePolicy(3_000);
    private static boolean toastShowing;

    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    /**
     * Chuyển sang màn hình FXML mới với cơ chế tìm kiếm tài nguyên fallback thông minh
     */
    public static <T> T switchScene(String fxmlPath, String title, int width, int height) {
        try {
            URL fxmlUrl = findResource(fxmlPath);

            if (fxmlUrl == null) {
                throw new IllegalArgumentException("Không thể định vị được tệp FXML: " + fxmlPath);
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent view = loader.load();

            rootContainer = new StackPane(view);
            var bounds=javafx.stage.Screen.getPrimary().getVisualBounds();
            Scene scene = new Scene(rootContainer, Math.min(width,bounds.getWidth()-24), Math.min(height,bounds.getHeight()-64));
            Theme.apply(scene);

            // Load global CSS an toàn
            URL cssUrl = findResource("/css/global.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }

            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
            primaryStage.sizeToScene();
            primaryStage.centerOnScreen();
            primaryStage.show();

            return loader.getController();
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Lỗi nghiêm trọng khi tải FXML " + fxmlPath + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Tìm tài nguyên cả trong classpath lẫn thư mục nguồn khi IDE chưa kịp copy resource.
     */
    public static URL findResource(String resourcePath) {
        return ResourceLocator.find(resourcePath, SceneManager.class,
                Path.of(System.getProperty("user.dir")));
    }

    /**
     * Hiển thị thông báo Toast nổi nhẹ nhàng không gây crash hoặc gián đoạn
     */
    public static void showToast(String message, boolean isError) {
        showToast((isError ? "error:" : "info:") + message, message, isError);
    }

    public static void showToast(String eventKey, String message, boolean isError) {
        Platform.runLater(() -> {
            if (rootContainer == null) return;
            if (!TOAST_QUEUE.offer(eventKey, message, isError, System.currentTimeMillis())) return;
            showNextToast();
        });
    }

    private static void showNextToast() {
        if (toastShowing || rootContainer == null) return;
        ToastQueuePolicy.ToastRequest request = TOAST_QUEUE.poll();
        if (request == null) return;
        toastShowing = true;

        Label toast = new Label(request.message());
        toast.getStyleClass().add("toast-label");
        toast.setWrapText(true);
        toast.setMouseTransparent(true);
        toast.setMaxWidth(Math.max(220,Math.min(540,rootContainer.getWidth()-48)));
        toast.getStyleClass().add(request.error()?"danger":"toast");
        StackPane.setAlignment(toast, Pos.TOP_CENTER);
        toast.setTranslateY(24);
        toast.setOpacity(0);

        rootContainer.getChildren().add(toast);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(250), toast);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        PauseTransition stay = new PauseTransition(Duration.millis(2500));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(350), toast);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> {
            rootContainer.getChildren().remove(toast);
            toastShowing = false;
            showNextToast();
        });

        fadeIn.setOnFinished(e -> stay.play());
        stay.setOnFinished(e -> fadeOut.play());
        fadeIn.play();
    }
}
