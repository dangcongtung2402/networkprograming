package com.dituvippro.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class GroupCallSession implements Serializable {
    public boolean video;
    private int callId;
    private int conversationId;
    private String groupName;
    private int initiatorId;
    private List<Integer> participantIds = new ArrayList<>();

    public GroupCallSession() {}

    public GroupCallSession(int callId, int conversationId, String groupName,
                            int initiatorId, List<Integer> participantIds) {
        this.callId = callId;
        this.conversationId = conversationId;
        this.groupName = groupName;
        this.initiatorId = initiatorId;
        setParticipantIds(participantIds);
    }

    public int getCallId() { return callId; }
    public void setCallId(int callId) { this.callId = callId; }
    public int getConversationId() { return conversationId; }
    public void setConversationId(int conversationId) { this.conversationId = conversationId; }
    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
    public int getInitiatorId() { return initiatorId; }
    public void setInitiatorId(int initiatorId) { this.initiatorId = initiatorId; }
    public List<Integer> getParticipantIds() { return new ArrayList<>(participantIds); }
    public void setParticipantIds(List<Integer> participantIds) {
        this.participantIds = participantIds == null ? new ArrayList<>() : new ArrayList<>(participantIds);
    }
}
