package com.dituvippro.client;

import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import javafx.application.Platform;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Điều phối các sự kiện Realtime Server Push tới các Controller giao diện JavaFX.
 * Mọi callback tới UI đều được tự động bọc bằng Platform.runLater() để đảm bảo an toàn luồng!
 */
public class ClientEventDispatcher {

    @FunctionalInterface
    public interface Subscription extends AutoCloseable {
        @Override
        void close();
    }

    private static final ClientEventDispatcher INSTANCE = new ClientEventDispatcher();
    private final Map<PacketType, List<Consumer<Packet>>> listeners = new ConcurrentHashMap<>();

    private ClientEventDispatcher() {}

    public static ClientEventDispatcher getInstance() {
        return INSTANCE;
    }

    public synchronized Subscription addListener(PacketType type, Consumer<Packet> listener) {
        listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(listener);
        return () -> removeListener(type, listener);
    }

    public synchronized void removeListener(PacketType type, Consumer<Packet> listener) {
        List<Consumer<Packet>> list = listeners.get(type);
        if (list != null) {
            list.remove(listener);
        }
    }

    public void dispatch(Packet packet) {
        if (packet == null || packet.getType() == null) return;

        List<Consumer<Packet>> list = listeners.get(packet.getType());
        if (list != null) {
            for (Consumer<Packet> consumer : list) {
                Platform.runLater(() -> {
                    try {
                        consumer.accept(packet);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            }
        }
    }

    void dispatchImmediatelyForTest(Packet packet) {
        if (packet == null || packet.getType() == null) return;
        List<Consumer<Packet>> list = listeners.get(packet.getType());
        if (list == null) return;
        for (Consumer<Packet> consumer : list) {
            consumer.accept(packet);
        }
    }
}
