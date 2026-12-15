package com.dituvippro.client;

import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import javafx.application.Platform;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Quản lý kết nối TCP Socket phía JavaFX Client.
 * Hỗ trợ gửi yêu cầu đồng bộ/bất đồng bộ qua CompletableFuture và bắt sự kiện Realtime Server Push.
 */
public class NetworkClient {

    private static final NetworkClient INSTANCE = new NetworkClient();

    private volatile Socket socket;
    private volatile String tlsVersion="",lastConnectionError="";
    public String tlsVersion(){return tlsVersion;}
    public String lastConnectionError(){return lastConnectionError;}
    private final java.util.concurrent.ExecutorService writes=java.util.concurrent.Executors.newSingleThreadExecutor(
        Thread.ofPlatform().name("DTPRO-Writer").daemon().factory());
    private BufferedReader reader;
    private BufferedWriter writer;
    private Thread readThread;
    private volatile boolean isRunning = false;

    // Quản lý các Request đang chờ kết quả trả về theo RequestId
    private final Map<String, CompletableFuture<Packet>> pendingRequests = new ConcurrentHashMap<>();

    private Consumer<Boolean> connectionStatusListener;

    private NetworkClient() {}

    public static NetworkClient getInstance() {
        return INSTANCE;
    }

    public void setConnectionStatusListener(Consumer<Boolean> listener) {
        this.connectionStatusListener = listener;
    }

    /**
     * Kết nối tới máy chủ TCP với IP và Port động (không hardcode)
     */
    public synchronized boolean connect(String host, int port) {
        disconnect();
        try {
            socket = com.dituvippro.protocol.SecureTransport.connect(host,port);
            tlsVersion=((javax.net.ssl.SSLSocket)socket).getSession().getProtocol();
            lastConnectionError="";
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"));
            isRunning = true;

            ClientSession.getInstance().setServerHost(host);
            ClientSession.getInstance().setServerPort(port);
            ClientSession.getInstance().setConnected(true);

            startReaderThread();
            notifyStatus(true);
            System.out.println("[NetworkClient] Kết nối thành công tới TCP Server: " + host + ":" + port);
            return true;
        } catch (Exception e) {
            lastConnectionError=e instanceof java.net.ConnectException?"Máy chủ chưa mở cổng "+port+". Kiểm tra ServerMain và MySQL.":
                e instanceof java.net.SocketTimeoutException?"Máy chủ không phản hồi. Kiểm tra địa chỉ và cổng "+port+".":
                e instanceof java.nio.file.NoSuchFileException?"Thiếu dtpro.cer. Chép chứng chỉ công khai từ máy chủ vào server-data/tls/.":
                e instanceof javax.net.ssl.SSLException?"Lỗi TLS. Cùng máy dùng 127.0.0.1. Nếu đổi IP, chạy lại ServerMain và chép dtpro.cer mới sang máy khách.":"Không kết nối được máy chủ.";
            System.err.println("[NetworkClient] Không thể kết nối tới " + host + ":" + port + " (" + e.getMessage() + ")");
            disconnect();
            notifyStatus(false);
            return false;
        }
    }

    private void startReaderThread() {
        final BufferedReader source = reader;
        readThread = new Thread(() -> {
            try {
                String line;
                while (isRunning && (line = source.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    handleIncomingPacket(line);
                }
            } catch (Exception e) {
                if (isRunning) {
                    System.err.println("[NetworkClient] Mất kết nối tới Server: " + e.getMessage());
                }
            } finally {
                synchronized (NetworkClient.this) {
                    if (reader == source) {
                        disconnect();
                        notifyStatus(false);
                    }
                }
            }
        }, "TCP-Client-Reader");
        readThread.setDaemon(true);
        readThread.start();
    }

    private void handleIncomingPacket(String json) {
        try {
            Packet packet = Packet.fromJson(json);
            if (packet == null) return;

            // Nếu đây là phản hồi cho 1 request đang chờ
            if (packet.getRequestId() != null && pendingRequests.containsKey(packet.getRequestId())) {
                CompletableFuture<Packet> future = pendingRequests.remove(packet.getRequestId());
                if (future != null) {
                    future.complete(packet);
                    return;
                }
            }

            // Ngược lại, đây là sự kiện Realtime Push do Server chủ động gửi xuống
            ClientEventDispatcher.getInstance().dispatch(packet);
        } catch (Exception e) {
            System.err.println("[NetworkClient] Lỗi đọc gói tin: " + e.getMessage());
        }
    }

    /**
     * Gửi Packet và nhận phản hồi dạng Bất đồng bộ (CompletableFuture)
     */
    public CompletableFuture<Packet> sendRequestAsync(Packet packet) {
        CompletableFuture<Packet> future = new CompletableFuture<>();
        if (!isConnected()) {
            future.completeExceptionally(new IOException("Chưa kết nối tới máy chủ TCP!"));
            return future;
        }

        pendingRequests.put(packet.getRequestId(), future);

        Socket source=socket;
        writes.execute(()->{
            try {
                synchronized(NetworkClient.this) {
                    if(source!=socket || future.isDone())throw new IOException("Phiên kết nối đã thay đổi.");
                    sendPacket(packet);
                }
            } catch(Exception ex){
                pendingRequests.remove(packet.getRequestId(),future);
                future.completeExceptionally(ex);
            }
        });
        return future.orTimeout(30, TimeUnit.SECONDS).whenComplete((p,e)->pendingRequests.remove(packet.getRequestId(), future));
    }

    /**
     * Gửi Packet và đợi phản hồi có giới hạn thời gian (Timeout)
     */
    public Packet sendRequest(Packet packet, long timeoutMillis) throws Exception {
        return sendRequestAsync(packet).get(timeoutMillis, TimeUnit.MILLISECONDS);
    }

    public synchronized void sendPacket(Packet packet) throws IOException {
        if (!isConnected() || writer == null) {
            throw new IOException("Socket không sẵn sàng!");
        }
        String json = packet.toJson();
        writer.write(json);
        writer.newLine();
        writer.flush();
    }

    public synchronized void disconnect() {
        isRunning = false;
        ClientSession.getInstance().setConnected(false);

        for (CompletableFuture<Packet> f : pendingRequests.values()) {
            f.completeExceptionally(new IOException("Đã ngắt kết nối máy chủ!"));
        }
        pendingRequests.clear();

        try {
            if (socket != null) socket.close();
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }

    public boolean isConnected() {
        return isRunning && socket != null && !socket.isClosed() && socket.isConnected();
    }

    private void notifyStatus(boolean connected) {
        if (connectionStatusListener != null) {
            var listener=connectionStatusListener;
            Platform.runLater(() -> listener.accept(connected));
        }
    }
}
