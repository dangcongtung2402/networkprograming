package com.dituvippro.controller;

import com.dituvippro.client.ClientEventDispatcher;
import com.dituvippro.client.NetworkClient;
import com.dituvippro.component.EmptyStateView;
import com.dituvippro.component.UserCard;
import com.dituvippro.model.FriendRequest;
import com.dituvippro.model.User;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.util.AsyncErrors;
import com.dituvippro.util.SceneManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class FriendsController implements DisposableController {
    @FXML private Button tabFriendsBtn;
    @FXML private Button tabRequestsBtn;
    @FXML private Button tabSentBtn;
    @FXML private Button tabFindBtn;
    @FXML private VBox searchPane;
    @FXML private TextField searchField;
    @FXML private VBox listContainer;

    private int currentTab = 1;
    private Consumer<User> onOpenChat;
    private ClientEventDispatcher.Subscription requestSubscription;
    private ClientEventDispatcher.Subscription acceptedSubscription;

    public void setOnOpenChat(Consumer<User> onOpenChat) { this.onOpenChat = onOpenChat; }

    @FXML
    public void initialize() {
        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            if (currentTab == 4) searchUsers(newValue.trim());
        });
        requestSubscription = ClientEventDispatcher.getInstance().addListener(
                PacketType.FRIEND_REQUEST_RECEIVED, packet -> reloadCurrentTab());
        acceptedSubscription = ClientEventDispatcher.getInstance().addListener(
                PacketType.FRIEND_ACCEPTED, packet -> reloadCurrentTab());
        onTabFriends();
    }

    @FXML public void onTabFriends() { selectTab(1, tabFriendsBtn); loadFriends(); }
    @FXML public void onTabRequests() { selectTab(2, tabRequestsBtn); loadRequests(); }
    @FXML public void onTabSent() { selectTab(3, tabSentBtn); loadSentRequests(); }
    @FXML public void onTabFind() { selectTab(4, tabFindBtn); searchUsers(searchField.getText().trim()); }
    @FXML public void onSearch() { searchUsers(searchField.getText().trim()); }

    private void selectTab(int tab, Button activeButton) {
        currentTab = tab;
        searchPane.setVisible(tab == 4);
        searchPane.setManaged(tab == 4);
        Button[] tabs = {tabFriendsBtn, tabRequestsBtn, tabSentBtn, tabFindBtn};
        for (Button button : tabs) {
            button.getStyleClass().setAll("button","quiet");
        }
        activeButton.getStyleClass().setAll("button","soft");
    }

    private void reloadCurrentTab() {
        switch (currentTab) {
            case 2 -> loadRequests();
            case 3 -> loadSentRequests();
            case 4 -> searchUsers(searchField.getText().trim());
            default -> loadFriends();
        }
    }

    private void loadFriends() {
        requestUsers(PacketType.GET_FRIENDS, users -> {
            if (users.length == 0) {
                showEmpty("Bạn chưa có bạn bè", "Mở tab Tìm bạn để kết nối với thành viên trong mạng LAN.");
                return;
            }
            for (User user : users) {
                user.setRelationshipStatus("FRIENDS");
                listContainer.getChildren().add(new UserCard(user, null, this::loadFriends, this::openChat));
            }
        }, "Không thể tải bạn bè");
    }

    private void loadRequests() {
        Packet request = new Packet(PacketType.GET_FRIEND_REQUESTS);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (!response.isSuccess()) { SceneManager.showToast(response.getMessage(), true); return; }
            FriendRequest[] requests = response.getDataAs(FriendRequest[].class);
            listContainer.getChildren().clear();
            if (requests == null || requests.length == 0) {
                showEmpty("Không có lời mời kết bạn nào", "Lời mời mới sẽ xuất hiện tại đây.");
                return;
            }
            for (FriendRequest friendRequest : requests) {
                User user = new User(friendRequest.getSenderId(), friendRequest.getSenderUsername(), friendRequest.getSenderFullName());
                user.setAvatarPath(friendRequest.getSenderAvatar());
                user.setRelationshipStatus("PENDING_RECEIVED");
                listContainer.getChildren().add(new UserCard(user, null, this::loadRequests, this::openChat));
            }
        })).exceptionally(ex -> showError("Không thể tải lời mời", ex));
    }

    private void loadSentRequests() {
        Packet request = new Packet(PacketType.GET_SENT_FRIEND_REQUESTS);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (!response.isSuccess()) { SceneManager.showToast(response.getMessage(), true); return; }
            FriendRequest[] requests = response.getDataAs(FriendRequest[].class);
            listContainer.getChildren().clear();
            if (requests == null || requests.length == 0) {
                showEmpty("Chưa gửi lời mời nào", "Các lời mời đang chờ sẽ xuất hiện tại đây.");
                return;
            }
            for (FriendRequest friendRequest : requests) {
                User user = new User(friendRequest.getReceiverId(), friendRequest.getReceiverUsername(), friendRequest.getReceiverFullName());
                user.setAvatarPath(friendRequest.getReceiverAvatar());
                user.setRelationshipStatus("PENDING_SENT");
                listContainer.getChildren().add(new UserCard(user, null, this::loadSentRequests, this::openChat));
            }
        })).exceptionally(ex -> showError("Không thể tải lời mời đã gửi", ex));
    }

    private void searchUsers(String keyword) {
        Packet request = new Packet(PacketType.SEARCH_USERS);
        request.setMessage(keyword);
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> Platform.runLater(() -> {
            if (!response.isSuccess()) { SceneManager.showToast(response.getMessage(), true); return; }
            User[] users = response.getDataAs(User[].class);
            listContainer.getChildren().clear();
            if (users == null || users.length == 0) {
                showEmpty("Không tìm thấy người dùng", "Thử tên hiển thị hoặc @username khác.");
                return;
            }
            for (User user : users) {
                listContainer.getChildren().add(new UserCard(user, null,
                        () -> searchUsers(searchField.getText().trim()), this::openChat));
            }
        })).exceptionally(ex -> showError("Không thể tìm người dùng", ex));
    }

    private void requestUsers(PacketType type, Consumer<User[]> onSuccess, String errorPrefix) {
        NetworkClient.getInstance().sendRequestAsync(new Packet(type)).thenAccept(response -> Platform.runLater(() -> {
            if (response.isSuccess()) {
                listContainer.getChildren().clear();
                User[] users = response.getDataAs(User[].class);
                onSuccess.accept(users == null ? new User[0] : users);
            } else SceneManager.showToast(response.getMessage(), true);
        })).exceptionally(ex -> showError(errorPrefix, ex));
    }

    private void showEmpty(String title, String description) {
        listContainer.getChildren().clear();
        listContainer.getChildren().add(new EmptyStateView(title, description, "", null));
    }

    private void openChat(User user) { if (onOpenChat != null) onOpenChat.accept(user); }

    private Void showError(String prefix, Throwable throwable) {
        Platform.runLater(() -> SceneManager.showToast(prefix + ": " + AsyncErrors.message(throwable), true));
        return null;
    }

    @Override
    public void dispose() {
        if (requestSubscription != null) requestSubscription.close();
        if (acceptedSubscription != null) acceptedSubscription.close();
    }
}
