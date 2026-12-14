package com.dituvippro.component;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.model.User;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.util.SceneManager;
import com.dituvippro.util.AsyncErrors;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class UserCard extends HBox {

    private final User user;
    private final Consumer<User> onProfileClick;
    private final Runnable onActionComplete;
    private final Consumer<User> onMessageClick;

    public UserCard(User user, Consumer<User> onProfileClick, Runnable onActionComplete) {
        this(user, onProfileClick, onActionComplete, null);
    }

    public UserCard(User user, Consumer<User> onProfileClick, Runnable onActionComplete,
                    Consumer<User> onMessageClick) {
        this.user = user;
        this.onProfileClick = onProfileClick;
        this.onActionComplete = onActionComplete;
        this.onMessageClick = onMessageClick;

        this.setAlignment(Pos.CENTER_LEFT);
        this.setPadding(new Insets(12, 16, 12, 16));
        this.setSpacing(14);
        this.getStyleClass().add("surface");

        AvatarView avatar = new AvatarView(22);
        avatar.setUser(user.getId(), user.getFullName(), user.getAvatarPath(), user.isOnline());

        VBox info = new VBox(2);
        Label nameLabel = new Label(user.getFullName());
        nameLabel.getStyleClass().add("strong");
        nameLabel.setOnMouseClicked(e -> {
            if (onProfileClick != null) onProfileClick.accept(user);
        });

        Label userLabel = new Label("@" + user.getUsername());
        userLabel.getStyleClass().add("meta");

        if (user.getBio() != null && !user.getBio().isEmpty()) {
            Label bioLabel = new Label(user.getBio());
            bioLabel.getStyleClass().add("meta");
            info.getChildren().addAll(nameLabel, userLabel, bioLabel);
        } else {
            info.getChildren().addAll(nameLabel, userLabel);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        buildActions(actions);

        this.getChildren().addAll(avatar, info, spacer, actions);
    }

    private void buildActions(HBox container) {
        String status = user.getRelationshipStatus() != null ? user.getRelationshipStatus() : "NONE";

        switch (status) {
            case "NONE":
                Button addBtn = new Button("Kết bạn");
                stylePrimary(addBtn);
                addBtn.setOnAction(e -> sendFriendRequest());
                container.getChildren().add(addBtn);
                break;

            case "PENDING_SENT":
                Button sentBtn = new Button("Đã gửi lời mời");
                styleMuted(sentBtn);
                container.getChildren().add(sentBtn);
                break;

            case "PENDING_RECEIVED":
                Button acceptBtn = new Button("Chấp nhận");
                stylePrimary(acceptBtn);
                acceptBtn.setOnAction(e -> acceptFriendRequest());

                Button rejectBtn = new Button("Từ chối");
                styleDanger(rejectBtn);
                rejectBtn.setOnAction(e -> rejectFriendRequest());

                container.getChildren().addAll(acceptBtn, rejectBtn);
                break;

            case "FRIENDS":
                Button msgBtn = new Button("Nhắn tin");
                stylePrimary(msgBtn);
                msgBtn.setOnAction(e -> {
                    if (onMessageClick != null) {
                        onMessageClick.accept(user);
                    } else {
                        SceneManager.showToast("Không thể mở cuộc trò chuyện lúc này.", true);
                    }
                });

                Button unfriendBtn = new Button("Hủy kết bạn");
                styleDanger(unfriendBtn);
                unfriendBtn.setOnAction(e -> removeFriend());

                container.getChildren().addAll(msgBtn, unfriendBtn);
                break;
        }
    }

    private void sendFriendRequest() {
        Packet req = new Packet(PacketType.SEND_FRIEND_REQUEST);
        req.setMessage(String.valueOf(user.getId()));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    SceneManager.showToast("Đã gửi lời mời kết bạn!", false);
                    user.setRelationshipStatus("PENDING_SENT");
                    if (onActionComplete != null) onActionComplete.run();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(this::showNetworkError);
    }

    private void acceptFriendRequest() {
        Packet req = new Packet(PacketType.ACCEPT_FRIEND_REQUEST);
        req.setMessage(String.valueOf(user.getId()));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    SceneManager.showToast("Đã chấp nhận kết bạn!", false);
                    user.setRelationshipStatus("FRIENDS");
                    if (onActionComplete != null) onActionComplete.run();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(this::showNetworkError);
    }

    private void rejectFriendRequest() {
        Packet req = new Packet(PacketType.REJECT_FRIEND_REQUEST);
        req.setMessage(String.valueOf(user.getId()));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    SceneManager.showToast("Đã từ chối lời mời.", false);
                    user.setRelationshipStatus("NONE");
                    if (onActionComplete != null) onActionComplete.run();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(this::showNetworkError);
    }

    private void removeFriend() {
        Packet req = new Packet(PacketType.REMOVE_FRIEND);
        req.setMessage(String.valueOf(user.getId()));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    SceneManager.showToast("Đã hủy kết bạn.", false);
                    user.setRelationshipStatus("NONE");
                    if (onActionComplete != null) onActionComplete.run();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(this::showNetworkError);
    }

    private Void showNetworkError(Throwable throwable) {
        Platform.runLater(() -> SceneManager.showToast(
                "Lỗi kết nối: " + AsyncErrors.message(throwable), true));
        return null;
    }

    private void stylePrimary(Button btn) {
        btn.getStyleClass().add("soft");
    }

    private void styleMuted(Button btn) {
        btn.getStyleClass().add("quiet");
    }

    private void styleDanger(Button btn) {
        btn.getStyleClass().add("error-note");
    }
}
