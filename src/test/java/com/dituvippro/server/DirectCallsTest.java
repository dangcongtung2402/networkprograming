package com.dituvippro.server;

import com.dituvippro.protocol.VideoFrame;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static com.dituvippro.protocol.PacketType.*;
import static org.junit.jupiter.api.Assertions.*;

final class DirectCallsTest {
    @AfterEach void cleanup() { DirectCalls.detach(123); }

    @Test void onlyInvitedPeerCanEnableMedia() {
        DirectCalls.offer(42,123,456,true);
        assertFalse(DirectCalls.allowed(42,123,456,true));
        assertFalse(DirectCalls.allowed(42,456,123,false));
        assertThrows(IllegalArgumentException.class,()->DirectCalls.signal(CALL_ACCEPT,42,123,456));
        assertThrows(IllegalArgumentException.class,()->DirectCalls.signal(CALL_ACCEPT,42,789,123));
        DirectCalls.signal(CALL_ACCEPT,42,456,123);
        assertTrue(DirectCalls.allowed(42,123,456,true));
        assertTrue(DirectCalls.allowed(42,456,123,true));
        assertFalse(DirectCalls.allowed(42,456,789,true));
        assertFalse(DirectCalls.allowed(43,123,456,true));
        DirectCalls.signal(CALL_END,42,123,456);
        assertFalse(DirectCalls.allowed(42,123,456,true));
        assertThrows(IllegalArgumentException.class,()->DirectCalls.signal(CALL_ACCEPT,42,456,123));
    }

    @Test void audioOnlyAndDisconnect() {
        DirectCalls.offer(43,123,456,false);
        DirectCalls.signal(CALL_ACCEPT,43,456,123);
        assertFalse(DirectCalls.allowed(43,123,456,true));
        assertTrue(DirectCalls.allowed(43,456,123,false));
        assertEquals(1,DirectCalls.detach(456).size());
        assertFalse(DirectCalls.allowed(43,456,123,false));
    }

    @Test void rejectMalformedOrOversizedImages() {
        assertNull(new VideoFrame(42,123,"bad-encoding").decode());
        assertNull(new VideoFrame(42,123,"AAAAAA==").decode());
        assertNull(new VideoFrame(42,123,"/9j/AA==").decode());
        assertNull(new VideoFrame(42,123,"A".repeat(131073)).decode());
    }
}
