package com.dituvippro.model;

import java.io.Serializable;

public class GroupMember implements Serializable {
    private int userId;
    private String fullName;
    private String username;
    private String avatarPath;
    private String role;
    private boolean online;

    public GroupMember() {}

    public GroupMember(int userId, String fullName, String username,
                       String avatarPath, String role, boolean online) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.avatarPath = avatarPath;
        this.role = role;
        this.online = online;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
