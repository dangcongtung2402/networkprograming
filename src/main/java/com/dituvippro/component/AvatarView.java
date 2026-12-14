package com.dituvippro.component;

import com.dituvippro.client.NetworkClient;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.protocol.Response;
import com.dituvippro.util.ImageUtils;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class AvatarView extends StackPane {

    private static final Map<String, Image> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> MISSING_CACHE = ConcurrentHashMap.newKeySet();

    private final double radius;
    private final Circle bgCircle;
    private final Label textLabel;
    private final ImageView imageView;
    private final Circle onlineDot;
    private final AtomicLong loadVersion = new AtomicLong();

    /**
     * Constructor mặc định không tham số cho JavaFX FXMLLoader sử dụng.
     * Giá trị bán kính mặc định là 20.
     */
    public static void clearCache(){ IMAGE_CACHE.clear(); MISSING_CACHE.clear(); }
    public AvatarView() {
        this(20.0);
    }

    public AvatarView(double radius) {
        this.radius = radius;
        this.setMinSize(radius * 2,radius * 2);
        this.setPrefSize(radius * 2, radius * 2);
        this.setMaxSize(radius * 2, radius * 2);

        bgCircle = new Circle(radius);
        bgCircle.setFill(Color.web("#5865F2"));

        textLabel = new Label();
        textLabel.getStyleClass().add("initial");

        imageView = new ImageView();
        ImageUtils.makeCircleAvatar(imageView, radius);
        imageView.setVisible(false);

        // Online status dot
        onlineDot = new Circle(radius * 0.28);
        onlineDot.setFill(Color.web("#22C55E"));
        onlineDot.setStroke(Color.WHITE);
        onlineDot.setStrokeWidth(2);
        onlineDot.setVisible(false);
        StackPane.setAlignment(onlineDot, Pos.BOTTOM_RIGHT);

        this.getChildren().addAll(bgCircle, textLabel, imageView, onlineDot);
    }

    public void setUser(String fullName, String avatarPath, boolean isOnline) {
        setUser(0, fullName, avatarPath, isOnline);
    }

    public void setUser(int userId, String fullName, String avatarPath, boolean isOnline) {
        long version = loadVersion.incrementAndGet();
        if (fullName == null || fullName.isEmpty()) fullName = "User";

        String initial = fullName.substring(0, 1).toUpperCase();
        textLabel.setText(initial);
        bgCircle.setFill(Color.web(ImageUtils.getColorForName(fullName)));

        setOnline(isOnline);
        setImage(null);

        if (userId == 0 || avatarPath == null || avatarPath.isBlank()
                || "default_avatar.png".equalsIgnoreCase(avatarPath)) return;

        String cacheKey = userId + ":" + avatarPath;
        if (MISSING_CACHE.contains(cacheKey)) return;
        Image cached = IMAGE_CACHE.get(cacheKey);
        if (cached != null) {
            setImage(cached);
            return;
        }

        Packet request = new Packet(userId<0?PacketType.GROUP_AVATAR:PacketType.GET_AVATAR_IMAGE);
        request.setMessage(String.valueOf(Math.abs(userId)));
        NetworkClient.getInstance().sendRequestAsync(request).thenAccept(response -> {
            if (!response.isSuccess() || response.getData() == null) {
                MISSING_CACHE.add(cacheKey);
                return;
            }
            try {
                Response.PostImageResponse payload = response.getDataAs(Response.PostImageResponse.class);
                byte[] bytes = Base64.getDecoder().decode(payload.getBase64Data());
                Image image = new Image(new ByteArrayInputStream(bytes),192,192,true,true);
                if (image.isError()) return;
                IMAGE_CACHE.put(cacheKey, image);
                Platform.runLater(() -> {
                    if (loadVersion.get() == version) setImage(image);
                });
            } catch (RuntimeException ignored) {
                // Giữ avatar chữ cái khi ảnh trên server không đọc được.
            }
        }).exceptionally(ex -> null);
    }

    public void setOnline(boolean isOnline) {
        onlineDot.setVisible(isOnline);
    }

    public void setImage(Image img) {
        if (img != null) {
            double crop=Math.min(img.getWidth(),img.getHeight());
            imageView.setViewport(new javafx.geometry.Rectangle2D((img.getWidth()-crop)/2,(img.getHeight()-crop)/2,crop,crop));
            imageView.setImage(img);
            imageView.setVisible(true);
            textLabel.setVisible(false);
        } else {
            imageView.setVisible(false);
            textLabel.setVisible(true);
        }
    }
}
