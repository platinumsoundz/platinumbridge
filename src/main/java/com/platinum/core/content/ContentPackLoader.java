package com.platinum.core.content;

import com.platinum.core.pack.PackVersion;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Stream;

/** Loads optional namespaced content packs with bounded, fail-isolated YAML scanning. */
public final class ContentPackLoader {
    private static final long MAX_MANIFEST_BYTES = 64L * 1024L;
    private static final long MAX_DEFINITION_BYTES = 1024L * 1024L;
    private static final int MAX_PACKS = 100;
    private static final int MAX_DEFINITIONS_PER_PACK = 1_000;
    private static final int MAX_TOTAL_DEFINITIONS = 5_000;

    public record LoadSummary(int packsLoaded, int definitionsLoaded,
                              int rejectedPacks, int rejectedDefinitions) { }

    private ContentPackLoader() { }

    public static LoadSummary loadDirectory(Path packsDirectory, ContentRegistry registry, Logger logger)
            throws IOException {
        if (packsDirectory == null || registry == null || logger == null) {
            throw new IllegalArgumentException("Pack directory, registry and logger are required.");
        }
        Path root = packsDirectory.toAbsolutePath().normalize();
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            return new LoadSummary(0, 0, 0, 0);
        }
        if (Files.isSymbolicLink(root) || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)
                || !isSafeDirectoryPath(root)) {
            throw new IOException("Content-pack root must be a real directory without symbolic links.");
        }

        int packsLoaded = 0;
        int definitionsLoaded = 0;
        int rejectedPacks = 0;
        int rejectedDefinitions = 0;
        int totalExamined = 0;
        Set<String> namespaces = new HashSet<>();
        try (Stream<Path> paths = Files.list(root)) {
            var packDirectories = paths.filter(path -> Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                    .sorted().toList();
            if (packDirectories.size() > MAX_PACKS) {
                logger.warning("[Content Packs] Pack directory limit reached; only the first "
                        + MAX_PACKS + " directories will be inspected.");
            }
            for (Path packDirectory : packDirectories.stream().limit(MAX_PACKS).toList()) {
                try {
                    if (Files.isSymbolicLink(packDirectory) || !isSafeDirectoryPath(packDirectory)) {
                        throw new IOException("Pack directory contains an unsafe path component.");
                    }
                    Path manifestFile = packDirectory.resolve("pack.yml");
                    if (Files.isSymbolicLink(manifestFile)
                            || !Files.isRegularFile(manifestFile, LinkOption.NOFOLLOW_LINKS)
                            || Files.size(manifestFile) > MAX_MANIFEST_BYTES) {
                        throw new IOException("pack.yml is missing, unsafe or larger than 64 KiB.");
                    }
                    ContentPackManifest manifest = parseManifest(manifestFile);
                    if (!packDirectory.getFileName().toString().equals(manifest.id())) {
                        throw new IOException("Pack directory name must match the manifest namespace ID.");
                    }
                    Path contentDirectory = packDirectory.resolve(manifest.contentDirectory()).normalize();
                    if (!packDirectory.equals(contentDirectory.getParent())
                            || Files.isSymbolicLink(contentDirectory)
                            || !Files.isDirectory(contentDirectory, LinkOption.NOFOLLOW_LINKS)
                            || !isSafeDirectoryPath(contentDirectory)) {
                        throw new IOException("Pack content directory is missing or unsafe.");
                    }
                    if (!namespaces.add(manifest.id())) {
                        throw new IOException("Duplicate content-pack namespace: " + manifest.id());
                    }

                    int examined = 0;
                    int loadedForPack = 0;
                    try (Stream<Path> definitions = Files.list(contentDirectory)) {
                        var files = definitions
                                .filter(file -> {
                                    String filename = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                                    return filename.endsWith(".yml") || filename.endsWith(".yaml");
                                })
                                .sorted().toList();
                        for (Path file : files) {
                            examined++;
                            totalExamined++;
                            if (examined > MAX_DEFINITIONS_PER_PACK
                                    || totalExamined > MAX_TOTAL_DEFINITIONS) {
                                logger.warning("[Content Packs] Definition scan limit reached in pack "
                                        + manifest.id() + ".");
                                rejectedDefinitions++;
                                break;
                            }
                            try {
                                if (Files.isSymbolicLink(file)
                                        || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                                        || Files.size(file) > MAX_DEFINITION_BYTES) {
                                    throw new IOException("Definition file is unsafe or exceeds 1 MiB.");
                                }
                                YamlConfiguration yaml = new YamlConfiguration();
                                try {
                                    yaml.load(file.toFile());
                                } catch (InvalidConfigurationException invalidYaml) {
                                    throw new IOException("Invalid YAML.", invalidYaml);
                                }
                                ContentDefinition definition = ContentDefinitionLoader.parse(yaml);
                                if (!manifest.id().equals(definition.id().namespace())) {
                                    throw new IOException("Definition namespace does not match pack ID "
                                            + manifest.id() + ".");
                                }
                                registry.register(definition);
                                loadedForPack++;
                            } catch (Exception invalidDefinition) {
                                rejectedDefinitions++;
                                logger.warning("[Content Packs] Skipped " + manifest.id() + "/"
                                        + file.getFileName() + ": " + safeMessage(invalidDefinition));
                            }
                        }
                    }
                    definitionsLoaded += loadedForPack;
                    packsLoaded++;
                    logger.info("[Content Packs] Loaded " + manifest.id() + " v" + manifest.version()
                            + " (" + loadedForPack + " definition(s)).");
                } catch (Exception invalidPack) {
                    rejectedPacks++;
                    logger.warning("[Content Packs] Rejected " + packDirectory.getFileName()
                            + ": " + safeMessage(invalidPack));
                }
            }
        }
        return new LoadSummary(packsLoaded, definitionsLoaded, rejectedPacks, rejectedDefinitions);
    }

    static ContentPackManifest parseManifest(Path manifestFile) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(manifestFile.toFile());
        } catch (InvalidConfigurationException invalidYaml) {
            throw new IOException("Invalid pack manifest YAML.", invalidYaml);
        }
        String rawVersion = yaml.getString("version", "");
        PackVersion version = parseVersion(rawVersion);
        return new ContentPackManifest(
                yaml.getString("id"),
                yaml.getString("name"),
                yaml.getString("description", ""),
                version,
                yaml.getInt("schema-version", 0),
                yaml.getString("content-directory", "content"));
    }

    private static PackVersion parseVersion(String raw) throws IOException {
        if (raw == null || !raw.matches("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)")) {
            throw new IOException("Pack version must use numeric major.minor.patch format.");
        }
        try {
            String[] parts = raw.split("\\.");
            return new PackVersion(Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (NumberFormatException invalid) {
            throw new IOException("Pack version component is too large.", invalid);
        }
    }

    private static boolean isSafeDirectoryPath(Path directory) {
        Path current = directory.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static String safeMessage(Exception failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) message = failure.getClass().getSimpleName();
        return message.length() > 200 ? message.substring(0, 200) : message;
    }
}
