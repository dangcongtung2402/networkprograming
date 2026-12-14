package com.dituvippro.protocol;

import com.dituvippro.model.GroupMember;
import com.dituvippro.model.GroupMemberRemovedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GroupMemberProtocolTest {

    @Test
    void memberAndRemovalRequestRoundTripThroughPacketJson() {
        GroupMember member = new GroupMember(9, "Nguyễn Văn A", "NguyenVanA",
                "avatar.png", "OWNER", true);
        GroupMember actualMember = Packet.fromJson(
                        Packet.createEvent(PacketType.GET_GROUP_MEMBERS, member).toJson())
                .getDataAs(GroupMember.class);

        assertEquals(9, actualMember.getUserId());
        assertEquals("Nguyễn Văn A", actualMember.getFullName());
        assertEquals("OWNER", actualMember.getRole());
        assertTrue(actualMember.isOnline());

        Request.RemoveGroupMemberRequest request = new Request.RemoveGroupMemberRequest(42, 11);
        Request.RemoveGroupMemberRequest actualRequest = Packet.fromJson(
                        Packet.createRequest(PacketType.REMOVE_GROUP_MEMBER, request).toJson())
                .getDataAs(Request.RemoveGroupMemberRequest.class);
        assertEquals(42, actualRequest.getConversationId());
        assertEquals(11, actualRequest.getUserId());
    }

    @Test
    void removedEventIdentifiesConversationAndTarget() {
        GroupMemberRemovedEvent event = new GroupMemberRemovedEvent(42, 11);
        GroupMemberRemovedEvent actual = Packet.fromJson(
                        Packet.createEvent(PacketType.GROUP_MEMBER_REMOVED, event).toJson())
                .getDataAs(GroupMemberRemovedEvent.class);

        assertEquals(42, actual.getConversationId());
        assertEquals(11, actual.getRemovedUserId());
    }
}
