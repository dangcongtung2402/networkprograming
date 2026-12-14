package com.dituvippro.server;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerConfigTest {

    @Test
    void readsAllocatedPortAndCloudDatabaseSettings() {
        ServerConfig config = ServerConfig.from(new Properties(), Map.of(
                "SERVER_PORT", "14389", "DB_TLS", "true", "DB_SEED_DEMO", "false"));

        assertEquals(14389, config.getPort());
        org.junit.jupiter.api.Assertions.assertTrue(config.isDbTls());
        org.junit.jupiter.api.Assertions.assertFalse(config.isDbSeedDemo());
    }

    @Test
    void cloudEnvironmentOverridesLocalProperties() {
        Properties properties = new Properties();
        properties.setProperty("server.port", "5000");
        properties.setProperty("db.host", "localhost");
        properties.setProperty("db.port", "3306");
        properties.setProperty("db.name", "dituvippro");
        properties.setProperty("db.user", "root");
        properties.setProperty("db.password", "");

        ServerConfig config = ServerConfig.from(properties, Map.of(
                "PORT", "24001",
                "DB_HOST", "mariadb.internal",
                "DB_PORT", "3307",
                "DB_NAME", "cloud_project",
                "DB_USER", "cloud_user",
                "DB_PASSWORD", "secret",
                "SERVER_MAX_THREADS", "32"));

        assertEquals(24001, config.getPort());
        assertEquals("mariadb.internal", config.getDbHost());
        assertEquals(3307, config.getDbPort());
        assertEquals("cloud_project", config.getDbName());
        assertEquals("cloud_user", config.getDbUser());
        assertEquals("secret", config.getDbPassword());
        assertEquals(32, config.getMaxThreads());
    }

    @Test
    void understandsCommonManagedMariaDbVariableNames() {
        ServerConfig config = ServerConfig.from(new Properties(), Map.of(
                "MARIADB_HOST", "db.service",
                "MARIADB_PORT", "3306",
                "MARIADB_DATABASE", "managed_db",
                "MARIADB_USER", "managed_user",
                "MARIADB_PASSWORD", "managed_password"));

        assertEquals("db.service", config.getDbHost());
        assertEquals(3306, config.getDbPort());
        assertEquals("managed_db", config.getDbName());
        assertEquals("managed_user", config.getDbUser());
        assertEquals("managed_password", config.getDbPassword());
    }
}
