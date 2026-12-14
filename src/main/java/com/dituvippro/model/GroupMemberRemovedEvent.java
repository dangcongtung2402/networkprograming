package com.dituvippro.model;

import java.io.Serializable;

public class GroupMemberRemovedEvent implements Serializable {
    private int conversationId;
    private int removedUserId;

    public GroupMemberRemovedEvent() {}

    public GroupMemberRemovedEvent(int conversationId, int removedUserId) {
        this.conversationId = conversationId;
        this.removedUserId = removedUserId;
    }

    public int getConversationId() { return conversationId; }
    public void setConversationId(int conversationId) { this.conversationId = conversationId; }
    public int getRemovedUserId() { return removedUserId; }
    public void setRemovedUserId(int removedUserId) { this.removedUserId = removedUserId; }
}
