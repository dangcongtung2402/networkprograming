package com.dituvippro.client;

import javafx.application.Application;

/**
 * Điểm vào thuần Java để IntelliJ/JDK có thể khởi động JavaFX khi các thư viện
 * JavaFX đang được đặt trên classpath thay vì module-path.
 */
public final class ClientApplication {
    private ClientApplication() {}

    public static void main(String[] args) {
        Application.launch(DiTuVipproApplication.class, args);
    }
}
