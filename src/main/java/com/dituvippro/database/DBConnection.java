package com.dituvippro.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.net.ConnectException;
import java.util.regex.Pattern;

/**
 * Quản lý kết nối JDBC MySQL phía TCP Server.
 * Tuyệt đối Client không được truy cập DBConnection trực tiếp.
 */
public final class DBConnection {

    private static final int UNKNOWN_DATABASE = 1049;
    private static final Pattern SAFE_DATABASE_NAME = Pattern.compile("[A-Za-z0-9_]+");

    private static String dbHost = "localhost";
    private static int dbPort = 3306;
    private static String dbName = "dituvippro";
    private static String dbUser = "root";
    private static String dbPassword = "";

    private static HikariDataSource dataSource;

    private DBConnection() {}

    public static synchronized void init(String host, int port, String name, String user, String pass,
                                         boolean tls, boolean seedDemo) {
        validateConfiguration(host, port, name, user);
        close();
        dbHost = host;
        dbPort = port;
        dbName = name;
        dbUser = user;
        dbPassword = pass == null ? "" : pass;

        try {
            String jdbcUrl = databaseJdbcUrl(dbHost, dbPort, dbName, tls);
            ensureDatabaseAvailable(jdbcUrl, tls);

            HikariConfig config = new HikariConfig();
            config.setConnectionInitSql("SET time_zone='+00:00'");
            config.setPoolName("DiTuVippro-Database-Pool");
            config.setJdbcUrl(jdbcUrl);
            config.setUsername(dbUser);
            config.setPassword(dbPassword);
            config.setMaximumPoolSize(15);
            config.setMinimumIdle(3);
            config.setIdleTimeout(30000);
            config.setConnectionTimeout(10000);
            config.setValidationTimeout(5000);
            config.setInitializationFailTimeout(10000);
            config.addDataSourceProperty("connectTimeout", "5000");
            config.addDataSourceProperty("socketTimeout", "30000");
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

            dataSource = new HikariDataSource(config);
            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("SELECT 1");
                DatabaseSchemaInitializer.initialize(connection, seedDemo);
            }
            System.out.println("[DBConnection] Kết nối và khởi tạo CSDL thành công: "
                    + dbHost + ":" + dbPort + "/" + dbName);
        } catch (Exception e) {
            close();
            throw new IllegalStateException(connectionFailureMessage(
                    dbHost, dbPort, dbName, e), e);
        }
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource != null && !dataSource.isClosed()) {
            return dataSource.getConnection();
        }
        throw new SQLException("Connection Pool chưa được khởi tạo. Hãy chạy ServerMain trước.");
    }

    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
        dataSource = null;
    }

    private static Connection startupConnection(String url) throws SQLException {
        java.util.Properties options = new java.util.Properties();
        options.setProperty("user",dbUser);
        options.setProperty("password",dbPassword);
        options.setProperty("connectTimeout","5000");
        options.setProperty("socketTimeout","8000");
        return DriverManager.getConnection(url,options);
    }

    private static void ensureDatabaseAvailable(String jdbcUrl, boolean tls) throws SQLException {
        try (Connection ignored = startupConnection(jdbcUrl)) {
            // An existing managed schema does not require server-level CREATE DATABASE privileges.
        } catch (SQLException databaseConnectionError) {
            if (databaseConnectionError.getErrorCode() != UNKNOWN_DATABASE) throw databaseConnectionError;
            createDatabaseIfMissing(tls);
        }
    }

    private static void createDatabaseIfMissing(boolean tls) throws SQLException {
        try (Connection connection = startupConnection(databaseJdbcUrl(dbHost, dbPort, "", tls));
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
    }

    static void validateConfiguration(String host, int port, String name, String user) {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("db.host không được để trống.");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("db.port phải nằm trong khoảng 1-65535.");
        }
        if (name == null || !SAFE_DATABASE_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("db.name chỉ được chứa chữ, số và dấu gạch dưới.");
        }
        if (user == null || user.isBlank()) {
            throw new IllegalArgumentException("db.user không được để trống.");
        }
    }

    static String serverJdbcUrl(String host, int port) {
        return databaseJdbcUrl(host, port, "", false);
    }

    static String databaseJdbcUrl(String host, int port, String name) {
        return databaseJdbcUrl(host, port, name, false);
    }

    static String databaseJdbcUrl(String host, int port, String name, boolean tls) {
        String options = tls ? "sslMode=VERIFY_IDENTITY&serverTimezone=UTC&characterEncoding=UTF-8"
                : "useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true&characterEncoding=UTF-8";
        return "jdbc:mysql://" + host + ":" + port + "/" + name + "?" + options;
    }

    static String connectionFailureMessage(String host, int port, String name, Throwable failure) {
        String target = host + ":" + port + "/" + name;
        Throwable rootCause = rootCause(failure);
        String detail = oneLine(rootCause == null ? null : rootCause.getMessage());

        if (rootCause instanceof java.net.SocketTimeoutException) {
            return "MySQL " + target + " không phản hồi. Kiểm tra nhật ký MySQL trong XAMPP trước khi chạy lại ServerMain.";
        }
        if (rootCause instanceof ConnectException
                || containsIgnoreCase(detail, "connection refused")
                || containsIgnoreCase(detail, "communications link failure")) {
            return "Không thể kết nối MySQL " + target + ". "
                    + "Không có dịch vụ MySQL lắng nghe tại " + host + ":" + port + ". "
                    + "Hãy khởi động MySQL (nếu dùng XAMPP, bấm Start tại mục MySQL) "
                    + "hoặc sửa db.host/db.port trong server.properties.";
        }

        if (containsIgnoreCase(detail, "access denied")) {
            return "Không thể đăng nhập MySQL " + target + ". "
                    + "Hãy kiểm tra db.user và db.password trong server.properties."
                    + optionalDetail(detail);
        }

        return "Không thể khởi tạo MySQL " + target + ". "
                + "Hãy kiểm tra MySQL và server.properties."
                + optionalDetail(detail);
    }

    private static Throwable rootCause(Throwable failure) {
        Throwable current = failure;
        while (current != null && current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }

    private static String oneLine(String value) {
        if (value == null || value.isBlank()) return "";
        return value.replaceAll("\\s+", " ").trim();
    }

    private static boolean containsIgnoreCase(String value, String expected) {
        return value != null && value.toLowerCase().contains(expected.toLowerCase());
    }

    private static String optionalDetail(String detail) {
        return detail == null || detail.isBlank() ? "" : " Chi tiết: " + detail;
    }
}
