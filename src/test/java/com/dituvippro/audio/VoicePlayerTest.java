package com.dituvippro.audio;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

class VoicePlayerTest {
    @Test void virtualDeviceDoesNotOverridePhysicalOne(){
        assertTrue(AudioDevices.priority("Microphone Array (Realtek(R) Audio)")<AudioDevices.priority("CABLE Output (VB-Audio Virtual Cable)"));
        assertTrue(AudioDevices.priority("USB headset")<AudioDevices.priority("Primary Sound Driver"));
    }
    @Test void quietNoiseIsNotSpeech(){
        byte[] pcm={0,0,1,0,-1,-1,0,0};
        assertEquals(1,AudioDevices.peak(pcm));
        assertThrows(IOException.class,()->VoicePlayer.decode(AudioFormats.toWav(pcm)));
    }
    @Test void decodeIsRepeatable()throws Exception{
        byte[] pcm={0,-128,0,0,33,7,1,1};
        byte[] wav=AudioFormats.toWav(pcm);
        assertEquals(32768,AudioDevices.peak(pcm));
        assertArrayEquals(pcm,VoicePlayer.decode(wav));
        assertArrayEquals(pcm,VoicePlayer.decode(wav));
    }
}
