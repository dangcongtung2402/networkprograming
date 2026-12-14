package com.dituvippro.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.UUID;

/**
 * Cấu trúc chuẩn của một gói tin trao đổi qua mạng (TCP Packet)
 * Được tuần tự hóa / giải tuần tự hóa dưới định dạng JSON UTF-8.
 */
public class Packet {
    private static final Gson GSON = new GsonBuilder()
            .setDateFormat("yyyy-MM-dd HH:mm:ss")
            .create();

    private PacketType type;
    private String requestId;
    private boolean success;
    private String message;
    private JsonElement data;
    private long timestamp;

    public Packet() {
        this.requestId = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
    }

    public Packet(PacketType type) {
        this();
        this.type = type;
    }

    public Packet(PacketType type, JsonElement data) {
        this(type);
        this.data = data;
    }

    public static Packet createRequest(PacketType type, Object dataObj) {
        Packet packet = new Packet(type);
        if (dataObj != null) {
            packet.setData(GSON.toJsonTree(dataObj));
        }
        return packet;
    }

    public static Packet createSuccessResponse(String requestId, PacketType type, String message, Object dataObj) {
        Packet packet = new Packet(type);
        packet.setRequestId(requestId);
        packet.setSuccess(true);
        packet.setMessage(message);
        if (dataObj != null) {
            packet.setData(GSON.toJsonTree(dataObj));
        }
        return packet;
    }

    public static Packet createErrorResponse(String requestId, PacketType type, String message) {
        Packet packet = new Packet(type);
        packet.setRequestId(requestId);
        packet.setSuccess(false);
        packet.setMessage(message);
        return packet;
    }

    public static Packet createEvent(PacketType type, Object dataObj) {
        Packet packet = new Packet(type);
        packet.setSuccess(true);
        if (dataObj != null) {
            packet.setData(GSON.toJsonTree(dataObj));
        }
        return packet;
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static Packet fromJson(String json) {
        return GSON.fromJson(json, Packet.class);
    }

    // Getters and Setters
    public PacketType getType() {
        return type;
    }

    public void setType(PacketType type) {
        this.type = type;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public JsonElement getData() {
        return data;
    }

    public void setData(JsonElement data) {
        this.data = data;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public <T> T getDataAs(Class<T> clazz) {
        if (data == null) return null;
        return GSON.fromJson(data, clazz);
    }

    @Override
    public String toString() {
        return "Packet{" +
                "type=" + type +
                ", requestId='" + requestId + '\'' +
                ", success=" + success +
                ", message='" + message + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
