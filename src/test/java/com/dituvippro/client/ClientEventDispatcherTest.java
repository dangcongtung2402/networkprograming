package com.dituvippro.client;

import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientEventDispatcherTest {

    @Test
    void closedSubscriptionStopsReceivingEvents() {
        ClientEventDispatcher dispatcher = ClientEventDispatcher.getInstance();
        AtomicInteger deliveries = new AtomicInteger();
        ClientEventDispatcher.Subscription subscription =
                dispatcher.addListener(PacketType.NEW_MESSAGE, ignored -> deliveries.incrementAndGet());

        dispatcher.dispatchImmediatelyForTest(new Packet(PacketType.NEW_MESSAGE));
        subscription.close();
        dispatcher.dispatchImmediatelyForTest(new Packet(PacketType.NEW_MESSAGE));

        assertEquals(1, deliveries.get());
    }
}
