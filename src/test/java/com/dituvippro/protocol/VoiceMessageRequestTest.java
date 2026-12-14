package com.dituvippro.protocol;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class VoiceMessageRequestTest {

    @Test
    void voiceRequestCarriesRealWavAttachmentAndDuration() {
        byte[] wav = new byte[]{'R', 'I', 'F', 'F', 1, 2};

        Request.SendMessageRequest request = ChatMessageRequests.voice(5, 9, wav, 1_250);

        assertEquals("VOICE", request.getType());
        assertEquals("Tin nhắn thoại (0:01)", request.getContent());
        assertEquals("voice-message.wav", request.getFileName());
        assertEquals(wav.length, request.getFileSize());
        assertArrayEquals(wav, Base64.getDecoder().decode(request.getFileData()));
    }
}
