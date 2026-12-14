package com.dituvippro.client;

import com.dituvippro.util.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

/** Vòng đời JavaFX thực tế của ứng dụng client. */
public final class DiTuVipproApplication extends Application {

    @Override
    public void start(Stage stage) {
        SceneManager.setPrimaryStage(stage);
        stage.setTitle("DTPRO Social");
        com.dituvippro.util.Theme.init();
        stage.getIcons().add(new javafx.scene.image.Image(SceneManager.findResource("/assets/dt.png").toExternalForm()));
        stage.setMinWidth(680);
        stage.setMinHeight(540);

        SceneManager.switchScene(
                "/fxml/login.fxml",
                "DTPRO Social · Đăng nhập",
                1100,
                740);

        stage.setOnCloseRequest(event -> {
            NetworkClient.getInstance().disconnect();
            System.exit(0);
        });
    }
}
