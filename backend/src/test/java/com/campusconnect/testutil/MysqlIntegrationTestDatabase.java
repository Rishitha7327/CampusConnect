package com.campusconnect.testutil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.testcontainers.mysql.MySQLContainer;

public final class MysqlIntegrationTestDatabase implements AutoCloseable {

    private static final String EXTERNAL_URL_PROPERTY = "campusconnect.test.mysql.url";
    private static final String EXTERNAL_USERNAME_PROPERTY = "campusconnect.test.mysql.username";
    private static final String EXTERNAL_PASSWORD_PROPERTY = "campusconnect.test.mysql.password";
    private static final String EXTERNAL_URL_ENV = "CAMPUSCONNECT_TEST_MYSQL_URL";
    private static final String EXTERNAL_USERNAME_ENV = "CAMPUSCONNECT_TEST_MYSQL_USERNAME";
    private static final String EXTERNAL_PASSWORD_ENV = "CAMPUSCONNECT_TEST_MYSQL_PASSWORD";

    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final String adminUrl;
    private final String databaseName;
    private final MySQLContainer container;
    private final AtomicBoolean closed = new AtomicBoolean();

    private MysqlIntegrationTestDatabase(
            String jdbcUrl,
            String username,
            String password,
            String adminUrl,
            String databaseName,
            MySQLContainer container) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
        this.adminUrl = adminUrl;
        this.databaseName = databaseName;
        this.container = container;
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }

    public static MysqlIntegrationTestDatabase create(String namePrefix) {
        String safePrefix = namePrefix.replaceAll("[^A-Za-z0-9_]", "_");
        if (safePrefix.length() > 12) {
            safePrefix = safePrefix.substring(0, 12);
        }
        String databaseName = "ccit_" + safePrefix + "_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        String externalUrl = setting(EXTERNAL_URL_PROPERTY, EXTERNAL_URL_ENV);
        if (externalUrl == null) {
            MySQLContainer container = new MySQLContainer("mysql:8.0")
                    .withDatabaseName(databaseName)
                    .withUsername("it_" + databaseName)
                    .withPassword(UUID.randomUUID().toString());
            container.start();
            return new MysqlIntegrationTestDatabase(
                    container.getJdbcUrl(),
                    container.getUsername(),
                    container.getPassword(),
                    null,
                    null,
                    container);
        }

        String username = requiredSetting(EXTERNAL_USERNAME_PROPERTY, EXTERNAL_USERNAME_ENV);
        String password = setting(EXTERNAL_PASSWORD_PROPERTY, EXTERNAL_PASSWORD_ENV);
        if (password == null) {
            password = "";
        }
        String adminUrl = serverUrl(externalUrl);
        try (Connection connection = DriverManager.getConnection(adminUrl, username, password);
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName
                    + " CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not create disposable integration-test database " + databaseName,
                    exception);
        }

        return new MysqlIntegrationTestDatabase(
                databaseUrl(externalUrl, databaseName),
                username,
                password,
                adminUrl,
                databaseName,
                null);
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        if (container != null) {
            container.stop();
            return;
        }
        try (Connection connection = DriverManager.getConnection(adminUrl, username, password);
                Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE " + databaseName);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not remove disposable integration-test database " + databaseName,
                    exception);
        }
    }

    private static String setting(String propertyName, String environmentName) {
        String value = System.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentName);
        }
        return value == null || value.isBlank() ? null : value;
    }

    private static String requiredSetting(String propertyName, String environmentName) {
        String value = setting(propertyName, environmentName);
        if (value == null) {
            throw new IllegalStateException(
                    "A disposable MySQL username must be configured.");
        }
        return value;
    }

    private static String serverUrl(String jdbcUrl) {
        int queryIndex = jdbcUrl.indexOf('?');
        String baseUrl = queryIndex < 0 ? jdbcUrl : jdbcUrl.substring(0, queryIndex);
        String query = queryIndex < 0 ? "" : jdbcUrl.substring(queryIndex);
        int databaseSeparator = baseUrl.indexOf('/', "jdbc:mysql://".length());
        if (databaseSeparator >= 0 && databaseSeparator != baseUrl.length() - 1) {
            throw new IllegalArgumentException(
                    "The disposable MySQL URL must not select an existing database.");
        }
        String serverUrl = databaseSeparator < 0
                ? baseUrl + "/"
                : baseUrl;
        return serverUrl + query;
    }

    private static String databaseUrl(String jdbcUrl, String databaseName) {
        int queryIndex = jdbcUrl.indexOf('?');
        String baseUrl = queryIndex < 0 ? jdbcUrl : jdbcUrl.substring(0, queryIndex);
        String query = queryIndex < 0 ? "" : jdbcUrl.substring(queryIndex);
        String serverUrl = serverUrl(jdbcUrl);
        return serverUrl.substring(0, serverUrl.length() - query.length())
                + databaseName
                + query;
    }
}
