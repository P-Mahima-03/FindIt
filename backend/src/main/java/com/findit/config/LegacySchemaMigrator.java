package com.findit.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Applies backward-compatible column additions, ENUM-to-VARCHAR widenings, role migrations,
 * and null backfills on existing H2/MySQL databases BEFORE Hibernate ddl-auto=update
 * and {@link DataSeeder} execute.
 */
@Component("legacySchemaMigrator")
public class LegacySchemaMigrator {

    private static final Logger log = LoggerFactory.getLogger(LegacySchemaMigrator.class);

    private final DataSource dataSource;

    public LegacySchemaMigrator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostConstruct
    public void migrate() {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            String catalog = conn.getCatalog();
            String schema = conn.getSchema();
            String product = meta.getDatabaseProductName() == null
                    ? ""
                    : meta.getDatabaseProductName().toLowerCase(Locale.ROOT);
            boolean isH2 = product.contains("h2");
            boolean isMySql = product.contains("mysql") || product.contains("mariadb");

            if (tableExists(meta, catalog, schema, "users")) {
                migrateUsersTable(conn, meta, catalog, schema, isH2, isMySql);
            }
            if (tableExists(meta, catalog, schema, "items")) {
                migrateItemsTable(conn, meta, catalog, schema, isH2, isMySql);
            }
            if (tableExists(meta, catalog, schema, "claims")) {
                migrateClaimsTable(conn, meta, catalog, schema, isH2, isMySql);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to run backward-compatible schema migration", ex);
        }
    }

    private void migrateUsersTable(
            Connection conn,
            DatabaseMetaData meta,
            String catalog,
            String schema,
            boolean isH2,
            boolean isMySql
    ) throws SQLException {
        Set<String> cols = getColumnNames(meta, catalog, schema, "users");
        String actualTable = findActualTableName(meta, catalog, schema, "users");
        if (actualTable == null) {
            return;
        }

        if (cols.contains("role")) {
            // Drop/widen legacy H2 ENUM('ADMIN','USER') or MySQL ENUM/CHECK constraints
            // BEFORE updating legacy 'USER' or NULL rows to 'STUDENT'.
            convertEnumColumnToVarchar(conn, meta, catalog, schema, actualTable, "role", 20, isH2, isMySql);

            int updated = executeUpdate(conn,
                    "UPDATE users SET role = 'STUDENT' WHERE role = 'USER' OR role IS NULL");
            if (updated > 0) {
                log.info("Schema migration: migrated {} legacy USER/NULL role(s) to STUDENT", updated);
            }

            enforceNotNullVarchar(conn, actualTable, "role", 20, isH2, isMySql);
        }
        if (cols.contains("enabled")) {
            execute(conn, "UPDATE users SET enabled = TRUE WHERE enabled IS NULL");
        }
    }

    private void migrateItemsTable(
            Connection conn,
            DatabaseMetaData meta,
            String catalog,
            String schema,
            boolean isH2,
            boolean isMySql
    ) throws SQLException {
        Set<String> cols = getColumnNames(meta, catalog, schema, "items");
        String actualTable = findActualTableName(meta, catalog, schema, "items");
        if (actualTable == null) {
            return;
        }

        addBooleanIfMissing(conn, cols, "items", "flagged", false);
        addVarcharIfMissing(conn, cols, "items", "flag_reason", 500);
        addBigintIfMissing(conn, cols, "items", "flagged_by_id");
        addTimestampIfMissing(conn, cols, "items", "flagged_at");

        addVarcharIfMissing(conn, cols, "items", "image_url", 300);
        addBigintIfMissing(conn, cols, "items", "reporter_id");

        // Staff verification & handover columns
        addBooleanIfMissing(conn, cols, "items", "staff_verified", false);
        addBigintIfMissing(conn, cols, "items", "verified_by_id");
        addTimestampIfMissing(conn, cols, "items", "verified_at");
        addVarcharIfMissing(conn, cols, "items", "staff_notes", 500);
        addBigintIfMissing(conn, cols, "items", "assigned_staff_id");

        addVarcharIfMissing(conn, cols, "items", "handover_to_name", 120);
        addVarcharIfMissing(conn, cols, "items", "handover_to_email", 180);
        addVarcharIfMissing(conn, cols, "items", "handover_student_id", 80);
        addVarcharIfMissing(conn, cols, "items", "handover_note", 500);
        addBigintIfMissing(conn, cols, "items", "handover_by_id");
        addTimestampIfMissing(conn, cols, "items", "handover_at");

        // Moderation columns
        if (!cols.contains("moderation_status")) {
            execute(conn, "ALTER TABLE items ADD COLUMN moderation_status VARCHAR(24) DEFAULT 'NONE' NOT NULL");
            execute(conn, "UPDATE items SET moderation_status = 'FLAGGED' WHERE flagged = TRUE");
            log.info("Schema migration: added items.moderation_status");
        } else {
            convertEnumColumnToVarchar(conn, meta, catalog, schema, actualTable, "moderation_status", 24, isH2, isMySql);
            execute(conn, "UPDATE items SET moderation_status = 'NONE' WHERE moderation_status IS NULL");
            enforceNotNullVarchar(conn, actualTable, "moderation_status", 24, isH2, isMySql);
        }
        addVarcharIfMissing(conn, cols, "items", "moderation_note", 500);
        addBigintIfMissing(conn, cols, "items", "moderated_by_id");
        addTimestampIfMissing(conn, cols, "items", "moderated_at");

        if (cols.contains("status")) {
            // Widen legacy H2 ENUM('OPEN','CLAIM_PENDING','CLAIMED','CLOSED') to VARCHAR(24)
            convertEnumColumnToVarchar(conn, meta, catalog, schema, actualTable, "status", 24, isH2, isMySql);
            execute(conn, "UPDATE items SET status = 'OPEN' WHERE status IS NULL");
            enforceNotNullVarchar(conn, actualTable, "status", 24, isH2, isMySql);
        }
        if (cols.contains("created_at")) {
            execute(conn, "UPDATE items SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL");
        }
        if (!cols.contains("updated_at")) {
            execute(conn, "ALTER TABLE items ADD COLUMN updated_at TIMESTAMP");
            execute(conn, "UPDATE items SET updated_at = COALESCE(created_at, CURRENT_TIMESTAMP)");
            log.info("Schema migration: added and backfilled items.updated_at");
        } else {
            execute(conn, "UPDATE items SET updated_at = COALESCE(created_at, CURRENT_TIMESTAMP) WHERE updated_at IS NULL");
        }
    }

