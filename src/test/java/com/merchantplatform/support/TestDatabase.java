package com.merchantplatform.support;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * Chooses the PostgreSQL used by the integration tests, once per JVM.
 * <p>
 * Settings are read from {@code -D} system properties first, then environment variables:
 * <ul>
 *   <li>{@code TEST_DB_URL} — e.g. {@code jdbc:postgresql://localhost:5432/merchant_platform_test}</li>
 *   <li>{@code TEST_DB_USERNAME} (default {@code postgres}), {@code TEST_DB_PASSWORD} (default empty)</li>
 * </ul>
 * Use a dedicated test database: the tests insert users, merchants and staff.
 */
final class TestDatabase {

    static final String URL_SETTING = "TEST_DB_URL";

    private static Connection connection;

    private TestDatabase() {
    }

    static boolean externalConfigured() {
        return setting(URL_SETTING) != null;
    }

    static synchronized Connection get() {
        if (connection == null) {
            connection = externalConfigured() ? external() : container();
        }
        return connection;
    }

    private static Connection external() {
        String username = setting("TEST_DB_USERNAME");
        String password = setting("TEST_DB_PASSWORD");
        return new Connection(setting(URL_SETTING), username == null ? "postgres" : username,
                password == null ? "" : password);
    }

    @SuppressWarnings({"rawtypes", "resource"})
    private static Connection container() {
        PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:18"));
        // The dump assigns ownership to role "postgres", so the container must run as that user.
        postgres.withUsername("postgres");
        postgres.withPassword("postgres");
        postgres.withDatabaseName("merchant_platform");
        // The official image runs these with psql in name order; psql understands the dump's \restrict lines.
        postgres.withCopyFileToContainer(MountableFile.forClasspathResource("db/merchant_platform_schema.sql"),
                "/docker-entrypoint-initdb.d/01-schema.sql");
        postgres.withCopyFileToContainer(MountableFile.forClasspathResource("seed/001_identity_roles_permissions.sql"),
                "/docker-entrypoint-initdb.d/02-seed-roles.sql");
        postgres.withCopyFileToContainer(MountableFile.forClasspathResource("seed/002_merchant_categories.sql"),
                "/docker-entrypoint-initdb.d/03-seed-categories.sql");
        postgres.start();
        return new Connection(postgres.getJdbcUrl(), "postgres", "postgres");
    }

    static String setting(String name) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank()) {
            value = System.getenv(name);
        }
        return value == null || value.isBlank() ? null : value.strip();
    }

    record Connection(String url, String username, String password) {
    }
}
