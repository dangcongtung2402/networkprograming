package com.dituvippro.client;

import javafx.application.Application;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientApplicationLauncherTest {

    @Test
    void ideMainClassIsAPlainLauncherWhileJavaFxLifecycleLivesSeparately() {
        assertFalse(Application.class.isAssignableFrom(ClientApplication.class),
                "Main class chạy từ IntelliJ không được kế thừa Application");
        assertTrue(Application.class.isAssignableFrom(DiTuVipproApplication.class),
                "Lớp giao diện phải giữ vòng đời JavaFX");
    }
}
