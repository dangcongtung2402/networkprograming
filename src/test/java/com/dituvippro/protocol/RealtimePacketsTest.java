package com.dituvippro.protocol;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealtimePacketsTest {

    @Test
    void messageSeenEventCarriesConversationIdWhereTheClientReadsIt() {
        Packet packet = RealtimePackets.messageSeen(27);

        assertEquals(PacketType.MESSAGE_SEEN, packet.getType());
        assertEquals("27", packet.getMessage());
        assertTrue(packet.isSuccess());
    }
}
