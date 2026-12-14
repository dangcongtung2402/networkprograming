package com.dituvippro.client;

/**
 * Lớp khởi chạy phụ (Launcher) nhằm giải quyết lỗi thiếu thành phần runtime JavaFX
 * khi chạy trực tiếp từ IDE mà không có các cấu hình VM options phức tạp.
 */
public class Launcher {
    public static void main(String[] args) {
        ClientApplication.main(args);
    }
}
