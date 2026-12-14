package com.dituvippro.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GroupPcmMixerTest {

    @Test
    void mixesLittleEndianSamplesFromTwoSpeakers() throws Exception {
        GroupPcmMixer mixer = new GroupPcmMixer(4);
        mixer.offer(2, pcm(1_000));
        mixer.offer(9, pcm(2_000));

        assertEquals(3_000, sample(mixer.takeMixedFrame(3_200), 0));
    }

    @Test
    void saturatesPositiveAndNegativeOverflow() throws Exception {
        GroupPcmMixer positive = new GroupPcmMixer(4);
        positive.offer(2, pcm(30_000));
        positive.offer(9, pcm(10_000));
        assertEquals(32_767, sample(positive.takeMixedFrame(3_200), 0));

        GroupPcmMixer negative = new GroupPcmMixer(4);
        negative.offer(2, pcm(-30_000));
        negative.offer(9, pcm(-10_000));
        assertEquals(-32_768, sample(negative.takeMixedFrame(3_200), 0));
    }

    @Test
    void missingSpeakerLeavesOtherStreamUnchanged() throws Exception {
        GroupPcmMixer mixer = new GroupPcmMixer(4);
        mixer.offer(2, pcm(1_234, -567));

        byte[] mixed = mixer.takeMixedFrame(3_200);
        assertEquals(1_234, sample(mixed, 0));
        assertEquals(-567, sample(mixed, 2));
    }

    @Test
    void ignoresOddTrailingByteSafely() throws Exception {
        GroupPcmMixer mixer = new GroupPcmMixer(4);
        mixer.offer(2, new byte[]{1, 0, 99});

        byte[] mixed = mixer.takeMixedFrame(3_200);
        assertArrayEquals(new byte[]{1, 0}, mixed);
    }

    @Test
    void fullSpeakerQueueDropsOldestFrame() throws Exception {
        GroupPcmMixer mixer = new GroupPcmMixer(2);
        mixer.offer(2, pcm(100));
        mixer.offer(2, pcm(200));
        mixer.offer(2, pcm(300));

        assertEquals(200, sample(mixer.takeMixedFrame(3_200), 0));
        assertEquals(300, sample(mixer.takeMixedFrame(3_200), 0));
    }

    private static byte[] pcm(int... samples) {
        byte[] bytes = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            bytes[i * 2] = (byte) (samples[i] & 0xff);
            bytes[i * 2 + 1] = (byte) ((samples[i] >> 8) & 0xff);
        }
        return bytes;
    }

    private static int sample(byte[] bytes, int offset) {
        return (short) ((bytes[offset] & 0xff) | (bytes[offset + 1] << 8));
    }
}
