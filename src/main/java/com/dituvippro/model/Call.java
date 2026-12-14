package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Call implements Serializable {
    private int id;
    private int callerId;
    private String callerFullName;
    private String callerAvatar;
    private int receiverId;
    private String receiverFullName;
    private String receiverAvatar;
    private String status; // IDLE, CALLING, RINGING, CONNECTED, REJECTED, MISSED, ENDED
    private int duration; // in seconds
    private Timestamp startedAt;
    private Timestamp endedAt;

    public Call() {
        this.status = "CALLING";
    }

    public Call(int callerId, int receiverId) {
        this();
        this.callerId = callerId;
        this.receiverId = receiverId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getCallerId() { return callerId; }
    public void setCallerId(int callerId) { this.callerId = callerId; }
    public String getCallerFullName() { return callerFullName; }
    public void setCallerFullName(String callerFullName) { this.callerFullName = callerFullName; }
    public String getCallerAvatar() { return callerAvatar; }
    public void setCallerAvatar(String callerAvatar) { this.callerAvatar = callerAvatar; }
    public int getReceiverId() { return receiverId; }
    public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
    public String getReceiverFullName() { return receiverFullName; }
    public void setReceiverFullName(String receiverFullName) { this.receiverFullName = receiverFullName; }
    public String getReceiverAvatar() { return receiverAvatar; }
    public void setReceiverAvatar(String receiverAvatar) { this.receiverAvatar = receiverAvatar; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }
    public Timestamp getStartedAt() { return startedAt; }
    public void setStartedAt(Timestamp startedAt) { this.startedAt = startedAt; }
    public Timestamp getEndedAt() { return endedAt; }
    public void setEndedAt(Timestamp endedAt) { this.endedAt = endedAt; }
}
