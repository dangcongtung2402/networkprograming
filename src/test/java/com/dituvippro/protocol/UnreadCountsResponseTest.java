package com.dituvippro.protocol;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnreadCountsResponseTest {

    @Test
    void serializesStableMessageAndNotificationKeys() {
        Packet packet = Packet.createSuccessResponse(
                "request-1", PacketType.GET_UNREAD_COUNTS, "OK",
                new Response.UnreadCountsResponse(4, 7));

        assertEquals(4, packet.getData().getAsJsonObject().get("messages").getAsInt());
        assertEquals(7, packet.getData().getAsJsonObject().get("notifications").getAsInt());
    }
}
