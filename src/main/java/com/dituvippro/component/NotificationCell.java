package com.dituvippro.component;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.model.Notification;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.util.SceneManager;
import com.dituvippro.util.TimeUtils;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;

public class NotificationCell extends HBox {

    public NotificationCell(Notification notif, Runnable onActionRefresh) {
        this.setAlignment(Pos.CENTER_LEFT);
        this.setPadding(new Insets(12, 16, 12, 16));
        this.setSpacing(12);

        String bg = notif.isRead() ? "#FFFFFF" : "#F5F3FF";
        getStyleClass().add(notif.isRead()?"surface":"unread");

        AvatarView avatar = new AvatarView(18);
        avatar.setUser(notif.getSenderId(), notif.getSenderFullName(), notif.getSenderAvatar(), false);

        VBox contentBox = new VBox(2);
        Label text = new Label(notif.getContent());
        text.getStyleClass().add("caption");
        text.setWrapText(true);

        Label time = new Label(TimeUtils.formatRelativeTime(notif.getCreatedAt()));
        time.getStyleClass().add("meta");
        contentBox.getChildren().addAll(text, time);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        this.getChildren().addAll(avatar, contentBox, spacer);

        // Xử lý nút bấm trực tiếp cho Lời mời kết bạn
        if ("FRIEND_REQUEST".equals(notif.getType()) && !notif.isRead()) {
            Button acceptBtn = new Button("Chấp nhận");
            acceptBtn.getStyleClass().add("soft");
            acceptBtn.setOnAction(e -> {
                e.consume();
                handleRequest(notif.getSenderId(), PacketType.ACCEPT_FRIEND_REQUEST, "Đã trở thành bạn bè!", onActionRefresh);
            });

            Button rejectBtn = new Button("Xóa");
            rejectBtn.getStyleClass().add("meta");
            rejectBtn.setOnAction(e -> {
                e.consume();
                handleRequest(notif.getSenderId(), PacketType.REJECT_FRIEND_REQUEST, "Đã bỏ qua lời mời.", onActionRefresh);
            });

            HBox btnBox = new HBox(6, acceptBtn, rejectBtn);
            this.getChildren().add(btnBox);
        }

        if (!notif.isRead()) {
            Circle dot = new Circle(4, Color.web("#5865F2"));
            this.getChildren().add(dot);
        }

        this.setOnMouseClicked(e -> {
            if (onActionRefresh != null) onActionRefresh.run();
        });
    }

    private void handleRequest(int senderId, PacketType type, String successMsg, Runnable callback) {
        Packet req = new Packet(type);
        req.setMessage(String.valueOf(senderId));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    SceneManager.showToast(successMsg, false);
                    if (callback != null) callback.run();
                }
            });
        });
    }
}
