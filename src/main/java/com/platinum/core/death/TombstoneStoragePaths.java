package com.platinum.core.death;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Objects;

/** No-follow path validation for tombstone records and their storage directory. */
final class TombstoneStoragePaths {
    private TombstoneStoragePaths() { }

    static void requireSafeDirectory(Path directory) throws IOException {
        Path current = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Tombstone directory path contains a symbolic link: "
                        + current.getFileName());
            }
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Tombstone directory path contains a non-directory component: "
                        + current.getFileName());
            }
            current = current.getParent();
        }
    }

    static void requireSafeFile(Path file) throws IOException {
        Path normalized = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Path parent = normalized.getParent();
        if (parent != null) requireSafeDirectory(parent);
        if (Files.isSymbolicLink(normalized)) {
            throw new IOException("Tombstone file path is a symbolic link: " + normalized.getFileName());
        }
        if (Files.exists(normalized, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(normalized, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Tombstone file path is not a regular file: " + normalized.getFileName());
        }
    }
}
