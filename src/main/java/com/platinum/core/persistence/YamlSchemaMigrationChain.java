package com.platinum.core.persistence;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Validates and applies an explicit, contiguous YAML schema migration chain.
 * It never reads or writes files: callers retain control of backup, atomic
 * persistence, rollback and recovery.
 */
public final class YamlSchemaMigrationChain {

    private static final Pattern STORE_ID = Pattern.compile("[a-z0-9][a-z0-9._-]*");
    private static final Pattern CONFIG_PATH = Pattern.compile("[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)*");

    public record Result(int originalVersion, int currentVersion, List<Integer> appliedFromVersions) {
        public Result {
            appliedFromVersions = List.copyOf(appliedFromVersions);
        }

        public boolean changed() {
            return !appliedFromVersions.isEmpty();
        }
    }

    private final String storeId;
    private final String versionPath;
    private final int currentVersion;
    private final int minimumReadableVersion;
    private final Map<Integer, SchemaMigration> migrations;

    public YamlSchemaMigrationChain(String storeId, String versionPath, int currentVersion,
                                    int minimumReadableVersion, List<SchemaMigration> migrations) {
        this.storeId = normalizeStoreId(storeId);
        if (versionPath == null || !CONFIG_PATH.matcher(versionPath).matches()) {
            throw new IllegalArgumentException("Invalid schema version path: " + versionPath);
        }
        if (currentVersion < 0 || minimumReadableVersion < 0
                || minimumReadableVersion > currentVersion) {
            throw new IllegalArgumentException("Invalid schema version range.");
        }
        this.versionPath = versionPath;
        this.currentVersion = currentVersion;
        this.minimumReadableVersion = minimumReadableVersion;
        Objects.requireNonNull(migrations, "migrations");

        Map<Integer, SchemaMigration> indexed = new LinkedHashMap<>();
        for (SchemaMigration migration : migrations) {
            Objects.requireNonNull(migration, "migration");
            int from = migration.fromVersion();
            int to = migration.toVersion();
            if (from < minimumReadableVersion || to != from + 1 || to > currentVersion) {
                throw new IllegalArgumentException("Migration must advance exactly one supported schema version: "
                        + from + " -> " + to);
            }
            if (indexed.putIfAbsent(from, migration) != null) {
                throw new IllegalArgumentException("Duplicate schema migration from version " + from + ".");
            }
        }
        for (int version = minimumReadableVersion; version < currentVersion; version++) {
            if (!indexed.containsKey(version)) {
                throw new IllegalArgumentException("Missing schema migration from version " + version + ".");
            }
        }
        this.migrations = Collections.unmodifiableMap(indexed);
    }

    public String storeId() {
        return storeId;
    }

    public int currentVersion() {
        return currentVersion;
    }

    public int minimumReadableVersion() {
        return minimumReadableVersion;
    }

    /**
     * Applies each required migration in memory. If a migration fails, callers
     * must discard this YAML document and leave the source file untouched.
     */
    public Result migrate(YamlConfiguration document) {
        Objects.requireNonNull(document, "document");
        int original = readVersion(document);
        if (original < minimumReadableVersion) {
            throw new MigrationException(storeId, "Schema " + original
                    + " is older than the minimum supported schema " + minimumReadableVersion + ".");
        }
        if (original > currentVersion) {
            throw new MigrationException(storeId, "Schema " + original
                    + " is newer than this plugin supports (" + currentVersion + ").");
        }

        List<Integer> applied = new ArrayList<>();
        for (int version = original; version < currentVersion; version++) {
            SchemaMigration migration = migrations.get(version);
            try {
                migration.migrate(document);
                document.set(versionPath, version + 1);
                applied.add(version);
            } catch (Exception | LinkageError failure) {
                throw new MigrationException(storeId, "Migration " + version + " -> "
                        + (version + 1) + " failed; discard the in-memory document.", failure);
            }
        }
        return new Result(original, currentVersion, applied);
    }

    private int readVersion(YamlConfiguration document) {
        Object raw = document.get(versionPath);
        if (raw == null) return 0;
        if (raw instanceof Number number) {
            double numeric = number.doubleValue();
            long integral = number.longValue();
            if (!Double.isFinite(numeric) || numeric != integral
                    || integral < Integer.MIN_VALUE || integral > Integer.MAX_VALUE) {
                throw new MigrationException(storeId, "Schema version is not a valid integer.");
            }
            return (int) integral;
        }
        if (raw instanceof String text) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException invalid) {
                throw new MigrationException(storeId, "Schema version is not a valid integer.", invalid);
            }
        }
        throw new MigrationException(storeId, "Schema version has an unsupported data type.");
    }

    private static String normalizeStoreId(String value) {
        if (value == null) throw new IllegalArgumentException("storeId cannot be null.");
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (!STORE_ID.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid store ID: " + value);
        }
        return normalized;
    }

    public static final class MigrationException extends IllegalStateException {
        public MigrationException(String storeId, String message) {
            super("Store '" + storeId + "': " + message);
        }

        public MigrationException(String storeId, String message, Throwable cause) {
            super("Store '" + storeId + "': " + message, cause);
        }
    }
}
