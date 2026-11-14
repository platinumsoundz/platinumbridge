package com.platinum.core.dungeon;

import org.bukkit.Server;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.WorldCreator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * Paper adapter for approved, immutable dungeon templates.
 *
 * This adapter is deliberately explicit: templates are copied into the server's
 * world container, ownership is stamped before loading, and deletion is allowed
 * only after the marker, lease, Bukkit world and empty-world conditions agree.
 * Call all methods on the server thread.
 */
public final class BukkitDungeonInstanceWorldProvider {
    private static final String MARKER = ".platinum-dungeon-instance.properties";
    private static final long MAX_TEMPLATE_BYTES = 8L * 1024L * 1024L * 1024L;
    private static final int MAX_TEMPLATE_FILES = 100_000;
    private static final Set<String> EXCLUDED_DIRECTORIES =
            Set.of("playerdata", "advancements", "stats");
    private static final Set<String> EXCLUDED_FILES = Set.of("uid.dat", "session.lock");

    private final Server server;
    private final Path templateRoot;
    private final Path worldContainer;
    private final DungeonInstanceLeaseRegistry leases;
    private final Set<String> approvedTemplates;

    public record OrphanInspection(
            DungeonInstanceLeaseRules.Lease lease,
            boolean worldLoaded,
            boolean folderExists,
            boolean ownershipMarkerMatches,
            boolean folderTreeSafe,
            String blocker) {
        public boolean recoverableByQuarantine() {
            return lease != null && lease.state() == DungeonInstanceLeaseRules.State.ORPHANED
                    && !worldLoaded && folderExists && ownershipMarkerMatches && folderTreeSafe
                    && (blocker == null || blocker.isBlank());
        }
    }

    public BukkitDungeonInstanceWorldProvider(Server server, Path pluginDataFolder,
                                               DungeonInstanceLeaseRegistry leases,
                                               Set<String> approvedTemplates) {
        this.server = Objects.requireNonNull(server, "server");
        this.templateRoot = Objects.requireNonNull(pluginDataFolder, "pluginDataFolder")
                .toAbsolutePath().normalize().resolve("dungeons").resolve("templates");
        this.worldContainer = server.getWorldContainer().toPath().toAbsolutePath().normalize();
        this.leases = Objects.requireNonNull(leases, "leases");
        this.approvedTemplates = Set.copyOf(Objects.requireNonNull(approvedTemplates, "approvedTemplates"));
        if (this.approvedTemplates.stream().anyMatch(id -> id == null
                || !id.matches("[a-z0-9][a-z0-9_-]{0,47}"))) {
            throw new IllegalArgumentException("Approved dungeon template IDs are invalid.");
        }
    }

    /**
     * Copies and loads one approved template for an already-persisted ALLOCATED lease.
     * Existing targets are never overwritten or adopted.
     */
    public World createAndLoad(DungeonInstanceLeaseRules.Lease lease, long now) throws IOException {
        requireServerThread();
        Objects.requireNonNull(lease, "lease");
        if (lease.state() != DungeonInstanceLeaseRules.State.ALLOCATED
                || !approvedTemplates.contains(lease.templateId())
                || !lease.worldName().matches("pb-dungeon-[a-f0-9]{32}")) {
            throw new IOException("Dungeon lease is not eligible for world creation.");
        }
        Path template = templateRoot.resolve(lease.templateId()).normalize();
        Path target = worldContainer.resolve(lease.worldName()).normalize();
        if (!template.startsWith(templateRoot) || !target.startsWith(worldContainer)
                || !safeDirectory(template) || Files.exists(target, LinkOption.NOFOLLOW_LINKS)
                || server.getWorld(lease.worldName()) != null) {
            throw new IOException("Dungeon template or target path is unsafe or already exists.");
        }
        validateTemplate(template);
        copyTemplate(template, target);
        boolean marked = false;
        try {
            writeMarker(target, lease);
            marked = true;
            World loaded = server.createWorld(new WorldCreator(lease.worldName())
                    .environment(World.Environment.NORMAL));
            if (loaded == null) throw new IOException("Paper did not load the staged dungeon world.");
            loaded.setGameRule(GameRules.PVP, false);
            if (!leases.markLoaded(lease.leaseId(), now)) {
                server.unloadWorld(loaded, false);
                throw new IOException("Dungeon lease could not transition to LOADED.");
            }
            return loaded;
        } catch (IOException | RuntimeException | LinkageError failure) {
            World partial = server.getWorld(lease.worldName());
            if (partial != null && partial.getPlayers().isEmpty() && partial.getEntities().isEmpty()) {
                server.unloadWorld(partial, false);
            }
            if (marked && server.getWorld(lease.worldName()) == null) {
                try { deleteOwnedFolder(target, lease); }
                catch (IOException cleanupFailure) { failure.addSuppressed(cleanupFailure); }
            }
            if (failure instanceof IOException io) throw io;
            throw new IOException("Dungeon world creation failed safely.", failure);
        }
    }

