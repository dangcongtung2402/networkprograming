package com.dituvippro.database;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseSchemaInitializerTest {

    @Test
    void schemaOnlyStartupSkipsDemoAccountsAndOtherInserts() {
        String sql = "CREATE TABLE users (id INT); INSERT IGNORE INTO users VALUES (1);";
        assertEquals(List.of("CREATE TABLE users (id INT)"),
                DatabaseSchemaInitializer.executableStatements(sql, false));
    }

    @Test
    void parsesCommentsAndKeepsSemicolonsInsideQuotedText() {
        String sql = """
                -- comment
                CREATE TABLE sample (id INT, content VARCHAR(50));
                INSERT INTO sample VALUES (1, 'nội dung; vẫn cùng câu lệnh');
                """;

        List<String> statements = DatabaseSchemaInitializer.parseStatements(sql);

        assertEquals(2, statements.size());
        assertEquals("CREATE TABLE sample (id INT, content VARCHAR(50))", statements.get(0));
        assertEquals("INSERT INTO sample VALUES (1, 'nội dung; vẫn cùng câu lệnh')", statements.get(1));
    }

    @Test
    void removesDatabaseSelectionCommandsForManagedCloudDatabases() {
        String sql = """
                CREATE DATABASE IF NOT EXISTS dituvippro;
                USE dituvippro;
                CREATE TABLE users (id INT PRIMARY KEY);
                """;

        List<String> statements = DatabaseSchemaInitializer.executableStatements(sql);

        assertEquals(List.of("CREATE TABLE users (id INT PRIMARY KEY)"), statements);
    }
}
