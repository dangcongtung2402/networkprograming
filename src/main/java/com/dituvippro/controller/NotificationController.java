package com.dituvippro.controller;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.component.EmptyStateView;
import com.dituvippro.component.NotificationCell;
import com.dituvippro.model.Notification;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.util.SceneManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.layout.VBox;

public class NotificationController {

    @FXML private VBox notifListContainer;
    private Runnable onUnreadChanged;
    private boolean markingAll;

    public void setOnUnreadChanged(Runnable onUnreadChanged) {
        this.onUnreadChanged = onUnreadChanged;
    }

    @FXML
    public void initialize() {
        loadNotifications();
    }

    java.util.function.Consumer<Notification> open;
    public void loadNotifications() {
        Packet req = new Packet(PacketType.GET_NOTIFICATIONS);
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    Notification[] list = res.getDataAs(Notification[].class);
                    notifListContainer.getChildren().clear();

                    if (list == null || list.length == 0) {
                        EmptyStateView empty = new EmptyStateView(
                                "Chưa có thông báo nào",
                                "Khi bạn nhận được lượt thích, bình luận hoặc lời mời kết bạn, thông báo sẽ hiển thị ở đây.",
                                "",
                                null
                        );
                        notifListContainer.getChildren().add(empty);
                    } else {
                        for (Notification n : list) {
                            NotificationCell cell = new NotificationCell(n, () -> {markRead(n.getId());if(open!=null)open.accept(n);});
                            notifListContainer.getChildren().add(cell);
                        }
                    }
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể tải thông báo: " + rootMessage(ex), true));
            return null;
        });
    }

    @FXML
    public void onMarkAllAsRead() {
        markAllAsRead(true);
    }

    private void markAllAsRead(boolean showConfirmation) {
        if (markingAll) return;
        markingAll = true;
        Packet req = new Packet(PacketType.MARK_ALL_NOTIFICATIONS_READ);
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                markingAll = false;
                if (res.isSuccess()) {
                    if (showConfirmation) SceneManager.showToast("Đã đánh dấu tất cả là đã đọc.", false);
                    if (onUnreadChanged != null) onUnreadChanged.run();
                    loadNotifications();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> {
                markingAll = false;
                SceneManager.showToast("Không thể cập nhật thông báo: " + rootMessage(ex), true);
            });
            return null;
        });
    }

    private void markRead(int id) {
        Packet req = new Packet(PacketType.MARK_NOTIFICATION_READ);
        req.setMessage(String.valueOf(id));
        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    if (onUnreadChanged != null) onUnreadChanged.run();
                    loadNotifications();
                } else {
                    SceneManager.showToast(res.getMessage(), true);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> SceneManager.showToast("Không thể cập nhật thông báo: " + rootMessage(ex), true));
            return null;
        });
    }

    private String rootMessage(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null) root = root.getCause();
        return root.getMessage() != null ? root.getMessage() : "Lỗi kết nối";
    }
}
