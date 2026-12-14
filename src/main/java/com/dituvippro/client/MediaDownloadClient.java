package com.dituvippro.client;

import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.google.gson.JsonObject;

import java.util.Base64;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;

public final class MediaDownloadClient {
    public record DownloadedFile(String fileName, String mimeType, byte[] bytes) {}

    private static final MediaDownloadClient INSTANCE = new MediaDownloadClient();
    private final Map<Integer, CompletableFuture<DownloadedFile>> cache = new ConcurrentHashMap<>();

    public void clear(){cache.clear();}
    private MediaDownloadClient() {}

    public static MediaDownloadClient getInstance() { return INSTANCE; }

    public CompletableFuture<DownloadedFile> download(int fileId) {
        if (fileId <= 0) return CompletableFuture.failedFuture(new IllegalArgumentException("Mã tệp không hợp lệ"));
        return cache.computeIfAbsent(fileId, id -> {
            Packet request = new Packet(PacketType.DOWNLOAD_FILE);
            request.setMessage(String.valueOf(id));
            CompletableFuture<DownloadedFile> future = NetworkClient.getInstance().sendRequestAsync(request)
                    .thenApply(response -> {
                        if (!response.isSuccess() || response.getData() == null) {
                            throw new CompletionException(new IllegalStateException(response.getMessage()));
                        }
                        JsonObject data = response.getData().getAsJsonObject();
                        return new DownloadedFile(
                                data.get("fileName").getAsString(),
                                data.get("mimeType").getAsString(),
                                Base64.getDecoder().decode(data.get("base64Data").getAsString()));
                    });
            future.whenComplete((value, error) -> { if (error != null) cache.remove(id); });
            return future;
        });
    }
}
