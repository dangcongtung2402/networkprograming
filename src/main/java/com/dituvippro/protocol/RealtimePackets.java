package com.dituvippro.protocol;

public final class RealtimePackets {

    private RealtimePackets() {}

    public static Packet messageSeen(int conversationId) {
        Packet packet = new Packet(PacketType.MESSAGE_SEEN);
        packet.setSuccess(true);
        packet.setMessage(String.valueOf(conversationId));
        return packet;
    }
}
