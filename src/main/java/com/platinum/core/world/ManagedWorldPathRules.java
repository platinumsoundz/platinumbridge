package com.platinum.core.world;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Read-only resolver for world directories owned by PlatinumBridge.
 * It never creates directories, copies worlds or changes filesystem contents.
 */
public final class ManagedWorldPathRules {
    public record Resolution(boolean permitted, String worldName, Path path,
                             boolean targetExists, String blocker) {
        public Resolution {
            blocker = blocker == null ? "" : blocker;
        }
    }

    private ManagedWorldPathRules() { }

    public static Resolution resolve(Path managedRoot, String worldName) {
        if (managedRoot == null) return denied("Managed world root is unavailable.");
        if (worldName == null) return denied("World name is invalid.");

        String normalized = worldName.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            return denied("World name must be a safe 1–64 character path segment.");
        }

        Path root = managedRoot.toAbsolutePath().normalize();
        Path target = root.resolve(normalized).normalize();
        if (!Objects.equals(target.getParent(), root)) {
            return denied("World path escapes the approved managed root.");
        }
        if (!hasNoSymlinkComponents(root)) {
            return denied("Managed world root contains a symbolic link or unsafe path component.");
        }
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(root)) {
            return denied("Managed world root must be an existing readable directory.");
        }
        if (Files.isSymbolicLink(target)) {
            return denied("World target is a symbolic link.");
        }
        boolean exists = Files.exists(target, LinkOption.NOFOLLOW_LINKS);
        if (exists && (!Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(target))) {
            return denied("World target exists but is not a readable directory.");
        }
        return new Resolution(true, normalized, target, exists, "");
    }

    private static boolean hasNoSymlinkComponents(Path path) {
        Path current = path;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static Resolution denied(String blocker) {
        return new Resolution(false, null, null, false, blocker);
    }
}
