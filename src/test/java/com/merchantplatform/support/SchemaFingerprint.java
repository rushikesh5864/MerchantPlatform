package com.merchantplatform.support;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Computes a hash of everything structural in schema {@code app}: relations, columns (type, length,
 * precision, nullability, default), constraints and indexes. Two equal fingerprints taken before and
 * after the application starts prove the application changed no database object.
 */
public final class SchemaFingerprint {

    private static final String FINGERPRINT_SQL = """
            SELECT md5(string_agg(item, '|' ORDER BY item)) FROM (
                SELECT 'R:' || c.relname || ':' || c.relkind::text AS item
                  FROM pg_class c
                 WHERE c.relnamespace = 'app'::regnamespace
                UNION ALL
                SELECT 'C:' || table_name || '.' || column_name || ':' || data_type
                       || ':' || coalesce(character_maximum_length::text, '')
                       || ':' || coalesce(numeric_precision::text, '') || ',' || coalesce(numeric_scale::text, '')
                       || ':' || is_nullable || ':' || coalesce(column_default, '')
                  FROM information_schema.columns
                 WHERE table_schema = 'app'
                UNION ALL
                SELECT 'K:' || conrelid::regclass::text || ':' || conname || ':' || pg_get_constraintdef(oid)
                  FROM pg_constraint
                 WHERE connamespace = 'app'::regnamespace
                UNION ALL
                SELECT 'I:' || indexname || ':' || indexdef
                  FROM pg_indexes
                 WHERE schemaname = 'app'
            ) s
            """;

    private static final String TABLE_COUNT_SQL =
            "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'app' AND table_type = 'BASE TABLE'";

    private SchemaFingerprint() {
    }

    public static String of(String jdbcUrl, String username, String password) {
        return querySingle(jdbcUrl, username, password, FINGERPRINT_SQL);
    }

    public static int tableCount(String jdbcUrl, String username, String password) {
        return Integer.parseInt(querySingle(jdbcUrl, username, password, TABLE_COUNT_SQL));
    }

    private static String querySingle(String jdbcUrl, String username, String password, String sql) {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password);
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read schema metadata", e);
        }
    }
}
