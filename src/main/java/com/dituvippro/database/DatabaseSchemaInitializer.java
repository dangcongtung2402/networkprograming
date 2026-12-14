package com.dituvippro.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Đọc schema đóng gói trong ứng dụng và tạo các bảng còn thiếu. */
final class DatabaseSchemaInitializer {
    private static final String SCHEMA_RESOURCE = "/database/dituvippro.sql";

    private DatabaseSchemaInitializer() {}

    static void initialize(Connection connection, boolean seedDemo) throws SQLException {
        String script;
        try (InputStream input = DatabaseSchemaInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input == null) {
                throw new SQLException("Không tìm thấy file CSDL " + SCHEMA_RESOURCE);
            }
            script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new SQLException("Không thể đọc file CSDL " + SCHEMA_RESOURCE, exception);
        }

        List<String> statements = executableStatements(script, seedDemo);
        try (Statement statement = connection.createStatement()) {
            for (int index = 0; index < statements.size(); index++) {
                try {
                    statement.execute(statements.get(index));
                } catch (SQLException exception) {
                    throw new SQLException("Lỗi câu lệnh CSDL số " + (index + 1) + ": "
                            + abbreviate(statements.get(index)), exception);
                }
            }
            addColumn(connection,statement,"messages","recalled","BOOLEAN NOT NULL DEFAULT FALSE");
            addColumn(connection,statement,"messages","edited","BOOLEAN NOT NULL DEFAULT FALSE");
            addColumn(connection,statement,"messages","pinned","BOOLEAN NOT NULL DEFAULT FALSE");
            addColumn(connection,statement,"conversation_members","muted","BOOLEAN NOT NULL DEFAULT FALSE");
            addColumn(connection,statement,"conversations","announcement","VARCHAR(500) NULL");
            addColumn(connection,statement,"conversations","invite_code","CHAR(32) NULL UNIQUE");
            addColumn(connection,statement,"conversations","invite_until","DATETIME NULL");
            addColumn(connection,statement,"posts","original_id","INT NULL");
            addColumn(connection,statement,"users","private_account","BOOLEAN NOT NULL DEFAULT FALSE");
            addColumn(connection,statement,"users","email","VARCHAR(190) NULL UNIQUE");
            addColumn(connection,statement,"posts","audience","VARCHAR(16) NOT NULL DEFAULT 'FRIENDS'");
            addColumn(connection,statement,"conversations","avatar_path","VARCHAR(255) NULL");
            addColumn(connection,statement,"conversation_members","is_admin","BOOLEAN NOT NULL DEFAULT FALSE");
            addColumn(connection,statement,"comments","parent_id","INT NULL");
        }
    }

    private static void addColumn(Connection c,Statement s,String table,String name,String definition) throws SQLException {
        try (var columns=c.getMetaData().getColumns(c.getCatalog(),null,table,name)) {
            if(columns.next()) return;
        }
        s.execute("ALTER TABLE "+table+" ADD COLUMN "+name+" "+definition);
    }

    static List<String> parseStatements(String script) {
        List<String> statements = new ArrayList<>();
        if (script == null || script.isBlank()) return statements;

        StringBuilder current = new StringBuilder();
        boolean singleQuoted = false;
        boolean backtickQuoted = false;
        boolean lineComment = false;

        for (int index = 0; index < script.length(); index++) {
            char character = script.charAt(index);
            char next = index + 1 < script.length() ? script.charAt(index + 1) : '\0';

            if (lineComment) {
                if (character == '\n' || character == '\r') {
                    lineComment = false;
                    current.append(' ');
                }
                continue;
            }

            if (!singleQuoted && !backtickQuoted && character == '-' && next == '-') {
                lineComment = true;
                index++;
                continue;
            }

            if (!backtickQuoted && character == '\'') {
                current.append(character);
                if (singleQuoted && next == '\'') {
                    current.append(next);
                    index++;
                } else if (index == 0 || script.charAt(index - 1) != '\\') {
                    singleQuoted = !singleQuoted;
                }
                continue;
            }

            if (!singleQuoted && character == '`') {
                backtickQuoted = !backtickQuoted;
                current.append(character);
                continue;
            }

            if (!singleQuoted && !backtickQuoted && character == ';') {
                addStatement(statements, current);
                continue;
            }
            current.append(character);
        }
        addStatement(statements, current);
        return statements;
    }

    static List<String> executableStatements(String script) {
        return executableStatements(script, true);
    }

    static List<String> executableStatements(String script, boolean seedDemo) {
        return parseStatements(script).stream()
                .filter(statement -> {
                    String normalized = statement.stripLeading().toUpperCase(Locale.ROOT);
                    if (!seedDemo) return normalized.startsWith("CREATE TABLE ");
                    return !normalized.startsWith("CREATE DATABASE")
                            && !normalized.startsWith("DROP DATABASE")
                            && !normalized.startsWith("USE ");
                })
                .toList();
    }

    private static void addStatement(List<String> statements, StringBuilder current) {
        String value = current.toString().trim().replaceFirst("^\\uFEFF", "");
        if (!value.isBlank()) statements.add(value);
        current.setLength(0);
    }

    private static String abbreviate(String sql) {
        String oneLine = sql.replaceAll("\\s+", " ").trim();
        return oneLine.length() <= 120 ? oneLine : oneLine.substring(0, 117) + "...";
    }
}
