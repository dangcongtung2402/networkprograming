package com.dituvippro.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Tiện ích mã hóa mật khẩu một chiều an toàn bằng thuật toán BCrypt.
 * Tuyệt đối không lưu mật khẩu dạng plaintext trong CSDL.
 */
public class PasswordUtils {

    /**
     * Băm mật khẩu bằng BCrypt với salt ngẫu nhiên
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Mật khẩu không được để trống!");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(10));
    }

    /**
     * Kiểm tra mật khẩu người dùng nhập có khớp với hash trong CSDL hay không
     */
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            return false;
        }
    }
}
