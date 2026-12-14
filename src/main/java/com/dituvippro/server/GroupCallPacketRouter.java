package com.dituvippro.server;

import com.dituvippro.model.GroupCallSession;
import com.dituvippro.model.GroupMemberRemovedEvent;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.protocol.Request;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GroupCallPacketRouter {

    public Map<Integer, Packet> incoming(GroupCallSession session, Collection<Integer> recipients) {
        return event(PacketType.GROUP_CALL_INCOMING, session, recipients);
    }

    public Map<Integer, Packet> state(GroupCallSession session, Collection<Integer> recipients) {
        return event(PacketType.GROUP_CALL_STATE, session, recipients);
    }

    public Map<Integer, Packet> ended(GroupCallSession session, Collection<Integer> recipients) {
        return event(PacketType.GROUP_CALL_ENDED, session, recipients);
    }

    public Map<Integer, Packet> memberRemoved(GroupMemberRemovedEvent removed,
                                               Collection<Integer> recipients) {
        return event(PacketType.GROUP_MEMBER_REMOVED, removed, recipients);
    }

    public Map<Integer, Packet> audio(Request.GroupCallAudioFrame frame, int authenticatedSenderId,
                                      Collection<Integer> recipients) {
        frame.setSenderId(authenticatedSenderId);
        return event(PacketType.GROUP_CALL_AUDIO_FRAME, frame, recipients);
    }

    private Map<Integer, Packet> event(PacketType type, Object data, Collection<Integer> recipients) {
        LinkedHashMap<Integer, Packet> packets = new LinkedHashMap<>();
        if (recipients == null) return Collections.emptyMap();
        for (Integer userId : recipients) {
            if (userId != null && userId > 0) {
                packets.put(userId, Packet.createEvent(type, data));
            }
        }
        return Collections.unmodifiableMap(packets);
    }
}
