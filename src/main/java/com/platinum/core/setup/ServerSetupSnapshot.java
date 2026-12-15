package com.platinum.core.setup;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Immutable read-only capture of the explicitly supported server setup keys.
 * Missing keys remain missing; this model never invents configuration defaults.
 */
public final class ServerSetupSnapshot {
    private static final Set<String> SUPPORTED_PATHS = Set.of(
            "core.spawn-village.mode",
            "core.spawn-village.respawn-mode",
            "core.spawn-village.spawn-location.world",
            "core.spawn-village.spawn-location.x",
            "core.spawn-village.spawn-location.y",
            "core.spawn-village.spawn-location.z",
            "core.spawn-village.spawn-location.yaw",
            "core.spawn-village.spawn-location.pitch");

    private final Map<String, String> values;
    private final String fingerprint;

    public ServerSetupSnapshot(Map<String, String> values) {
        Objects.requireNonNull(values, "values");
        Map<String, String> copied = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String path = Objects.requireNonNull(entry.getKey(), "snapshot path");
            String value = Objects.requireNonNull(entry.getValue(), "snapshot value for " + path);
            if (!SUPPORTED_PATHS.contains(path)) {
                throw new IllegalArgumentException("Unsupported setup snapshot path: " + path);
            }
            copied.put(path, value);
        }
        this.values = Collections.unmodifiableMap(copied);
        this.fingerprint = fingerprint(copied);
    }

    public static Set<String> supportedPaths() {
        return SUPPORTED_PATHS;
    }

    public boolean contains(String path) {
        return values.containsKey(Objects.requireNonNull(path, "path"));
    }

    /** Returns null when the supported setting was absent from the captured source. */
    public String valueOf(String path) {
        return values.get(Objects.requireNonNull(path, "path"));
    }

    public Map<String, String> values() {
        return values;
    }

    public String snapshotFingerprint() {
        return fingerprint;
    }

    private static String fingerprint(Map<String, String> values) {
        StringBuilder canonical = new StringBuilder();
        new TreeMap<>(values).forEach((path, value) -> {
            appendField(canonical, path);
            appendField(canonical, value);
        });
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void appendField(StringBuilder target, String value) {
        target.append(value.length()).append(':').append(value);
    }
}
