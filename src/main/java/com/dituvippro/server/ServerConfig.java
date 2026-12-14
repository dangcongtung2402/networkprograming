package com.dituvippro.server;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.Properties;

/**
 * Cấu hình tham số máy chủ TCP Server (Port, Database, Thread pool)
 */
public class ServerConfig {
    public static final String CONFIG_FILE = "server.properties";

    private int port = 5000;
    private String dbHost = "localhost";
    private int dbPort = 3306;
    private String dbName = "dituvippro";
    private String dbUser = "root";
    private String dbPassword = "";
    private boolean dbTls;
    private boolean dbSeedDemo = true;
    private int maxThreads = 100;

    public void load() {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(CONFIG_FILE)) {
            props.load(fis);
        } catch (IOException e) {
            if (System.getenv().isEmpty()) saveDefault();
        }
        copyFrom(from(props, System.getenv()));
    }

    static ServerConfig from(Properties properties, Map<String, String> environment) {
        Properties props = properties == null ? new Properties() : properties;
        Map<String, String> env = environment == null ? Map.of() : environment;
        ServerConfig config = new ServerConfig();
        config.port = integer(firstNonBlank(env, props.getProperty("server.port", "5000"),
                "SERVER_PORT", "PORT"), "server.port");
        config.dbHost = firstNonBlank(env, props.getProperty("db.host", "localhost"),
                "DB_HOST", "MARIADB_HOST", "MYSQL_HOST", "MYSQLHOST", "DATABASE_HOST");
        config.dbPort = integer(firstNonBlank(env, props.getProperty("db.port", "3306"),
                "DB_PORT", "MARIADB_PORT", "MYSQL_PORT", "MYSQLPORT", "DATABASE_PORT"), "db.port");
        config.dbName = firstNonBlank(env, props.getProperty("db.name", "dituvippro"),
                "DB_NAME", "MARIADB_DATABASE", "MYSQL_DATABASE", "MYSQLDATABASE", "DATABASE_NAME");
        config.dbUser = firstNonBlank(env, props.getProperty("db.user", "root"),
                "DB_USER", "MARIADB_USER", "MYSQL_USER", "MYSQLUSER", "DATABASE_USER");
        config.dbPassword = firstDefined(env, props.getProperty("db.password", ""),
                "DB_PASSWORD", "MARIADB_PASSWORD", "MYSQL_PASSWORD", "MYSQLPASSWORD", "DATABASE_PASSWORD");
        config.dbTls = booleanSetting(firstNonBlank(env, props.getProperty("db.tls", "false"), "DB_TLS"), "db.tls");
        config.dbSeedDemo = booleanSetting(firstNonBlank(env, props.getProperty("db.seedDemo", "true"),
                "DB_SEED_DEMO"), "db.seedDemo");
        config.maxThreads = integer(firstNonBlank(env, props.getProperty("server.maxThreads", "100"),
                "SERVER_MAX_THREADS"), "server.maxThreads");
        return config;
    }

    private void copyFrom(ServerConfig source) {
        port = source.port;
        dbHost = source.dbHost;
        dbPort = source.dbPort;
        dbName = source.dbName;
        dbUser = source.dbUser;
        dbPassword = source.dbPassword;
        dbTls = source.dbTls;
        dbSeedDemo = source.dbSeedDemo;
        maxThreads = source.maxThreads;
    }

    private static String firstNonBlank(Map<String, String> env, String fallback, String... names) {
        for (String name : names) {
            String value = env.get(name);
            if (value != null && !value.isBlank()) return value.trim();
        }
        return fallback;
    }

    private static String firstDefined(Map<String, String> env, String fallback, String... names) {
        for (String name : names) {
            if (env.containsKey(name)) return env.get(name) == null ? "" : env.get(name);
        }
        return fallback;
    }

    private static int integer(String value, String key) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " phải là số nguyên: " + value, exception);
        }
    }

    private static boolean booleanSetting(String value, String key) {
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        throw new IllegalArgumentException(key + " phải là true hoặc false.");
    }

    public void saveDefault() {
        Properties props = new Properties();
        props.setProperty("server.port", "5000");
        props.setProperty("db.host", "localhost");
        props.setProperty("db.port", "3306");
        props.setProperty("db.name", "dituvippro");
        props.setProperty("db.user", "root");
        props.setProperty("db.password", "");
        props.setProperty("server.maxThreads", "100");

        try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
            props.store(fos, "DiTuVippro TCP Server Configuration");
        } catch (IOException ignored) {}
    }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public String getDbHost() { return dbHost; }
    public void setDbHost(String dbHost) { this.dbHost = dbHost; }
    public int getDbPort() { return dbPort; }
    public void setDbPort(int dbPort) { this.dbPort = dbPort; }
    public String getDbName() { return dbName; }
    public void setDbName(String dbName) { this.dbName = dbName; }
    public String getDbUser() { return dbUser; }
    public void setDbUser(String dbUser) { this.dbUser = dbUser; }
    public String getDbPassword() { return dbPassword; }
    public boolean isDbTls() { return dbTls; }
    public boolean isDbSeedDemo() { return dbSeedDemo; }
    public void setDbPassword(String dbPassword) { this.dbPassword = dbPassword; }
    public int getMaxThreads() { return maxThreads; }
    public void setMaxThreads(int maxThreads) { this.maxThreads = maxThreads; }
}
