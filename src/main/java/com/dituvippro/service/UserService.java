package com.dituvippro.service;

import com.dituvippro.database.FriendDAO;
import com.dituvippro.database.UserDAO;
import com.dituvippro.database.FollowDAO;
import com.dituvippro.model.User;

import java.util.List;

public class UserService {
    private final UserDAO userDAO;
    private final FriendDAO friendDAO;

    public UserService() {
        this.userDAO = new UserDAO();
        this.friendDAO = new FriendDAO();
    }

    private static boolean hidePrivateFields(User user, int viewer) {
        try {
            if (!FollowDAO.restricted(user.getId(), viewer)) return false;
        } catch (java.sql.SQLException ignored) {
            // Do not expose private fields if the permission lookup fails.
        }
        user.setBio("");
        user.setPostCount(0);
        user.setFriendCount(0);
        return true;
    }

    public User getProfile(int targetUserId, int currentUserId) {
        User user = userDAO.findById(targetUserId);
        if (user != null) {
            user.setPasswordHash(null); // Không bao giờ gửi password hash về client
            user.setRelationshipStatus(friendDAO.getRelationshipStatus(currentUserId, targetUserId));
            if (hidePrivateFields(user, currentUserId)) return user;
            user.setFriendCount(userDAO.countFriends(targetUserId));
            user.setPostCount(userDAO.countPosts(targetUserId));
        }
        return user;
    }

    public List<User> searchUsers(String keyword, int currentUserId) {
        List<User> list = userDAO.searchUsers(keyword, currentUserId);
        for (User u : list) {
            u.setPasswordHash(null);
            hidePrivateFields(u, currentUserId);
            u.setRelationshipStatus(friendDAO.getRelationshipStatus(currentUserId, u.getId()));
        }
        return list;
    }

    public void updateProfile(int userId, String fullName, String bio, String avatarPath) throws Exception {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Họ và tên không được để trống!");
        }
        userDAO.updateProfile(userId, fullName.trim(), bio != null ? bio.trim() : "", avatarPath);
    }
}