    /**
     * Releases a world only after the lease enters RELEASING and the world is empty.
     * If any check fails, the folder and lease remain untouched.
     */
    public boolean unloadAndDelete(DungeonInstanceLeaseRules.Lease lease) throws IOException {
        requireServerThread();
        Objects.requireNonNull(lease, "lease");
        if (!registeredLease(lease, DungeonInstanceLeaseRules.State.RELEASING)) return false;
        Path folder = worldContainer.resolve(lease.worldName()).normalize();
        if (!folder.startsWith(worldContainer) || !ownsFolder(folder, lease)) return false;
        World world = server.getWorld(lease.worldName());
        if (world != null) {
            if (!world.getPlayers().isEmpty() || !world.getEntities().isEmpty()) return false;
            if (!server.unloadWorld(world, false)) return false;
        }
        if (server.getWorld(lease.worldName()) != null) return false;
        deleteOwnedFolder(folder, lease);
        return leases.confirmReleased(lease.leaseId(), 0, 0, false);
    }

    public boolean markInUse(String leaseId, long now) throws IOException {
        requireServerThread();
        return leases.markInUse(leaseId, now);
    }

    public World worldFor(DungeonInstanceLeaseRules.Lease lease) {
        requireServerThread();
        if (!registeredLease(lease, DungeonInstanceLeaseRules.State.LOADED)
                && !registeredLease(lease, DungeonInstanceLeaseRules.State.IN_USE)) return null;
        return server.getWorld(lease.worldName());
    }

    public boolean release(DungeonInstanceLeaseRules.Lease lease) throws IOException {
        requireServerThread();
        if (lease == null) return false;
        if (lease.state() != DungeonInstanceLeaseRules.State.RELEASING
                && !leases.beginRelease(lease.leaseId())) return false;
        var releasing = leases.snapshots().stream()
                .filter(item -> item.leaseId().equals(lease.leaseId())).findFirst().orElse(null);
        if (releasing == null) return false;
        Path folder = worldContainer.resolve(releasing.worldName()).normalize();
        if (!folder.startsWith(worldContainer)) return false;
        if (server.getWorld(releasing.worldName()) == null
                && !Files.exists(folder, LinkOption.NOFOLLOW_LINKS)) {
            return leases.confirmReleased(releasing.leaseId(), 0, 0, false);
        }
        return unloadAndDelete(releasing);
    }

    /** A restart orphan is only cleared automatically when its world folder is absent. */
    public boolean reconcileAbsent(DungeonInstanceLeaseRules.Lease lease) throws IOException {
        requireServerThread();
        if (!registeredLease(lease, DungeonInstanceLeaseRules.State.ORPHANED)) return false;
        Path folder = worldContainer.resolve(lease.worldName()).normalize();
        if (!folder.startsWith(worldContainer)) return false;
        return leases.reconcileOrphanAbsent(lease.leaseId(),
                server.getWorld(lease.worldName()) != null,
                server.getWorld(lease.worldName()) == null ? 0 : server.getWorld(lease.worldName()).getPlayers().size(),
                server.getWorld(lease.worldName()) == null ? 0 : server.getWorld(lease.worldName()).getEntities().size(),
                Files.exists(folder, LinkOption.NOFOLLOW_LINKS));
    }

    /**
     * Read-only inspection of a restart orphan. No world is loaded, deleted,
     * renamed or adopted by this operation.
     */
    public OrphanInspection inspectOrphan(DungeonInstanceLeaseRules.Lease lease) {
        requireServerThread();
        if (lease == null || lease.state() != DungeonInstanceLeaseRules.State.ORPHANED) {
            return new OrphanInspection(lease, false, false, false, false, "Lease is not an ORPHANED restart record.");
        }
        Path folder = worldContainer.resolve(lease.worldName()).normalize();
        if (!folder.startsWith(worldContainer)) {
            return new OrphanInspection(lease, false, false, false, false, "World path escapes the configured world container.");
        }
        World loaded = server.getWorld(lease.worldName());
        boolean exists = Files.exists(folder, LinkOption.NOFOLLOW_LINKS);
        if (loaded != null) {
            return new OrphanInspection(lease, true, exists, false, false,
                    "A Bukkit world with this name is loaded; quarantine is refused.");
        }
        if (!exists) {
            return new OrphanInspection(lease, false, false, false, false,
                    "World folder is already absent; use absent-orphan reconciliation.");
        }
        try {
            boolean markerMatches = ownsFolder(folder, lease);
            if (!markerMatches) {
                return new OrphanInspection(lease, false, true, false, false,
                        "Ownership marker does not match this lease; folder is untouched.");
            }
            validateRecoveryTree(folder);
            return new OrphanInspection(lease, false, true, true, true, "");
        } catch (IOException | RuntimeException unsafe) {
            return new OrphanInspection(lease, false, true, true, false,
                    "Folder contains unsafe or unsupported filesystem entries: " + unsafe.getMessage());
        }
    }

