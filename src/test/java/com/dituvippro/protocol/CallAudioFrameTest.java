package com.dituvippro.protocol;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class CallAudioFrameTest {

    @Test
    void audioFrameRoundTripsThroughPacket() {
        Request.CallAudioFrame frame = new Request.CallAudioFrame(7, 2,
                Base64.getEncoder().encodeToString(new byte[]{1, 2, 3}));

        Packet decoded = Packet.fromJson(Packet.createRequest(PacketType.CALL_AUDIO_FRAME, frame).toJson());
        Request.CallAudioFrame actual = decoded.getDataAs(Request.CallAudioFrame.class);

        assertEquals(7, actual.getCallId());
        assertEquals(2, actual.getReceiverId());
        assertArrayEquals(new byte[]{1, 2, 3}, actual.decodeAudio());
        assertTrue(actual.isValid(8_192));
    }

    @Test
    void signalingCarriesStableCallAndDuration() {
        Request.CallSignalRequest signal = new Request.CallSignalRequest();
        signal.setCallId(12);
        signal.setReceiverId(4);
        signal.setDurationSeconds(31);

        assertEquals(12, signal.getCallId());
        assertEquals(31, signal.getDurationSeconds());
    }
}
