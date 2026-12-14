package com.dituvippro.audio;

import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayOutputStream;

public final class VoiceRecorder implements AutoCloseable {
    public static final long MAX_DURATION_MILLIS = 60_000;

    public record Recording(byte[] wavBytes, long durationMillis) {}

    private final Object lock = new Object();
    private volatile boolean recording;
    private TargetDataLine line;
    private ByteArrayOutputStream pcm;
    private Thread captureThread;
    private long startedAt;
    private Runnable onLimitReached;

    public void start(Runnable onLimitReached) throws LineUnavailableException {
        synchronized (lock) {
            if (recording) throw new IllegalStateException("Đang ghi âm.");
            line = AudioDevices.openMicrophone();
            pcm = new ByteArrayOutputStream();
            this.onLimitReached = onLimitReached;
            recording = true;
            startedAt = System.currentTimeMillis();
            line.start();
            captureThread = new Thread(this::captureLoop, "voice-recorder");
            captureThread.setDaemon(true);
            captureThread.start();
        }
    }

    private void captureLoop() {
        byte[] buffer = new byte[3_200];
        var input=line;
        var output=pcm;
        while (recording) {
            int read = input.read(buffer, 0, buffer.length);
            if (read > 0) output.write(buffer, 0, read);
            if (System.currentTimeMillis() - startedAt >= MAX_DURATION_MILLIS) {
                recording = false;
                Runnable callback = onLimitReached;
                if (callback != null) callback.run();
            }
        }
    }

    public Recording stop() {
        synchronized (lock) {
            if (pcm == null) throw new IllegalStateException("Chưa bắt đầu ghi âm.");
            recording = false;
            if (line != null) {
                line.stop();
                line.close();
            }
            if (captureThread != null && captureThread != Thread.currentThread()) {
                try { captureThread.join(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            byte[] raw = pcm.toByteArray();
            if (raw.length < AudioFormats.BYTES_PER_SECOND/4)
                throw new IllegalStateException("Hãy ghi ít nhất 0,25 giây.");
            if (AudioDevices.peak(raw)<=3)
                throw new IllegalStateException("Không thu được tiếng. Hãy kiểm tra micro trong Cài đặt.");
            Recording result = new Recording(AudioFormats.toWav(raw),
                    Math.min(MAX_DURATION_MILLIS, AudioFormats.durationMillisForPcmBytes(raw.length)));
            pcm = null;
            line = null;
            captureThread = null;
            return result;
        }
    }

    public boolean isRecording() { return recording; }

    @Override
    public void close() {
        synchronized (lock) {
            recording = false;
            if (line != null) {
                line.stop();
                line.close();
            }
            line = null;
            pcm = null;
        }
    }
}
