package com.platinum.core.setup;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Resolves a plugin-owned relative data path inside one captured storage scope.
 *
 * <p>LIVE resolves to the historical plugin data root to preserve existing
 * data locations. TEST resolves below a session-specific directory. This
 * helper does not create files, validate symlinks, or isolate server-managed
 * player/world data; the owning persistence adapter must retain its own
 * filesystem safety and recovery checks.</p>
 */
public final class TestModeStoragePaths {

    private TestModeStoragePaths() { }

    public static Path resolve(Path pluginDataFolder,
                               TestModeStorageScope scope,
                               String relativePath) {
        Path root = Objects.requireNonNull(pluginDataFolder, "pluginDataFolder")
                .toAbsolutePath().normalize();
        Objects.requireNonNull(scope, "scope");
        String relative = Objects.requireNonNull(relativePath, "relativePath").trim();
        if (relative.isEmpty()) {
            throw new IllegalArgumentException("A non-empty plugin-relative path is required.");
        }

        Path child = Path.of(relative);
        if (child.isAbsolute() || child.getNameCount() == 0) {
            throw new IllegalArgumentException("Storage path must be relative to the plugin data folder.");
        }
        for (Path part : child) {
            String segment = part.toString();
            if (segment.isBlank() || segment.equals(".") || segment.equals("..")) {
                throw new IllegalArgumentException("Storage path contains an unsafe path segment.");
            }
        }

        Path scopedRoot = scope.isTest() ? root.resolve(scope.namespaceSegment()) : root;
        scopedRoot = scopedRoot.normalize();
        Path resolved = scopedRoot.resolve(child).normalize();
        if (!resolved.startsWith(scopedRoot) || resolved.equals(scopedRoot)) {
            throw new IllegalArgumentException("Storage path escapes its selected scope.");
        }
        return resolved;
    }
}