    private void migrateClaimsTable(
            Connection conn,
            DatabaseMetaData meta,
            String catalog,
            String schema,
            boolean isH2,
            boolean isMySql
    ) throws SQLException {
        Set<String> cols = getColumnNames(meta, catalog, schema, "claims");
        String actualTable = findActualTableName(meta, catalog, schema, "claims");
        if (actualTable == null) {
            return;
        }

        addBigintIfMissing(conn, cols, "claims", "claimant_id");
        addVarcharIfMissing(conn, cols, "claims", "review_note", 500);
        addBigintIfMissing(conn, cols, "claims", "reviewed_by_id");
        addTimestampIfMissing(conn, cols, "claims", "reviewed_at");

        // Dispute columns
        addBooleanIfMissing(conn, cols, "claims", "disputed", false);
        addVarcharIfMissing(conn, cols, "claims", "dispute_reason", 500);
        addTimestampIfMissing(conn, cols, "claims", "disputed_at");

        // Handover columns
        addBooleanIfMissing(conn, cols, "claims", "handover_verified", false);
        addVarcharIfMissing(conn, cols, "claims", "handover_student_id", 80);
        addVarcharIfMissing(conn, cols, "claims", "handover_note", 500);
        addBigintIfMissing(conn, cols, "claims", "handover_by_id");
        addTimestampIfMissing(conn, cols, "claims", "handover_at");

        // Moderation columns
        addVarcharIfMissing(conn, cols, "claims", "moderation_note", 500);
        addBigintIfMissing(conn, cols, "claims", "moderated_by_id");
        addTimestampIfMissing(conn, cols, "claims", "moderated_at");

        if (cols.contains("status")) {
            // Widen legacy H2 ENUM('PENDING','APPROVED','REJECTED') to VARCHAR(24)
            convertEnumColumnToVarchar(conn, meta, catalog, schema, actualTable, "status", 24, isH2, isMySql);
            execute(conn, "UPDATE claims SET status = 'PENDING' WHERE status IS NULL");
            enforceNotNullVarchar(conn, actualTable, "status", 24, isH2, isMySql);
        }
        if (cols.contains("created_at")) {
            execute(conn, "UPDATE claims SET created_at = CURRENT_TIMESTAMP WHERE created_at IS NULL");
        }
    }

    /**
     * Converts a legacy ENUM (or CHECK-constrained) column to a plain VARCHAR so new enum
     * values can be migrated and persisted safely without losing any existing rows.
     */
    private void convertEnumColumnToVarchar(
            Connection conn,
            DatabaseMetaData meta,
            String catalog,
            String schema,
            String table,
            String column,
            int length,
            boolean isH2,
            boolean isMySql
    ) throws SQLException {
        if (isH2) {
            dropH2CheckConstraintsForColumn(conn, schema, table, column);
            // Convert H2 ENUM(...) or narrow VARCHAR to VARCHAR(length), temporarily allowing NULL
            // so subsequent backfill UPDATEs succeed cleanly.
            execute(conn, "ALTER TABLE " + table + " ALTER COLUMN " + column + " SET DATA TYPE VARCHAR(" + length + ")");
            execute(conn, "ALTER TABLE " + table + " ALTER COLUMN " + column + " SET NULL");
            log.info("Schema migration (H2): converted {}.{} to VARCHAR({})", table, column, length);
        } else if (isMySql) {
            execute(conn, "ALTER TABLE " + table + " MODIFY COLUMN " + column + " VARCHAR(" + length + ") NULL");
            log.info("Schema migration (MySQL): converted {}.{} to VARCHAR({})", table, column, length);
        }
    }

