package com.dituvippro.server;

import com.dituvippro.database.DBConnection;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Quản lý vòng đời ServerSocket TCP và Thread Pool đa luồng.
 */
public class ServerManager {

    private final ServerConfig config;
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private volatile boolean isRunning = false;

    public ServerManager(ServerConfig config) {
        this.config = config;
    }

    public void start() throws IOException {
        // Khởi tạo kết nối CSDL MySQL
        System.out.println("[ServerMain] Đang kết nối MySQL " + config.getDbHost() + ":" + config.getDbPort() + " …");
        DBConnection.init(
                config.getDbHost(),
                config.getDbPort(),
                config.getDbName(),
                config.getDbUser(),
                config.getDbPassword(),
                config.isDbTls(),
                config.isDbSeedDemo()
        );

        try {
            serverSocket = com.dituvippro.protocol.SecureTransport.listen(config.getPort(),null);
        } catch (IOException exception) {
            DBConnection.close();
            throw exception;
        }
        System.out.println("[ServerMain] Chứng chỉ công khai TLS: "
                + com.dituvippro.protocol.SecureTransport.CERT.toAbsolutePath());
        threadPool = Executors.newFixedThreadPool(config.getMaxThreads());
        isRunning = true;

        System.out.println("===============================================================");
        System.out.println("  MÁY CHỦ TCP SERVER LTM-MXH-DiTuVippro ĐÃ SẴN SÀNG HOẠT ĐỘNG");
        System.out.println("  Lắng nghe trên Port: " + config.getPort());
        System.out.println("  Thread Pool: " + config.getMaxThreads() + " worker threads");
        System.out.println("===============================================================");

        while (isRunning) {
            try {
                Socket clientSocket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(clientSocket, this);
                threadPool.execute(handler);
            } catch (IOException e) {
                if (!isRunning) {
                    System.out.println("[ServerManager] Máy chủ đã dừng tiếp nhận kết nối mới.");
                    break;
                }
                System.err.println("[ServerManager] Lỗi accept client socket: " + e.getMessage());
            }
        }
    }

    public void stop() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}

        if (threadPool != null) {
            threadPool.shutdownNow();
        }

        DBConnection.close();
        System.out.println("[ServerManager] Máy chủ TCP đã tắt an toàn.");
    }

    public boolean isRunning() {
        return isRunning;
    }
}
