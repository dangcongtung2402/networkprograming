package com.dituvippro.server;

import org.junit.jupiter.api.Test;

import java.net.BindException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerMainTest {

    @Test
    void explainsWhenConfiguredTcpPortIsAlreadyInUse() {
        ServerConfig config = new ServerConfig();
        config.setPort(5000);

        assertEquals(
                "Cổng TCP 5000 đang được chương trình khác sử dụng. "
                        + "Hãy dừng chương trình đó, đổi server.port trong server.properties "
                        + "hoặc truyền cổng khác khi chạy ServerMain.",
                ServerMain.startupFailureMessage(config, new BindException("Address already in use")));
    }
}
