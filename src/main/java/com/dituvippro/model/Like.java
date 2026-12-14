package com.dituvippro.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Like implements Serializable {
    private int id;
    private int postId;
    private int userId;
    private String userFullName;
    private Timestamp createdAt;

    public Like() {}

    public Like(int postId, int userId) {
        this.postId = postId;
        this.userId = userId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getPostId() { return postId; }
    public void setPostId(int postId) { this.postId = postId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