    private void enforceNotNullVarchar(
            Connection conn,
            String table,
            String column,
            int length,
            boolean isH2,
            boolean isMySql
    ) throws SQLException {
        if (isH2) {
            execute(conn, "ALTER TABLE " + table + " ALTER COLUMN " + column + " SET NOT NULL");
        } else if (isMySql) {
            execute(conn, "ALTER TABLE " + table + " MODIFY COLUMN " + column + " VARCHAR(" + length + ") NOT NULL");
        }
    }

    /**
     * Drops any H2 CHECK constraints referencing the target column so legacy
     * Hibernate-generated constraints like {@code CHECK (ROLE IN ('ADMIN','USER'))}
     * cannot block migrating existing rows to new enum values.
     */
    private void dropH2CheckConstraintsForColumn(
            Connection conn,
            String schema,
            String table,
            String column
    ) {
        String sql = """
                SELECT tc.CONSTRAINT_NAME
                FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
                JOIN INFORMATION_SCHEMA.CHECK_CONSTRAINTS cc
                  ON tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA
                 AND tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME
                WHERE UPPER(tc.TABLE_NAME) = UPPER(?)
                  AND tc.CONSTRAINT_TYPE = 'CHECK'
                  AND (UPPER(tc.CONSTRAINT_SCHEMA) = UPPER(?) OR ? IS NULL)
                  AND UPPER(cc.CHECK_CLAUSE) LIKE UPPER(?)
                """;
        List<String> constraintNames = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, schema);
            ps.setString(3, schema);
            ps.setString(4, "%" + column + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    constraintNames.add(rs.getString(1));
                }
            }
        } catch (SQLException ex) {
            log.debug("Could not inspect H2 CHECK constraints for {}.{}: {}", table, column, ex.getMessage());
            return;
        }

        for (String name : constraintNames) {
            try {
                execute(conn, "ALTER TABLE " + table + " DROP CONSTRAINT \"" + name + "\"");
                log.info("Schema migration (H2): dropped CHECK constraint {} on {}.{}", name, table, column);
            } catch (SQLException ex) {
                log.debug("Could not drop H2 CHECK constraint {}: {}", name, ex.getMessage());
            }
        }
    }

    private void addBooleanIfMissing(Connection conn, Set<String> cols, String table, String col, boolean defaultVal)
            throws SQLException {
        String def = defaultVal ? "TRUE" : "FALSE";
        if (!cols.contains(col)) {
            execute(conn, "ALTER TABLE " + table + " ADD COLUMN " + col + " BOOLEAN DEFAULT " + def + " NOT NULL");
            log.info("Schema migration: added {}.{} with DEFAULT {} NOT NULL", table, col, def);
        } else {
            execute(conn, "UPDATE " + table + " SET " + col + " = " + def + " WHERE " + col + " IS NULL");
        }
    }

    private void addVarcharIfMissing(Connection conn, Set<String> cols, String table, String col, int length)
            throws SQLException {
        if (!cols.contains(col)) {
            execute(conn, "ALTER TABLE " + table + " ADD COLUMN " + col + " VARCHAR(" + length + ")");
            log.info("Schema migration: added {}.{}", table, col);
        }
    }

    private void addBigintIfMissing(Connection conn, Set<String> cols, String table, String col)
            throws SQLException {
        if (!cols.contains(col)) {
            execute(conn, "ALTER TABLE " + table + " ADD COLUMN " + col + " BIGINT");
            log.info("Schema migration: added {}.{}", table, col);
        }
    }

    private void addTimestampIfMissing(Connection conn, Set<String> cols, String table, String col)
            throws SQLException {
        if (!cols.contains(col)) {
            execute(conn, "ALTER TABLE " + table + " ADD COLUMN " + col + " TIMESTAMP");
            log.info("Schema migration: added {}.{}", table, col);
        }
    }

    private boolean tableExists(DatabaseMetaData meta, String catalog, String schema, String targetTable)
            throws SQLException {
        try (ResultSet rs = meta.getTables(catalog, schema, null, new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (name != null && name.equalsIgnoreCase(targetTable)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Set<String> getColumnNames(DatabaseMetaData meta, String catalog, String schema, String targetTable)
            throws SQLException {
        String actualTable = findActualTableName(meta, catalog, schema, targetTable);
        Set<String> names = new HashSet<>();
        if (actualTable == null) {
            return names;
        }
        try (ResultSet rs = meta.getColumns(catalog, schema, actualTable, null)) {
            while (rs.next()) {
                String col = rs.getString("COLUMN_NAME");
                if (col != null) {
                    names.add(col.toLowerCase(Locale.ROOT));
                }
            }
        }
        return names;
    }

    private String findActualTableName(DatabaseMetaData meta, String catalog, String schema, String targetTable)
            throws SQLException {
        try (ResultSet rs = meta.getTables(catalog, schema, null, new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (name != null && name.equalsIgnoreCase(targetTable)) {
                    return name;
                }
            }
        }
        return null;
    }

    private void execute(Connection conn, String sql) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private int executeUpdate(Connection conn, String sql) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            return stmt.executeUpdate(sql);
        }
    }
}
