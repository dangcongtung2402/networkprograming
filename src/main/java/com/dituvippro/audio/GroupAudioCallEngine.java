package com.dituvippro.audio;

import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.util.Arrays;
import java.util.function.Consumer;

public final class GroupAudioCallEngine implements AutoCloseable {
    private static final int FRAME_BYTES = 3_200;
    private final GroupPcmMixer mixer = new GroupPcmMixer(20);
    private volatile boolean running;
    private volatile boolean muted;
    private volatile boolean speakerMuted;
    private TargetDataLine microphone;
    private SourceDataLine speaker;
    private Thread captureThread;
    private Thread playbackThread;

    public synchronized void start(Consumer<byte[]> outboundFrame) throws LineUnavailableException {
        if (running) return;
        try {
            microphone = AudioDevices.openMicrophone();
            speaker = AudioDevices.speaker();
            speaker.open(AudioFormats.callFormat(), FRAME_BYTES*2);
        } catch (LineUnavailableException | RuntimeException ex) {
            if (microphone != null) microphone.close();
            if (speaker != null) speaker.close();
            throw ex;
        }
        running = true;
        microphone.start();
        speaker.start();
        captureThread = daemon("group-call-microphone", () -> captureLoop(outboundFrame));
        playbackThread = daemon("group-call-speaker", this::playbackLoop);
        captureThread.start();
        playbackThread.start();
    }

    public void play(int senderId, byte[] bytes) {
        if (!running || speakerMuted) return;
        mixer.offer(senderId, bytes);
    }

    public void setMuted(boolean muted) { this.muted = muted; }
    public boolean isMuted() { return muted; }

    public void setSpeakerMuted(boolean speakerMuted) {
        this.speakerMuted = speakerMuted;
        if (speakerMuted) mixer.clear();
    }

    public boolean isSpeakerMuted() { return speakerMuted; }

    private Thread daemon(String name, Runnable runnable) {
        Thread thread = new Thread(runnable, name);
        thread.setDaemon(true);
        return thread;
    }

    private void captureLoop(Consumer<byte[]> outboundFrame) {
        byte[] buffer = new byte[FRAME_BYTES];
        while (running) {
            var input=microphone;
            if(input==null)return;
            int read = input.read(buffer, 0, buffer.length);
            if (read > 0 && !muted) outboundFrame.accept(Arrays.copyOf(buffer, read));
        }
    }

    private void playbackLoop() {
        while (running) {
            try {
                byte[] mixed = mixer.takeMixedFrame(FRAME_BYTES);
                var output=speaker;
                if (output!=null && !speakerMuted && mixed.length > 0) output.write(mixed, 0, mixed.length);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    @Override
    public synchronized void close() {
        if (!running && microphone == null && speaker == null) return;
        running = false;
        mixer.clear();
        if (microphone != null) { microphone.stop(); microphone.close(); }
        if (speaker != null) { speaker.stop(); speaker.flush(); speaker.close(); }
        if (captureThread != null) captureThread.interrupt();
        if (playbackThread != null) playbackThread.interrupt();
        microphone = null;
        speaker = null;
        captureThread = null;
        playbackThread = null;
    }
}
