package com.platinum.core.setup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Resolves a plugin-owned relative data path inside one captured storage scope.
 *
 * <p>LIVE resolves to the historical plugin data root to preserve existing
 * data locations. TEST resolves below a session-specific directory. Existing
 * symlink ancestors are resolved and rejected when they escape the selected
 * scope. This is a resolution-time check, not protection against a hostile
 * filesystem race between resolution and a later file open; persistence
 * adapters must still use safe file-opening and recovery practices.</p>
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

        Path scopedRoot = (scope.isTest() ? root.resolve(scope.namespaceSegment()) : root).normalize();
        Path resolved = scopedRoot.resolve(child).normalize();
        if (!resolved.startsWith(scopedRoot) || resolved.equals(scopedRoot)) {
            throw new IllegalArgumentException("Storage path escapes its selected scope.");
        }

        try {
            Path realRoot = resolveExistingAncestor(root);
            Path realScopedRoot = resolveExistingAncestor(scopedRoot);
            Path realResolved = resolveExistingAncestor(resolved);
            if (!realScopedRoot.startsWith(realRoot)) {
                throw new IllegalArgumentException("Selected storage scope resolves outside the plugin data folder.");
            }
            if (!realResolved.startsWith(realScopedRoot) || realResolved.equals(realScopedRoot)) {
                throw new IllegalArgumentException("Storage path resolves outside its selected scope.");
            }
        } catch (IOException | SecurityException failure) {
            throw new IllegalArgumentException("Storage path could not be safely resolved.", failure);
        }
        return resolved;
    }

    /**
     * Resolves the nearest existing ancestor (including symlinks), then adds
     * the still-missing suffix without creating anything on disk.
     */
    private static Path resolveExistingAncestor(Path path) throws IOException {
        Path cursor = path.toAbsolutePath().normalize();
        Deque<Path> missing = new ArrayDeque<>();
        while (cursor != null && !Files.exists(cursor, LinkOption.NOFOLLOW_LINKS)) {
            Path name = cursor.getFileName();
            if (name != null) {
                missing.addFirst(name);
            }
            cursor = cursor.getParent();
        }
        if (cursor == null) {
            throw new IOException("Storage path has no existing filesystem ancestor.");
        }
        Path resolved = cursor.toRealPath();
        for (Path segment : missing) {
            resolved = resolved.resolve(segment);
        }
        return resolved.normalize();
    }
}
