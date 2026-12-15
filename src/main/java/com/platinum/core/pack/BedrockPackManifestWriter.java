package com.platinum.core.pack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

/** Writes a generated manifest safely without exposing a partially written file. */
public final class BedrockPackManifestWriter {

    private BedrockPackManifestWriter() {
    }

    public static Path write(BedrockPackManifest manifest, Path outputDirectory) throws IOException {
        Objects.requireNonNull(manifest, "manifest");
        Objects.requireNonNull(outputDirectory, "outputDirectory");

        Path directory = outputDirectory.toAbsolutePath().normalize();
        Files.createDirectories(directory);

        Path target = directory.resolve("manifest.json");
        Path temporary = Files.createTempFile(directory, "manifest-", ".tmp");
        boolean moved = false;
        try {
            Files.writeString(temporary, manifest.toJson(), StandardCharsets.UTF_8);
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
