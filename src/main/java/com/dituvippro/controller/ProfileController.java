package com.dituvippro.controller;

import com.dituvippro.client.ClientSession;
import com.dituvippro.client.NetworkClient;
import com.dituvippro.component.AvatarView;
import com.dituvippro.model.User;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.util.SceneManager;
import com.google.gson.JsonObject;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Optional;
import java.util.function.Consumer;

public class ProfileController {

    @FXML private AvatarView profileAvatar;
    @FXML private Label fullNameLabel;
    @FXML private Label usernameLabel;
    @FXML private Label bioLabel;
    @FXML private Label statusLabel;
    @FXML private Label friendCountLabel;
    @FXML private Label postCountLabel;
    @FXML private Button editProfileBtn;
    private Consumer<User> onProfileUpdated;

    public void setOnProfileUpdated(Consumer<User> onProfileUpdated) {
        this.onProfileUpdated = onProfileUpdated;
    }

    @FXML
    public void initialize() {
        loadProfile();
    }

    private void loadProfile() {
        User current = ClientSession.getInstance().getCurrentUser();
        if (current == null) return;

        Packet req = new Packet(PacketType.GET_PROFILE);
        req.setMessage(String.valueOf(current.getId()));

        NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
            Platform.runLater(() -> {
                if (res.isSuccess()) {
                    User u = res.getDataAs(User.class);
                    ClientSession.getInstance().setCurrentUser(u);

                    profileAvatar.setUser(u.getId(), u.getFullName(), u.getAvatarPath(), true);
                    fullNameLabel.setText(u.getFullName());
                    usernameLabel.setText("@" + u.getUsername());
                    bioLabel.setText(u.getBio() != null ? u.getBio() : "Chưa có tiểu sử.");
                    statusLabel.setText("Đang hoạt động");
                    friendCountLabel.setText(String.valueOf(u.getFriendCount()));
                    postCountLabel.setText(String.valueOf(u.getPostCount()));
                    if (onProfileUpdated != null) onProfileUpdated.accept(u);
                }
            });
        });
    }

    @FXML
    public void onChangeAvatar() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Chọn ảnh đại diện mới");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Ảnh (*.png, *.jpg, *.jpeg)", "*.png", "*.jpg", "*.jpeg")
        );
        File file = fc.showOpenDialog(SceneManager.getPrimaryStage());
        if (file != null) {
            if (file.length() > 5 * 1024 * 1024) {
                SceneManager.showToast("Dung lượng ảnh tối đa là 5MB!", true);
                return;
            }
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                String b64 = Base64.getEncoder().encodeToString(bytes);

                JsonObject profileObj = new JsonObject();
                profileObj.addProperty("fullName", fullNameLabel.getText());
                profileObj.addProperty("bio", bioLabel.getText());
                profileObj.addProperty("avatarName", file.getName());
                profileObj.addProperty("avatarData", b64);

                Packet req = Packet.createRequest(PacketType.UPDATE_PROFILE, profileObj);
                NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
                    Platform.runLater(() -> {
                        if (res.isSuccess()) {
                            User updated = res.getDataAs(User.class);
                            ClientSession.getInstance().setCurrentUser(updated);
                            profileAvatar.setUser(updated.getId(), updated.getFullName(), updated.getAvatarPath(), true);
                            if (onProfileUpdated != null) onProfileUpdated.accept(updated);
                            SceneManager.showToast("Đổi ảnh đại diện thành công!", false);
                        } else {
                            SceneManager.showToast(res.getMessage(), true);
                        }
                    });
                });
            } catch (Exception e) {
                SceneManager.showToast("Lỗi xử lý ảnh: " + e.getMessage(), true);
            }
        }
    }

    @FXML
    public void onEditProfile() {
        User u = ClientSession.getInstance().getCurrentUser();
        if (u == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Chỉnh sửa hồ sơ cá nhân");
        dialog.setHeaderText("Cập nhật thông tin hiển thị của bạn");

        DialogPane pane = dialog.getDialogPane();
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField(u.getFullName());
        TextArea bioArea = new TextArea(u.getBio() != null ? u.getBio() : "");
        bioArea.setPrefRowCount(3);

        grid.add(new Label("Họ và tên:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Tiểu sử (Bio):"), 0, 1);
        grid.add(bioArea, 1, 1);

        pane.setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String newName = nameField.getText().trim();
            String newBio = bioArea.getText().trim();

            if (newName.isEmpty()) {
                SceneManager.showToast("Họ tên không được để trống!", true);
                return;
            }

            JsonObject obj = new JsonObject();
            obj.addProperty("fullName", newName);
            obj.addProperty("bio", newBio);

            Packet req = Packet.createRequest(PacketType.UPDATE_PROFILE, obj);
            NetworkClient.getInstance().sendRequestAsync(req).thenAccept(res -> {
                Platform.runLater(() -> {
                    if (res.isSuccess()) {
                        User updated = res.getDataAs(User.class);
                        ClientSession.getInstance().setCurrentUser(updated);
                        if (onProfileUpdated != null) onProfileUpdated.accept(updated);
                        SceneManager.showToast("Cập nhật hồ sơ thành công!", false);
                        loadProfile();
                    } else {
                        SceneManager.showToast(res.getMessage(), true);
                    }
                });
            });
        }
    }
}
