package com.dituvippro.audio;

import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioFormat;

import static org.junit.jupiter.api.Assertions.*;

class AudioFormatsTest {

    @Test
    void callFormatIsLanFriendlyMonoPcm() {
        AudioFormat format = AudioFormats.callFormat();

        assertEquals(16_000f, format.getSampleRate());
        assertEquals(16, format.getSampleSizeInBits());
        assertEquals(1, format.getChannels());
        assertTrue(format.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED));
        assertFalse(format.isBigEndian());
    }

    @Test
    void wavEncodingPreservesOneSecondDuration() {
        byte[] pcm = new byte[32_000];

        byte[] wav = AudioFormats.toWav(pcm);

        assertEquals('R', wav[0]);
        assertEquals('I', wav[1]);
        assertEquals('F', wav[2]);
        assertEquals('F', wav[3]);
        assertEquals(1_000, AudioFormats.durationMillisForPcmBytes(pcm.length));
        assertTrue(wav.length > pcm.length);
    }
}
