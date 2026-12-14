package com.dituvippro.server;

import java.net.InetAddress;
import java.net.BindException;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class ServerMain {

    public static void main(String[] args) {
        int exitCode = run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static int run(String[] args) {
        System.out.println("===============================================================");
        System.out.println("  ĐỒ ÁN LẬP TRÌNH MẠNG: MẠNG XÃ HỘI MINI DESKTOP JAVAFX");
        System.out.println("  PROJECT: LTM-MXH-DiTuVippro (MÁY CHỦ TCP SERVER)");
        System.out.println("===============================================================");

        // Hiển thị danh sách địa chỉ IP trong mạng LAN
        printLanIpAddresses();

        ServerConfig config = new ServerConfig();
        config.load();

        if (args.length > 0) {
            try {
                config.setPort(Integer.parseInt(args[0]));
            } catch (NumberFormatException ignored) {}
        }

        ServerManager server = new ServerManager(config);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (server.isRunning()) {
                System.out.println("\n[ServerMain] Đang nhận tín hiệu tắt máy chủ...");
                server.stop();
            }
        }));

        try {
            server.start();
            return 0;
        } catch (Exception e) {
            System.err.println("[ServerMain] Không thể khởi động máy chủ: "
                    + startupFailureMessage(config, e));
            if (Boolean.getBoolean("dituvippro.debug")) {
                e.printStackTrace();
            } else {
                System.err.println("[ServerMain] Thêm -Ddituvippro.debug=true để xem chi tiết kỹ thuật.");
            }
            return 1;
        }
    }

    static String startupFailureMessage(ServerConfig config, Throwable failure) {
        Throwable current = failure;
        while (current != null) {
            if (current instanceof BindException) {
                return "Cổng TCP " + config.getPort() + " đang được chương trình khác sử dụng. "
                        + "Hãy dừng chương trình đó, đổi server.port trong server.properties "
                        + "hoặc truyền cổng khác khi chạy ServerMain.";
            }
            current = current.getCause();
        }
        String message = failure == null ? null : failure.getMessage();
        return message == null || message.isBlank() ? "Lỗi không xác định." : message;
    }

    private static void printLanIpAddresses() {
        System.out.println("\n[*] CÁC ĐỊA CHỈ IP LAN TRÊN MÁY TÍNH NÀY (HÃY DÙNG ĐỂ KẾT NỐI TỪ CLIENT):");
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (ni.isLoopback() || !ni.isUp()) continue;

                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    // Lọc IPv4 không phải loopback
                    if (addr.getHostAddress().contains(".") && !addr.isLoopbackAddress()) {
                        System.out.println("    -> Interface: [" + ni.getDisplayName() + "] - IP: " + addr.getHostAddress());
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("    -> Không thể dò IP tự động: " + e.getMessage());
        }
        System.out.println();
    }
}
