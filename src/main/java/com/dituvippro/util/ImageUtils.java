package com.dituvippro.util;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.io.ByteArrayInputStream;
import java.util.Base64;

/**
 * Tiện ích xử lý hình ảnh trong JavaFX: avatar bo tròn, load ảnh từ Base64 hoặc bytes
 */
public class ImageUtils {

    /**
     * Cắt ảnh thành hình tròn (Circular Clip) cho Avatar
     */
    public static void makeCircleAvatar(ImageView imageView, double radius) {
        imageView.setFitWidth(radius * 2);
        imageView.setFitHeight(radius * 2);
        imageView.setPreserveRatio(false);

        Circle clip = new Circle(radius, radius, radius);
        imageView.setClip(clip);
    }

    /**
     * Tạo avatar từ chuỗi Base64
     */
    public static Image imageFromBase64(String base64) {
        try {
            if (base64 == null || base64.isEmpty()) return null;
            byte[] bytes = Base64.getDecoder().decode(base64);
            return new Image(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Sinh màu nền ngẫu nhiên hài hòa dựa theo tên người dùng
     */
    public static String getColorForName(String name) {
        if (name == null || name.isEmpty()) return "#5865F2";
        String[] colors = {
                "#5865F2", "#3B82F6", "#10B981", "#8B5CF6",
                "#EC4899", "#F59E0B", "#06B6D4", "#6366F1"
        };
        int hash = Math.abs(name.hashCode());
        return colors[hash % colors.length];
    }
}
