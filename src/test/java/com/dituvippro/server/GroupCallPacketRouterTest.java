package com.dituvippro.server;

import com.dituvippro.model.GroupCallSession;
import com.dituvippro.model.GroupMemberRemovedEvent;
import com.dituvippro.protocol.Packet;
import com.dituvippro.protocol.PacketType;
import com.dituvippro.protocol.Request;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GroupCallPacketRouterTest {
    private final GroupCallPacketRouter router = new GroupCallPacketRouter();
    private final GroupCallSession session = new GroupCallSession(
            1_000_000_007, 42, "Nhóm Java", 2, List.of(2, 9));

    @Test
    void incomingInvitesOnlySpecifiedOnlineMembers() {
        Map<Integer, Packet> packets = router.incoming(session, Set.of(9, 11));

        assertEquals(Set.of(9, 11), packets.keySet());
        assertEquals(PacketType.GROUP_CALL_INCOMING, packets.get(9).getType());
        assertEquals(42, packets.get(9).getDataAs(GroupCallSession.class).getConversationId());
        assertFalse(packets.containsKey(2));
    }

    @Test
    void stateAndEndedEventsUseProvidedRecipients() {
        Map<Integer, Packet> state = router.state(session, Set.of(2, 9));
        Map<Integer, Packet> ended = router.ended(session, Set.of(2, 9, 11));

        assertEquals(PacketType.GROUP_CALL_STATE, state.get(2).getType());
        assertEquals(Set.of(2, 9), state.keySet());
        assertEquals(PacketType.GROUP_CALL_ENDED, ended.get(11).getType());
    }

    @Test
    void removedEventReachesRemainingMembersAndTarget() {
        GroupMemberRemovedEvent event = new GroupMemberRemovedEvent(42, 11);

        Map<Integer, Packet> packets = router.memberRemoved(event, Set.of(2, 9, 11));

        assertEquals(Set.of(2, 9, 11), packets.keySet());
        assertEquals(11, packets.get(11).getDataAs(GroupMemberRemovedEvent.class).getRemovedUserId());
    }

    @Test
    void audioUsesAuthenticatedSenderAndOnlyActiveRecipients() {
        Request.GroupCallAudioFrame frame = new Request.GroupCallAudioFrame(
                1_000_000_007, Base64.getEncoder().encodeToString(new byte[]{1, 2, 3}));

        Map<Integer, Packet> packets = router.audio(frame, 2, Set.of(9, 11));

        assertEquals(Set.of(9, 11), packets.keySet());
        Request.GroupCallAudioFrame forwarded = packets.get(9)
                .getDataAs(Request.GroupCallAudioFrame.class);
        assertEquals(2, forwarded.getSenderId());
        assertArrayEquals(new byte[]{1, 2, 3}, forwarded.decodeAudio());
        assertEquals(PacketType.GROUP_CALL_AUDIO_FRAME, packets.get(11).getType());
    }
}
