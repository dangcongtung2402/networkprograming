package com.dituvippro.audio;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class GroupPcmMixer {
    private final int maxFramesPerSpeaker;
    private final Map<Integer, ArrayDeque<byte[]>> framesBySpeaker = new LinkedHashMap<>();

    public GroupPcmMixer(int maxFramesPerSpeaker) {
        if (maxFramesPerSpeaker <= 0) {
            throw new IllegalArgumentException("Giới hạn hàng đợi phải là số dương.");
        }
        this.maxFramesPerSpeaker = maxFramesPerSpeaker;
    }

    public synchronized void offer(int senderId, byte[] frame) {
        if (senderId <= 0 || frame == null || frame.length < 2) return;
        ArrayDeque<byte[]> queue = framesBySpeaker.computeIfAbsent(senderId, ignored -> new ArrayDeque<>());
        if (queue.size() >= maxFramesPerSpeaker) queue.pollFirst();
        queue.offerLast(Arrays.copyOf(frame, frame.length));
        notifyAll();
    }

    public synchronized byte[] takeMixedFrame(int maxFrameBytes) throws InterruptedException {
        if (maxFrameBytes < 2) throw new IllegalArgumentException("Kích thước khung không hợp lệ.");
        while (!hasFrames()) wait();

        List<byte[]> frames = new ArrayList<>();
        int outputLength = 0;
        Iterator<Map.Entry<Integer, ArrayDeque<byte[]>>> iterator = framesBySpeaker.entrySet().iterator();
        while (iterator.hasNext()) {
            ArrayDeque<byte[]> queue = iterator.next().getValue();
            byte[] frame = queue.pollFirst();
            if (frame != null) {
                frames.add(frame);
                outputLength = Math.max(outputLength, Math.min(frame.length, maxFrameBytes));
            }
            if (queue.isEmpty()) iterator.remove();
        }

        outputLength -= outputLength % 2;
        byte[] mixed = new byte[outputLength];
        for (int offset = 0; offset < outputLength; offset += 2) {
            int sum = 0;
            for (byte[] frame : frames) {
                if (offset + 1 >= frame.length) continue;
                sum += (short) ((frame[offset] & 0xff) | (frame[offset + 1] << 8));
            }
            int saturated = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sum));
            mixed[offset] = (byte) (saturated & 0xff);
            mixed[offset + 1] = (byte) ((saturated >> 8) & 0xff);
        }
        return mixed;
    }

    public synchronized void clear() {
        framesBySpeaker.clear();
    }

    private boolean hasFrames() {
        return framesBySpeaker.values().stream().anyMatch(queue -> !queue.isEmpty());
    }
}
