package com.dituvippro.server;

import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý danh sách các Client đang Online đồng thời theo Thread-safe
 * Map: UserId -> ClientHandler
 */
public class OnlineUserManager {

    private static final Map<Integer, ClientHandler> onlineUsers = new ConcurrentHashMap<>();

    public static void registerUser(int userId, ClientHandler handler) {
        ClientHandler old = onlineUsers.put(userId, handler);
        if (old != null && old != handler) {
            old.closeConnection("Tài khoản của bạn đã được đăng nhập từ một thiết bị khác.");
        }
        System.out.println("[OnlineUserManager] User ID " + userId + " đã kết nối Online. Hiện có: " + onlineUsers.size() + " client.");
        broadcastStatus(userId, true);
    }

    public static void unregisterUser(int userId,ClientHandler expected) {
        if (userId > 0 && onlineUsers.remove(userId,expected)) {
            System.out.println("[OnlineUserManager] User ID " + userId + " đã ngắt kết nối Offline. Còn lại: " + onlineUsers.size() + " client.");
            broadcastStatus(userId, false);
        }
    }

    public static ClientHandler getHandler(int userId) {
        return onlineUsers.get(userId);
    }

    public static boolean isOnline(int userId) {
        return onlineUsers.containsKey(userId);
    }

    public static Collection<ClientHandler> getAllClients() {
        return Collections.unmodifiableCollection(onlineUsers.values());
    }

    public static Set<Integer> getOnlineUserIds() {
        return Collections.unmodifiableSet(Set.copyOf(onlineUsers.keySet()));
    }

    /**
     * Gửi gói tin Realtime trực tiếp tới 1 User đích
     */
    public static boolean sendToUser(int targetUserId, Packet packet) {
        ClientHandler handler = onlineUsers.get(targetUserId);
        if (handler != null && handler.isConnected()) {
            handler.sendPacket(packet);
            return true;
        }
        return false;
    }

    /**
     * Broadcast thông báo Online / Offline cho tất cả các Client khác
     */
    public static void broadcastStatus(int userId, boolean isOnline) {
        Packet packet = new Packet(isOnline ? PacketType.USER_ONLINE : PacketType.USER_OFFLINE);
        packet.setMessage(String.valueOf(userId));
        for (Map.Entry<Integer, ClientHandler> entry : onlineUsers.entrySet()) {
            if (entry.getKey() != userId) {
                entry.getValue().sendPacket(packet);
            }
        }
    }
}