    /**
     * Owner/staff-confirmed recovery: move a matching, unloaded ORPHANED world
     * into plugin-data quarantine using an atomic same-filesystem rename.
     * The world is preserved; this method never recursively deletes it.
     */
    public Path quarantineOrphan(DungeonInstanceLeaseRules.Lease lease, String reviewedBy, long reviewedAt)
            throws IOException {
        requireServerThread();
        if (reviewedBy == null || reviewedBy.isBlank() || reviewedBy.length() > 128 || reviewedAt < 0L) {
            throw new IOException("A valid staff reviewer and review timestamp are required.");
        }
        OrphanInspection inspection = inspectOrphan(lease);
        if (!inspection.recoverableByQuarantine()) {
            throw new IOException(inspection.blocker().isBlank()
                    ? "Dungeon orphan is not eligible for quarantine." : inspection.blocker());
        }
        Path source = worldContainer.resolve(lease.worldName()).normalize();
        Path recoveryRoot = templateRoot.getParent().resolve("recovery").normalize();
        if (!recoveryRoot.startsWith(templateRoot.getParent())) {
            throw new IOException("Dungeon recovery path is unsafe.");
        }
        Files.createDirectories(recoveryRoot);
        if (!safeDirectory(recoveryRoot)) throw new IOException("Dungeon recovery directory contains a symlink or unsafe path.");
        Path destination = recoveryRoot.resolve(lease.leaseId() + "-" + lease.worldName()).normalize();
        if (!destination.startsWith(recoveryRoot) || Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Dungeon recovery destination already exists or is unsafe.");
        }

        Properties review = new Properties();
        review.setProperty("schema", "1");
        review.setProperty("action", "quarantined-not-deleted");
        review.setProperty("lease-id", lease.leaseId());
        review.setProperty("run-id", lease.runId());
        review.setProperty("world-name", lease.worldName());
        review.setProperty("reviewed-by", reviewedBy);
        review.setProperty("reviewed-at", Long.toString(reviewedAt));
        Path reviewFile = source.resolve(".platinum-dungeon-recovery-review.properties");
        if (Files.exists(reviewFile, LinkOption.NOFOLLOW_LINKS)) {
            if (!safeRegularFile(reviewFile) || Files.size(reviewFile) > 8_192L) {
                throw new IOException("Existing recovery review record is unsafe.");
            }
            Properties existingReview = new Properties();
            try (var input = Files.newInputStream(reviewFile)) { existingReview.load(input); }
            if (!lease.leaseId().equals(existingReview.getProperty("lease-id"))
                    || !"quarantined-not-deleted".equals(existingReview.getProperty("action"))) {
                throw new IOException("Existing recovery review record belongs to a different action.");
            }
        } else {
            try (var output = Files.newOutputStream(reviewFile,
                    java.nio.file.StandardOpenOption.CREATE_NEW, java.nio.file.StandardOpenOption.WRITE)) {
                review.store(output, "PlatinumBridge staff-reviewed dungeon recovery; world data retained");
            }
        }

        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException moveFailure) {
            // Keep the original world folder intact if atomic same-filesystem rename is unavailable.
            throw new IOException("Atomic quarantine move failed; original dungeon world remains in place.", moveFailure);
        }
        try {
            if (!leases.reconcileOrphanAbsent(lease.leaseId(), false, 0, 0, false)) {
                throw new IOException("World was quarantined, but its orphan lease could not be reconciled.");
            }
        } catch (IOException reconcileFailure) {
            throw new IOException("World data is preserved in quarantine at " + destination
                    + "; the orphan lease remains for manual reconciliation.", reconcileFailure);
        }
        return destination;
    }

    private static void validateRecoveryTree(Path root) throws IOException {
        final long[] bytes = {0L};
        final int[] files = {0};
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(dir) || !attrs.isDirectory()) {
                    throw new IOException("Symbolic link or non-directory entry found.");
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(file) || !attrs.isRegularFile()) {
                    throw new IOException("Symbolic link or special file found.");
                }
                files[0]++;
                bytes[0] = Math.addExact(bytes[0], attrs.size());
                if (files[0] > MAX_TEMPLATE_FILES || bytes[0] > MAX_TEMPLATE_BYTES) {
                    throw new IOException("World folder exceeds bounded quarantine inspection limits.");
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void validateTemplate(Path template) throws IOException {
        if (!Files.isRegularFile(template.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(template.resolve("region"), LinkOption.NOFOLLOW_LINKS)
                || Files.isSymbolicLink(template.resolve("level.dat"))
                || Files.isSymbolicLink(template.resolve("region"))) {
            throw new IOException("Approved dungeon template is not a complete Java world folder.");
        }
        scanTree(template, false, null);
    }

    private void copyTemplate(Path source, Path target) throws IOException {
        Files.createDirectory(target);
        scanTree(source, true, target);
    }

    private void scanTree(Path root, boolean copy, Path target) throws IOException {
        final long[] bytes = {0L};
        final int[] files = {0};
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(dir) || !attrs.isDirectory()) {
                    throw new IOException("Dungeon template contains an unsafe directory.");
                }
                if (!dir.equals(root)) {
                    String name = dir.getFileName().toString();
                    if (EXCLUDED_DIRECTORIES.contains(name)) return FileVisitResult.SKIP_SUBTREE;
                    if (copy) Files.createDirectory(target.resolve(root.relativize(dir)));
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(file) || !attrs.isRegularFile()) {
                    throw new IOException("Dungeon template contains a link or special file.");
                }
                String name = file.getFileName().toString();
                if (EXCLUDED_FILES.contains(name)) return FileVisitResult.CONTINUE;
                files[0]++;
                bytes[0] = Math.addExact(bytes[0], attrs.size());
                if (files[0] > MAX_TEMPLATE_FILES || bytes[0] > MAX_TEMPLATE_BYTES) {
                    throw new IOException("Dungeon template exceeds the safe copy limits.");
                }
                if (copy) {
                    Path destination = target.resolve(root.relativize(file));
                    Files.copy(file, destination);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void writeMarker(Path folder, DungeonInstanceLeaseRules.Lease lease) throws IOException {
        Properties marker = new Properties();
        marker.setProperty("schema", "1");
        marker.setProperty("lease-id", lease.leaseId());
        marker.setProperty("run-id", lease.runId());
        marker.setProperty("template-id", lease.templateId());
        marker.setProperty("world-name", lease.worldName());
        marker.setProperty("marker-id", UUID.randomUUID().toString());
        Path markerPath = folder.resolve(MARKER);
        try (var output = Files.newOutputStream(markerPath,
                java.nio.file.StandardOpenOption.CREATE_NEW, java.nio.file.StandardOpenOption.WRITE)) {
            marker.store(output, "PlatinumBridge managed dungeon world; do not edit");
        }
    }

    private static boolean ownsFolder(Path folder, DungeonInstanceLeaseRules.Lease lease) throws IOException {
        if (!safeDirectory(folder)) return false;
        Path markerPath = folder.resolve(MARKER);
        if (Files.isSymbolicLink(markerPath)
                || !Files.isRegularFile(markerPath, LinkOption.NOFOLLOW_LINKS)
                || Files.size(markerPath) > 8_192L) return false;
        Properties marker = new Properties();
        try (var input = Files.newInputStream(markerPath)) { marker.load(input); }
        return "1".equals(marker.getProperty("schema"))
                && lease.leaseId().equals(marker.getProperty("lease-id"))
                && lease.runId().equals(marker.getProperty("run-id"))
                && lease.templateId().equals(marker.getProperty("template-id"))
                && lease.worldName().equals(marker.getProperty("world-name"));
    }

    private static void deleteOwnedFolder(Path folder, DungeonInstanceLeaseRules.Lease lease) throws IOException {
        if (!ownsFolder(folder, lease)) throw new IOException("Dungeon folder ownership marker did not match the lease.");
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(dir) || !attrs.isDirectory()) {
                    throw new IOException("Refusing to delete an unsafe dungeon directory.");
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if (Files.isSymbolicLink(file) || !attrs.isRegularFile()) {
                    throw new IOException("Refusing to delete an unsafe dungeon file.");
                }
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException failure) throws IOException {
                if (failure != null) throw failure;
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static boolean safeRegularFile(Path file) {
        return file != null && !Files.isSymbolicLink(file)
                && Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS);
    }

    private static boolean safeDirectory(Path directory) {
        if (directory == null || Files.isSymbolicLink(directory)
                || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) return false;
        Path current = directory;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            current = current.getParent();
        }
        return true;
    }

    private boolean registeredLease(DungeonInstanceLeaseRules.Lease lease,
                                    DungeonInstanceLeaseRules.State expected) {
        return lease != null && lease.state() == expected
                && leases.snapshots().stream().anyMatch(lease::equals);
    }

    private void requireServerThread() {
        if (!server.isPrimaryThread()) {
            throw new IllegalStateException("Dungeon world operations must run on the Paper server thread.");
        }
    }
}
