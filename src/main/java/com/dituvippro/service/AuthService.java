package com.dituvippro.service;

import com.dituvippro.database.UserDAO;
import com.dituvippro.model.User;
import com.dituvippro.protocol.Request;
import com.dituvippro.protocol.Response;
import com.dituvippro.util.PasswordUtils;

public class AuthService {
    private final UserDAO userDAO;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    public Response.LoginResponse login(String username, String password) throws Exception {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Tài khoản và mật khẩu không được để trống!");
        }

        User user = userDAO.findByUsername(username.trim());
        if (user == null) {
            throw new Exception("Tài khoản không tồn tại trên hệ thống!");
        }

        if (!PasswordUtils.checkPassword(password, user.getPasswordHash())) {
            throw new Exception("Mật khẩu không chính xác, vui lòng thử lại!");
        }

        // Cập nhật trạng thái ONLINE
        userDAO.updateStatus(user.getId(), "ONLINE");

        return new Response.LoginResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getBio(),
                user.getAvatarPath(),
                user.getRole()
        );
    }

    public User register(Request.RegisterRequest req) throws Exception {
        if (req.getUsername() == null || req.getUsername().trim().length() < 3) {
            throw new IllegalArgumentException("Tên đăng nhập phải có ít nhất 3 ký tự!");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có độ dài từ 6 ký tự trở lên!");
        }
        if (req.getFullName() == null || req.getFullName().trim().isEmpty()) {
            throw new IllegalArgumentException("Họ và tên không được để trống!");
        }

        if (userDAO.findByUsername(req.getUsername().trim()) != null) {
            throw new Exception("Tên đăng nhập @" + req.getUsername() + " đã có người sử dụng!");
        }

        String email=req.getEmail()==null ? "" : req.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (email.length()>190 || !email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+"))
            throw new IllegalArgumentException("Email không hợp lệ.");
        if(req.getUsername().length()>50 || req.getFullName().length()>100 || req.getUsername().trim().contains(" "))
            throw new IllegalArgumentException("Kiểm tra độ dài họ tên và tên đăng nhập.");
        String hashed = PasswordUtils.hashPassword(req.getPassword());
        User newUser = new User();
        newUser.setUsername(req.getUsername().trim());
        newUser.setPasswordHash(hashed);
        newUser.setFullName(req.getFullName().trim());
        newUser.setBio("Xin chào, tôi là thành viên của DTPRO!");
        newUser.setAvatarPath("default_avatar.png");
        newUser.setRole("USER");

        boolean ok = userDAO.registerUser(newUser,email);
        if (!ok) {
            throw new Exception("Lỗi khi thêm người dùng vào cơ sở dữ liệu!");
        }
        newUser.setPasswordHash(null);
        return newUser;
    }

    public void logout(int userId) {
        if (userId > 0) {
            userDAO.updateStatus(userId, "OFFLINE");
        }
    }
}
