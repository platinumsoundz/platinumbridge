package com.platinum.core.pack;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds deterministic ZIP-based resource-pack archives without publishing them.
 *
 * Bedrock .mcpack files are ZIP archives with a root manifest.json. Java packs
 * are ZIP archives with a root pack.mcmeta. This class only packages files; it
 * does not generate assets, mappings, or host-specific delivery configuration.
 */
public final class ResourcePackArchiveBuilder {

    public Path buildBedrockPack(Path sourceDirectory, Path outputFile) throws IOException {
        return build(sourceDirectory, outputFile, "manifest.json");
    }

    public Path buildJavaPack(Path sourceDirectory, Path outputFile) throws IOException {
        return build(sourceDirectory, outputFile, "pack.mcmeta");
    }

    private Path build(Path sourceDirectory, Path outputFile, String requiredFile) throws IOException {
        Objects.requireNonNull(sourceDirectory, "sourceDirectory");
        Objects.requireNonNull(outputFile, "outputFile");

        Path root = sourceDirectory.toAbsolutePath().normalize();
        Path output = outputFile.toAbsolutePath().normalize();
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(root)) {
            throw new IOException("Pack source must be a real directory: " + root);
        }
        if (output.startsWith(root)) {
            throw new IOException("Pack archive output must be outside the source directory.");
        }
        if (!Files.isRegularFile(root.resolve(requiredFile), LinkOption.NOFOLLOW_LINKS)
                || Files.isSymbolicLink(root.resolve(requiredFile))) {
            throw new IOException("Pack source is missing its root " + requiredFile);
        }

        List<Path> files;
        try (Stream<Path> paths = Files.walk(root)) {
            files = paths.filter(path -> !path.equals(root))
                    .sorted(Comparator.comparing(path -> root.relativize(path).toString()))
                    .toList();
        }

        for (Path path : files) {
            if (Files.isSymbolicLink(path)) {
                throw new IOException("Symbolic links are not allowed in resource packs: " + path);
            }
            if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Unsupported resource-pack entry: " + path);
            }
        }

        Path parent = output.getParent();
        if (parent == null) {
            throw new IOException("Archive output must have a parent directory.");
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "pack-" + output.getFileName(), ".tmp");
        boolean moved = false;
        try {
            try (OutputStream fileOutput = Files.newOutputStream(temporary);
                 ZipOutputStream zip = new ZipOutputStream(fileOutput)) {
                for (Path path : files) {
                    String entryName = root.relativize(path).toString().replace('\\', '/');
                    if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
                        if (!entryName.endsWith("/")) {
                            entryName += "/";
                        }
                        ZipEntry entry = new ZipEntry(entryName);
                        entry.setTime(0L);
                        zip.putNextEntry(entry);
                        zip.closeEntry();
                    } else {
                        ZipEntry entry = new ZipEntry(entryName);
                        entry.setTime(0L);
                        zip.putNextEntry(entry);
                        try (InputStream input = Files.newInputStream(path)) {
                            input.transferTo(zip);
                        }
                        zip.closeEntry();
                    }
                }
            }
            try {
                Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
            return output;
        } finally {
            if (!moved) {
                Files.deleteIfExists(temporary);
            }
        }
    }
}
