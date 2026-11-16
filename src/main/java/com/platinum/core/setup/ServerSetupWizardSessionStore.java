package com.platinum.core.setup;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Durable, single-owner setup draft store shared by console and in-game entry
 * points. Malformed, linked or unsupported files fail closed; they are never
 * silently replaced with an empty draft.
 */
public final class ServerSetupWizardSessionStore {
    private static final int FILE_MAGIC = 0x50425753; // PBWS
    private static final int FILE_VERSION = 1;
    private static final long MAX_FILE_BYTES = 16_384L;
    private static final int MAX_ANSWERS = ServerSetupQuestionnaire.questions().size();

    private final Path file;
    private final TestModeStorageScope storageScope;

    /** Compatibility constructor for the historical LIVE setup-draft path. */
    public ServerSetupWizardSessionStore(Path file) {
        this(file, TestModeStorageScope.live(), true);
    }

    /** Resolves the same shared console/in-game draft inside the captured scope. */
    public ServerSetupWizardSessionStore(Path pluginDataFolder, TestModeStorageScope storageScope) {
        this(pluginDataFolder, storageScope, false);
    }

    private ServerSetupWizardSessionStore(Path path, TestModeStorageScope storageScope,
                                          boolean alreadyResolved) {
        this.storageScope = Objects.requireNonNull(storageScope, "storageScope");
        Path selected = Objects.requireNonNull(path, "path");
        this.file = (alreadyResolved ? selected
                : TestModeStoragePaths.resolve(selected, storageScope, "setup-wizard.session"))
                .toAbsolutePath().normalize();
        if (this.file.getFileName() == null || this.file.getParent() == null) {
            throw new IllegalArgumentException("Setup wizard store must be a file inside a directory");
        }
    }

    public synchronized Optional<ServerSetupWizardSession> load() throws IOException {
        if (!isSafeDirectory(file.getParent())) {
            throw new IOException("Setup wizard store parent path is unsafe");
        }
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return Optional.empty();
        if (Files.isSymbolicLink(file)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Setup wizard store must be a safe regular file");
        }
        long size = Files.size(file);
        if (size <= 0 || size > MAX_FILE_BYTES) {
            throw new IOException("Setup wizard store size is invalid");
        }

        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)))) {
            if (input.readInt() != FILE_MAGIC) throw new IOException("Setup wizard store header is invalid");
            if (input.readInt() != FILE_VERSION) throw new IOException("Setup wizard store version is unsupported");

            UUID ownerId = UUID.fromString(input.readUTF());
            String profileValue = input.readUTF();
            String spawnValue = input.readUTF();
            String respawnValue = input.readUTF();
            ServerSetupWizardSession.Step step = ServerSetupWizardSession.Step.valueOf(input.readUTF());
            long createdAt = input.readLong();
            long updatedAt = input.readLong();
            int answerCount = input.readInt();
            if (answerCount < 0 || answerCount > MAX_ANSWERS) {
                throw new IOException("Setup wizard answer count is invalid");
            }

            Map<String, String> answers = new LinkedHashMap<>();
            try {
                for (int i = 0; i < answerCount; i++) {
                    String question = input.readUTF();
                    String answer = input.readUTF();
                    if (answers.put(question, answer) != null) {
                        throw new IOException("Setup wizard contains duplicate question answers");
                    }
                }
                if (input.read() != -1) throw new IOException("Setup wizard store contains trailing data");

                ServerSetupWizardSession session = new ServerSetupWizardSession(
                        ownerId,
                        profileValue.isEmpty() ? null : ServerSetupProfile.valueOf(profileValue),
                        spawnValue.isEmpty() ? null : com.platinum.core.spawn.SpawnMode.valueOf(spawnValue),
                        respawnValue.isEmpty() ? null : com.platinum.core.spawn.SpawnRespawnMode.valueOf(respawnValue),
                        step, createdAt, updatedAt, answers);
                return Optional.of(session);
            } catch (IllegalArgumentException | EOFException malformed) {
                throw new IOException("Setup wizard store contains an invalid session", malformed);
            }
        } catch (IllegalArgumentException malformedHeader) {
            throw new IOException("Setup wizard store contains an invalid header or enum value", malformedHeader);
        }
    }

    public synchronized void save(ServerSetupWizardSession session) throws IOException {
        Objects.requireNonNull(session, "session");
        Path parent = file.getParent();
        if (!isSafeDirectory(parent)) throw new IOException("Setup wizard store parent path is unsafe");
        Files.createDirectories(parent);
        if (!isSafeDirectory(parent)
                || (Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && (Files.isSymbolicLink(file)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)))) {
            throw new IOException("Setup wizard store path became unsafe");
        }

        Path temporary = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
        boolean moved = false;
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE,
                         StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS);
                 DataOutputStream output = new DataOutputStream(
                         new BufferedOutputStream(Channels.newOutputStream(channel)))) {
                output.writeInt(FILE_MAGIC);
                output.writeInt(FILE_VERSION);
                output.writeUTF(session.ownerId().toString());
                output.writeUTF(session.profile() == null ? "" : session.profile().name());
                output.writeUTF(session.spawnMode() == null ? "" : session.spawnMode().name());
                output.writeUTF(session.respawnMode() == null ? "" : session.respawnMode().name());
                output.writeUTF(session.step().name());
                output.writeLong(session.createdAtEpochMillis());
                output.writeLong(session.updatedAtEpochMillis());
                Map<String, String> answers = ServerSetupQuestionnaire.validateAnswers(session.answers());
                if (answers.size() > MAX_ANSWERS) throw new IOException("Setup wizard answer limit exceeded");
                output.writeInt(answers.size());
                for (Map.Entry<String, String> answer : answers.entrySet()) {
                    output.writeUTF(answer.getKey());
                    output.writeUTF(answer.getValue());
                }
                output.flush();
                channel.force(true);
            }
            if (Files.size(temporary) > MAX_FILE_BYTES) throw new IOException("Setup wizard store size limit exceeded");
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic setup wizard store replacement is not supported", unsupported);
            }
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporary);
        }
    }

    public synchronized void clear() throws IOException {
        if (!isSafeDirectory(file.getParent())) throw new IOException("Setup wizard store parent path is unsafe");
        if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)
                && (Files.isSymbolicLink(file)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))) {
            throw new IOException("Setup wizard store must be a safe regular file");
        }
        Files.deleteIfExists(file);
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

    public Path file() { return file; }

    public TestModeStorageScope storageScope() { return storageScope; }
}
