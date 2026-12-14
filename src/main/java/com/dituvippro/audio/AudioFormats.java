package com.dituvippro.audio;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public final class AudioFormats {
    public static final float SAMPLE_RATE = 16_000f;
    public static final int SAMPLE_BITS = 16;
    public static final int CHANNELS = 1;
    public static final int BYTES_PER_SECOND = (int) SAMPLE_RATE * (SAMPLE_BITS / 8) * CHANNELS;

    private AudioFormats() {}

    public static AudioFormat callFormat() {
        return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, SAMPLE_RATE, SAMPLE_BITS,
                CHANNELS, CHANNELS * (SAMPLE_BITS / 8), SAMPLE_RATE, false);
    }

    public static long durationMillisForPcmBytes(int byteCount) {
        if (byteCount <= 0) return 0;
        return Math.round(byteCount * 1_000d / BYTES_PER_SECOND);
    }

    public static byte[] toWav(byte[] pcmBytes) {
        if (pcmBytes == null) throw new IllegalArgumentException("Dữ liệu âm thanh không hợp lệ");
        try (ByteArrayInputStream input = new ByteArrayInputStream(pcmBytes);
             AudioInputStream audio = new AudioInputStream(input, callFormat(),
                     pcmBytes.length / callFormat().getFrameSize());
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            AudioSystem.write(audio, AudioFileFormat.Type.WAVE, output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không thể tạo tệp WAV", e);
        }
    }
}
