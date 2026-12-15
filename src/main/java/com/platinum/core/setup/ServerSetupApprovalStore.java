package com.platinum.core.setup;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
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
        if (Files.isSymbolicLink(file)) {
            throw new IOException("Approval store must not be a symbolic link");
        }
        if (!Files.exists(file)) {
            return new ServerSetupApprovalSet(List.of());
        }
        long size = Files.size(file);
        if (size <= 0 || size > MAX_FILE_BYTES) {
            throw new IOException("Approval store size is invalid");
        }

        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {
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
        Files.createDirectories(parent);
        if (Files.isSymbolicLink(file)) {
            throw new IOException("Approval store must not be a symbolic link");
        }

        Path temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
        boolean moved = false;
        try {
            try (FileOutputStream stream = new FileOutputStream(temporary.toFile());
                 DataOutputStream output = new DataOutputStream(new BufferedOutputStream(stream))) {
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
                stream.getFD().sync();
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

    public Path file() {
        return file;
    }
}
