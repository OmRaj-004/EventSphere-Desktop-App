package com.eventsphere.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public final class DBUtil {
    private static String jdbcUrl = getEnvOrDefault("EVENTSPHERE_DB_URL",
            "jdbc:postgresql://localhost:5432/eventsphere");
    private static String username = getEnvOrDefault("EVENTSPHERE_DB_USER", "postgres");
    private static String password = getEnvOrDefault("EVENTSPHERE_DB_PASSWORD", "root");

    private static volatile HikariDataSource dataSource;

    private DBUtil() {
    }

    private static String getEnvOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val : fallback;
    }

    public static synchronized void configure(String url, String user, String pass) {
        jdbcUrl = url;
        username = user;
        password = pass;
        close();
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    public static String getUsername() {
        return username;
    }

    private static HikariDataSource getDataSource() {
        if (dataSource == null) {
            synchronized (DBUtil.class) {
                if (dataSource == null) {
                    HikariConfig config = new HikariConfig();
                    config.setJdbcUrl(jdbcUrl);
                    config.setUsername(username);
                    config.setPassword(password);
                    config.setDriverClassName("org.postgresql.Driver");
                    config.setMaximumPoolSize(10);
                    config.setMinimumIdle(2);
                    config.setConnectionTimeout(5000);
                    config.setPoolName("EventSphereDesktopPool");
                    dataSource = new HikariDataSource(config);
                }
            }
        }
        return dataSource;
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(3);
        } catch (Exception e) {
            return false;
        }
    }

    public static void initializeSchemaIfNeeded() throws Exception {
        String sql = null;
        Path localSchema = Path.of("sql", "schema.sql");
        if (Files.exists(localSchema)) {
            sql = Files.readString(localSchema, StandardCharsets.UTF_8);
        } else {
            try (InputStream is = DBUtil.class.getResourceAsStream("/sql/schema.sql")) {
                if (is != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(is, StandardCharsets.UTF_8))) {
                        sql = reader.lines().collect(Collectors.joining("\n"));
                    }
                }
            }
        }
        if (sql == null || sql.isBlank()) {
            throw new IllegalStateException("Schema file sql/schema.sql not found.");
        }
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    public static synchronized void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
