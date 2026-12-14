package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Friendship implements Serializable {
    private int id;
    private int user1Id;
    private int user2Id;
    private String status; // FRIENDS, BLOCKED
    private Timestamp createdAt;

    public Friendship() {
        this.status = "FRIENDS";
    }

    public Friendship(int user1Id, int user2Id) {
        this();
        this.user1Id = user1Id;
        this.user2Id = user2Id;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUser1Id() { return user1Id; }
    public void setUser1Id(int user1Id) { this.user1Id = user1Id; }
    public int getUser2Id() { return user2Id; }
    public void setUser2Id(int user2Id) { this.user2Id = user2Id; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
