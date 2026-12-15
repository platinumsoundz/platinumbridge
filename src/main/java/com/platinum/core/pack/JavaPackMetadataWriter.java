package com.platinum.core.pack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/** Writes Java pack.mcmeta using a temporary file and safe replacement. */
public final class JavaPackMetadataWriter {

    private JavaPackMetadataWriter() {
    }

    public static Path write(JavaPackMetadata metadata, Path outputDirectory) throws IOException {
        Objects.requireNonNull(metadata, "metadata");
        Objects.requireNonNull(outputDirectory, "outputDirectory");

        Path directory = outputDirectory.toAbsolutePath().normalize();
        Files.createDirectories(directory);

        Path target = directory.resolve("pack.mcmeta");
        Path temporary = Files.createTempFile(directory, "pack-metadata-", ".tmp");
        boolean moved = false;
        try {
            Files.writeString(temporary, metadata.toJson(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
            return target;
        } finally {
            if (!moved) {
                Files.deleteIfExists(temporary);
            }
        }
    }
}
