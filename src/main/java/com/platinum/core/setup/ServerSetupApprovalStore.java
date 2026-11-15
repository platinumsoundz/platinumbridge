package com.platinum.core.setup;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Small local approval store. Writes use a same-directory temporary file and
 * atomic replacement; malformed or unsupported files fail closed.
 *
 * The store assumes the server's plugin data directory is trusted. It is not
 * encrypted and does not protect against an administrator who can edit files.
 */
public final class ServerSetupApprovalStore {
    private static final int FILE_MAGIC = 0x50425341; // PBSA
    private static final int FILE_VERSION = 1;
    public static final int MAX_APPROVALS = 4096;
    private static final long MAX_FILE_BYTES = 1_048_576L;

    private final Path file;

    public ServerSetupApprovalStore(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        if (this.file.getFileName() == null || this.file.getParent() == null) {
            throw new IllegalArgumentException("Approval store must be a file inside a directory");
        }
    }

    public synchronized ServerSetupApprovalSet load() throws IOException {
        if (!isSafeDirectory(file.getParent())) {
            throw new IOException("Approval store parent path is unsafe");
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            return new ServerSetupApprovalSet(List.of());
        }
        if (Files.isSymbolicLink(file)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Approval store must be a safe regular file");
        }
        long size = Files.size(file);
        if (size <= 0 || size > MAX_FILE_BYTES) {
            throw new IOException("Approval store size is invalid");
        }

        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)))) {
            if (input.readInt() != FILE_MAGIC) {
                throw new IOException("Approval store header is invalid");
            }
            if (input.readInt() != FILE_VERSION) {
                throw new IOException("Approval store version is unsupported");
            }
            int count = input.readInt();
            if (count < 0 || count > MAX_APPROVALS) {
                throw new IOException("Approval store entry count is invalid");
            }

            List<ServerSetupApproval> approvals = new ArrayList<>(count);
            try {
                for (int i = 0; i < count; i++) {
                    approvals.add(new ServerSetupApproval(
                            input.readUTF(), input.readUTF(), input.readUTF(),
                            input.readUTF(), input.readLong()));
                }
            } catch (IllegalArgumentException | EOFException malformed) {
                throw new IOException("Approval store contains an invalid record", malformed);
            }
            if (input.read() != -1) {
                throw new IOException("Approval store contains unexpected trailing data");
            }
            try {
                return new ServerSetupApprovalSet(approvals);
            } catch (IllegalArgumentException malformed) {
                throw new IOException("Approval store contains duplicate records", malformed);
            }
        }
    }

    public synchronized void save(ServerSetupApprovalSet approvalSet) throws IOException {
        Objects.requireNonNull(approvalSet, "approvalSet");
        List<ServerSetupApproval> approvals = approvalSet.approvals();
        if (approvals.size() > MAX_APPROVALS) {
            throw new IOException("Approval store entry limit exceeded");
        }

        Path parent = file.getParent();
        if (!isSafeDirectory(parent)) {
            throw new IOException("Approval store parent path is unsafe");
        }
        Files.createDirectories(parent);
        if (!isSafeDirectory(parent)
                || (Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && (Files.isSymbolicLink(file)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)))) {
            throw new IOException("Approval store path became unsafe");
        }

        Path temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
        boolean moved = false;
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE,
                         StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS);
                 DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Channels.newOutputStream(channel)))) {
                output.writeInt(FILE_MAGIC);
                output.writeInt(FILE_VERSION);
                output.writeInt(approvals.size());
                for (ServerSetupApproval approval : approvals) {
                    output.writeUTF(approval.settingPath());
                    output.writeUTF(approval.planFingerprint());
                    output.writeUTF(approval.snapshotFingerprint());
                    output.writeUTF(approval.ownerId());
                    output.writeLong(approval.approvedAtEpochMillis());
                }
                output.flush();
                channel.force(true);
            }
            if (Files.size(temporary) > MAX_FILE_BYTES) {
                throw new IOException("Approval store size limit exceeded");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic approval-store replacement is not supported", unsupported);
            }
            moved = true;
        } finally {
            if (!moved) {
                Files.deleteIfExists(temporary);
            }
        }
    }

    private static boolean isSafeDirectory(Path directory) {
        if (directory == null) return false;
        Path current = directory.toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    public Path file() {
        return file;
    }
}
