package com.dituvippro.client;

import com.dituvippro.model.User;
import com.dituvippro.protocol.Response;

/**
 * Lưu trữ trạng thái phiên làm việc (Session) của người dùng hiện tại ở Client
 */
public class ClientSession {

    private static final ClientSession INSTANCE = new ClientSession();

    private User currentUser;
    private String serverHost = "localhost";
    private int serverPort = 5000;
    private boolean connected = false;

    private ClientSession() {}

    public static ClientSession getInstance() {
        return INSTANCE;
    }

    public void setLoggedInUser(Response.LoginResponse res) {
        this.currentUser = new User();
        this.currentUser.setId(res.getUserId());
        this.currentUser.setUsername(res.getUsername());
        this.currentUser.setFullName(res.getFullName());
        this.currentUser.setBio(res.getBio());
        this.currentUser.setAvatarPath(res.getAvatarPath());
        this.currentUser.setRole(res.getRole());
        this.currentUser.setStatus("ONLINE");
    }

    public void clear() {
        this.currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public String getServerHost() {
        return serverHost;
    }

    public void setServerHost(String serverHost) {
        this.serverHost = serverHost;
    }

    public int getServerPort() {
        return serverPort;
    }

    public void setServerPort(int serverPort) {
        this.serverPort = serverPort;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }
}
