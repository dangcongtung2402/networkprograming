package com.dituvippro.database;

import org.junit.jupiter.api.Test;

import java.net.ConnectException;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DBConnectionTest {

    @Test
    void cloudDatabaseUrlRequiresTlsAndVerifiesHostname() {
        assertEquals(
                "jdbc:mysql://db.example.com:4000/dituvippro?sslMode=VERIFY_IDENTITY&serverTimezone=UTC&characterEncoding=UTF-8",
                DBConnection.databaseJdbcUrl("db.example.com", 4000, "dituvippro", true));
    }

    @Test
    void buildsServerAndDatabaseUrlsWithUtf8Options() {
        assertEquals(
                "jdbc:mysql://localhost:3306/?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8",
                DBConnection.serverJdbcUrl("localhost", 3306));
        assertEquals(
                "jdbc:mysql://localhost:3306/dituvippro?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8",
                DBConnection.databaseJdbcUrl("localhost", 3306, "dituvippro"));
    }

    @Test
    void rejectsUnsafeDatabaseNamesAndInvalidPorts() {
        assertThrows(IllegalArgumentException.class,
                () -> DBConnection.validateConfiguration("localhost", 3306, "db; DROP DATABASE x", "root"));
        assertThrows(IllegalArgumentException.class,
                () -> DBConnection.validateConfiguration("localhost", 0, "dituvippro", "root"));
    }

    @Test
    void explainsWhenMySqlAcceptsTcpButNeverReplies() {
        assertEquals("MySQL localhost:3306/dituvippro không phản hồi. Kiểm tra nhật ký MySQL trong XAMPP trước khi chạy lại ServerMain.",
            DBConnection.connectionFailureMessage("localhost",3306,"dituvippro",
                new SQLException("Communications link failure",new java.net.SocketTimeoutException("Read timed out"))));
    }

    @Test
    void explainsWhenMysqlIsNotListening() {
        String message = DBConnection.connectionFailureMessage(
                "localhost", 3306, "dituvippro",
                new IllegalStateException("JDBC error", new ConnectException("Connection refused: connect")));

        assertEquals(
                "Không thể kết nối MySQL localhost:3306/dituvippro. "
                        + "Không có dịch vụ MySQL lắng nghe tại localhost:3306. "
                        + "Hãy khởi động MySQL (nếu dùng XAMPP, bấm Start tại mục MySQL) "
                        + "hoặc sửa db.host/db.port trong server.properties.",
                message);
    }

    @Test
    void explainsInvalidMysqlCredentials() {
        String message = DBConnection.connectionFailureMessage(
                "localhost", 3306, "dituvippro",
                new SQLException("Access denied for user 'root'@'localhost'"));

        assertEquals(
                "Không thể đăng nhập MySQL localhost:3306/dituvippro. "
                        + "Hãy kiểm tra db.user và db.password trong server.properties. "
                        + "Chi tiết: Access denied for user 'root'@'localhost'",
                message);
    }
}
