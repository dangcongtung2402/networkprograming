package com.dituvippro.protocol;

import com.dituvippro.model.GroupCallSession;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GroupCallProtocolTest {

    @Test
    void signalAndSessionRoundTripThroughPacketJson() {
        Request.GroupCallSignalRequest signal =
                new Request.GroupCallSignalRequest(1_000_000_007, 42);

        Packet decodedSignal = Packet.fromJson(
                Packet.createRequest(PacketType.GROUP_CALL_JOIN, signal).toJson());
        Request.GroupCallSignalRequest actualSignal =
                decodedSignal.getDataAs(Request.GroupCallSignalRequest.class);

        assertEquals(1_000_000_007, actualSignal.getCallId());
        assertEquals(42, actualSignal.getConversationId());

        GroupCallSession session = new GroupCallSession(
                1_000_000_007, 42, "Nhóm Java", 2, List.of(2, 9));
        Packet decodedSession = Packet.fromJson(
                Packet.createEvent(PacketType.GROUP_CALL_STATE, session).toJson());
        GroupCallSession actualSession = decodedSession.getDataAs(GroupCallSession.class);

        assertEquals("Nhóm Java", actualSession.getGroupName());
        assertEquals(2, actualSession.getInitiatorId());
        assertEquals(List.of(2, 9), actualSession.getParticipantIds());
    }

    @Test
    void audioFrameRequiresServerSenderOnlyAfterEnrichment() {
        Request.GroupCallAudioFrame frame = new Request.GroupCallAudioFrame(
                1_000_000_007, Base64.getEncoder().encodeToString(new byte[]{1, 2, 3}));

        assertTrue(frame.isValidClientFrame(8_192));
        assertFalse(frame.isValidServerFrame(8_192));

        frame.setSenderId(9);
        assertTrue(frame.isValidServerFrame(8_192));

        Packet decoded = Packet.fromJson(
                Packet.createEvent(PacketType.GROUP_CALL_AUDIO_FRAME, frame).toJson());
        Request.GroupCallAudioFrame actual = decoded.getDataAs(Request.GroupCallAudioFrame.class);
        assertEquals(1_000_000_007, actual.getCallId());
        assertEquals(9, actual.getSenderId());
        assertArrayEquals(new byte[]{1, 2, 3}, actual.decodeAudio());
    }

    @Test
    void audioFrameRejectsEmptyMalformedAndOversizedPayloads() {
        assertFalse(new Request.GroupCallAudioFrame(7, "").isValidClientFrame(8_192));
        assertFalse(new Request.GroupCallAudioFrame(7, "%%%").isValidClientFrame(8_192));

        String tooLarge = Base64.getEncoder().encodeToString(new byte[8_193]);
        assertFalse(new Request.GroupCallAudioFrame(7, tooLarge).isValidClientFrame(8_192));
    }
}
