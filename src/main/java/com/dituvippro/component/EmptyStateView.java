package com.dituvippro.component;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class EmptyStateView extends VBox {

    private final Label titleLabel;
    private final Label descLabel;
    private final Button actionBtn;

    public EmptyStateView(String title, String description, String buttonText, Runnable onAction) {
        this.setAlignment(Pos.CENTER);
        this.setSpacing(12);
        this.getStyleClass().add("surface");

        titleLabel = new Label(title);
        titleLabel.getStyleClass().add("section");

        descLabel = new Label(description);
        descLabel.getStyleClass().add("meta");
        descLabel.setWrapText(true);

        actionBtn = new Button(buttonText);
        actionBtn.getStyleClass().add("soft");
        actionBtn.setOnAction(e -> {
            if (onAction != null) onAction.run();
        });

        if (buttonText == null || buttonText.isEmpty()) {
            actionBtn.setVisible(false);
            actionBtn.setManaged(false);
        }

        this.getChildren().addAll(titleLabel, descLabel, actionBtn);
    }
}
