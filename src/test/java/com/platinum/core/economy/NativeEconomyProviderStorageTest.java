package com.platinum.core.economy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import com.platinum.test.MockBukkitExtension;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockBukkitExtension.class)
class NativeEconomyProviderStorageTest {

    private JavaPlugin plugin;

    @BeforeEach
    void setUp() {
        plugin = MockBukkit.createMockPlugin();
    }

    @TempDir
    Path temporaryDirectory;

    @Test
    void acceptsSmallRegularSnapshotFiles() throws Exception {
        Path snapshot = temporaryDirectory.resolve("balances.yml");
        Files.writeString(snapshot, "balances: {}\n");

        assertDoesNotThrow(() -> NativeEconomyProvider.validateSnapshotFile(snapshot));
    }

    @Test
    void rejectsSnapshotsAboveTheConfiguredSizeLimit() throws Exception {
        Path snapshot = temporaryDirectory.resolve("balances.yml");
        try (FileChannel channel = FileChannel.open(snapshot,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            channel.position(NativeEconomyProvider.MAX_SNAPSHOT_BYTES);
            channel.write(ByteBuffer.wrap(new byte[] { 0 }));
        }

        assertThrows(IOException.class, () -> NativeEconomyProvider.validateSnapshotFile(snapshot));
    }

    @Test
    void rejectsSymbolicLinkSnapshotPaths() throws Exception {
        Path outside = temporaryDirectory.resolve("outside.yml");
        Path linked = temporaryDirectory.resolve("balances.yml");
        Files.writeString(outside, "balances: {}\n");
        try {
            Files.createSymbolicLink(linked, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> NativeEconomyProvider.validateSnapshotFile(linked));
    }

    @Test
    void replaysJournalEntriesMissingFromSnapshotAndPersistsRecoveredBalance() throws Exception {
        Path directory = temporaryDirectory.resolve("replay");
        Files.createDirectories(directory);
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000021");
        EconomyJournal journal = new EconomyJournal(directory.resolve("transactions.log"));
        journal.append(new EconomyJournal.Entry("replay-deposit", account,
                new BigDecimal("5.00"), true, BigDecimal.ZERO.setScale(2), new BigDecimal("5.00")));

        NativeEconomyProvider provider = new NativeEconomyProvider(plugin, directory);

        assertEquals(new BigDecimal("5.00"), provider.balance(account));
        assertTrue(provider.hasProcessedTransaction("replay-deposit"));
        assertTrue(Files.isRegularFile(directory.resolve("balances.yml")));
    }

    @Test
    void rejectsSnapshotWhoseBalanceConflictsWithAlreadyRecordedJournalTransaction() throws Exception {
        Path directory = temporaryDirectory.resolve("balance-conflict");
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000022");
        NativeEconomyProvider initial = new NativeEconomyProvider(plugin, directory);
        assertEquals(EconomyTransactionOutcome.Status.APPLIED,
                initial.transact(account, new BigDecimal("5.00"), "conflict-deposit", true).status());

        Path snapshotPath = directory.resolve("balances.yml");
        YamlConfiguration snapshot = new YamlConfiguration();
        snapshot.load(snapshotPath.toFile());
        snapshot.set("balances." + account, "4.00");
        snapshot.save(snapshotPath.toFile());

        assertThrows(IOException.class, () -> new NativeEconomyProvider(plugin, directory));
    }

    @Test
    void restoresVerifiedBackupThenReplaysJournalTail() throws Exception {
        Path directory = temporaryDirectory.resolve("backup-recovery");
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000023");
        NativeEconomyProvider initial = new NativeEconomyProvider(plugin, directory);
        assertEquals(EconomyTransactionOutcome.Status.APPLIED,
                initial.transact(account, new BigDecimal("5.00"), "backup-first", true).status());
        assertEquals(EconomyTransactionOutcome.Status.APPLIED,
                initial.transact(account, new BigDecimal("7.00"), "backup-second", true).status());

        Path primary = directory.resolve("balances.yml");
        assertTrue(Files.isRegularFile(directory.resolve("balances.yml.bak")));
        Files.writeString(primary, "balances: [invalid-yaml");

        NativeEconomyProvider recovered = new NativeEconomyProvider(plugin, directory);

        assertEquals(new BigDecimal("12.00"), recovered.balance(account));
        try (var files = Files.list(directory)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString()
                    .startsWith("balances.yml.corrupt-")));
        }
        assertTrue(recovered.hasProcessedTransaction("backup-first"));
        assertTrue(recovered.hasProcessedTransaction("backup-second"));
        assertTrue(Files.isRegularFile(primary));
    }


    @Test
    void concurrentDepositsAreSerializedIntoAConsistentJournalAndSnapshot() throws Exception {
        Path directory = temporaryDirectory.resolve("concurrent-transactions");
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000024");
        NativeEconomyProvider provider = new NativeEconomyProvider(plugin, directory);
        int transactionCount = 16;
        ExecutorService executor = Executors.newFixedThreadPool(transactionCount);
        CountDownLatch ready = new CountDownLatch(transactionCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<EconomyTransactionOutcome>> results = new java.util.ArrayList<>();

        try {
            for (int i = 0; i < transactionCount; i++) {
                String transactionId = "parallel-deposit-" + i;
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return provider.transact(account, new BigDecimal("1.00"), transactionId, true);
                }));
            }
            ready.await();
            start.countDown();
            for (Future<EconomyTransactionOutcome> result : results) {
                assertEquals(EconomyTransactionOutcome.Status.APPLIED, result.get().status());
            }
        } finally {
            executor.shutdownNow();
        }

        assertEquals(new BigDecimal("16.00"), provider.balance(account));
        assertEquals(16, provider.journalSummary().transactionCount());
        NativeEconomyProvider recovered = new NativeEconomyProvider(plugin, directory);
        assertEquals(new BigDecimal("16.00"), recovered.balance(account));
        assertEquals(16, recovered.journalSummary().transactionCount());
    }


    @Test
    void rejectsSymlinkedStorageAncestorBeforeCreatingEconomyDirectory() throws Exception {
        Path realData = temporaryDirectory.resolve("real-data");
        Files.createDirectory(realData);
        Path linkedData = temporaryDirectory.resolve("linked-data");
        try {
            Files.createSymbolicLink(linkedData, realData.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        Path requestedDirectory = linkedData.resolve("economy");
        assertThrows(IOException.class, () -> new NativeEconomyProvider(plugin, requestedDirectory));
        assertFalse(Files.exists(realData.resolve("economy"), java.nio.file.LinkOption.NOFOLLOW_LINKS));
    }


    @Test
    void leavesCorruptPrimaryUntouchedWhenNoVerifiedBackupExists() throws Exception {
        Path directory = temporaryDirectory.resolve("no-valid-backup");
        Files.createDirectories(directory);
        Path primary = directory.resolve("balances.yml");
        String original = "balances: [corrupt-primary";
        Files.writeString(primary, original);

        assertThrows(IOException.class, () -> new NativeEconomyProvider(plugin, directory));
        assertEquals(original, Files.readString(primary));
        try (var files = Files.list(directory)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().contains(".corrupt-")));
        }
    }

    @Test
    void leavesBothSnapshotsUntouchedWhenPrimaryAndBackupAreInvalid() throws Exception {
        Path directory = temporaryDirectory.resolve("both-invalid");
        Files.createDirectories(directory);
        Path primary = directory.resolve("balances.yml");
        Path backup = directory.resolve("balances.yml.bak");
        String primaryBytes = "balances: [corrupt-primary";
        String backupBytes = "balances: [corrupt-backup";
        Files.writeString(primary, primaryBytes);
        Files.writeString(backup, backupBytes);

        assertThrows(IOException.class, () -> new NativeEconomyProvider(plugin, directory));
        assertEquals(primaryBytes, Files.readString(primary));
        assertEquals(backupBytes, Files.readString(backup));
        try (var files = Files.list(directory)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().contains(".corrupt-")));
        }
    }


    @Test
    void rejectsUnsafeBackupTemporaryPathBeforeArchivingCorruptPrimary() throws Exception {
        Path directory = temporaryDirectory.resolve("unsafe-backup-temp");
        Files.createDirectories(directory);
        Path primary = directory.resolve("balances.yml");
        Path backup = directory.resolve("balances.yml.bak");
        Path backupTemporary = directory.resolve("balances.yml.bak.tmp");
        Path outside = directory.resolve("outside-target");
        String primaryBytes = "balances: [corrupt-primary";
        Files.writeString(primary, primaryBytes);
        Files.writeString(backup, "balances: {}\n");
        Files.writeString(outside, "external target remains untouched");
        try {
            Files.createSymbolicLink(backupTemporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class, () -> new NativeEconomyProvider(plugin, directory));
        assertEquals(primaryBytes, Files.readString(primary));
        assertEquals("external target remains untouched", Files.readString(outside));
        try (var files = Files.list(directory)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().contains(".corrupt-")));
        }
    }


    @Test
    void journalAppendFailureLeavesBalancesAndExternalSymlinkTargetUntouched() throws Exception {
        Path directory = temporaryDirectory.resolve("journal-append-failure");
        NativeEconomyProvider provider = new NativeEconomyProvider(plugin, directory);
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000031");
        Path outside = directory.resolve("outside.log");
        Path journal = directory.resolve("transactions.log");
        Files.writeString(outside, "external journal target");
        try {
            Files.createSymbolicLink(journal, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        assertThrows(IllegalStateException.class,
                () -> provider.transact(account, new BigDecimal("9.00"), "append-failure", true));
        assertEquals(new BigDecimal("0.00"), provider.balance(account));
        assertFalse(provider.hasProcessedTransaction("append-failure"));
        assertEquals("external journal target", Files.readString(outside));
    }

    @Test
    void journalCommitSurvivesSnapshotFailureAndReconcilesAfterUnsafeTempIsRemoved() throws Exception {
        Path directory = temporaryDirectory.resolve("snapshot-failure");
        NativeEconomyProvider provider = new NativeEconomyProvider(plugin, directory);
        UUID account = UUID.fromString("00000000-0000-0000-0000-000000000032");
        Path outside = directory.resolve("outside.tmp");
        Path temporary = directory.resolve("balances.yml.tmp");
        Files.writeString(outside, "external snapshot target");
        try {
            Files.createSymbolicLink(temporary, outside.getFileName());
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        EconomyTransactionOutcome outcome = provider.transact(
                account, new BigDecimal("7.00"), "snapshot-failure", true);
        assertEquals(EconomyTransactionOutcome.Status.APPLIED, outcome.status());
        assertEquals(new BigDecimal("7.00"), provider.balance(account));
        assertTrue(provider.hasProcessedTransaction("snapshot-failure"));
        assertEquals("external snapshot target", Files.readString(outside));
        assertFalse(Files.exists(directory.resolve("balances.yml")));

        Files.delete(temporary);
        NativeEconomyProvider recovered = new NativeEconomyProvider(plugin, directory);
        assertEquals(new BigDecimal("7.00"), recovered.balance(account));
        assertTrue(recovered.hasProcessedTransaction("snapshot-failure"));
        assertTrue(Files.isRegularFile(directory.resolve("balances.yml")));
    }




    @Test
    void rejectsMalformedUtf8SnapshotAndPreservesOriginalBytes() throws Exception {
        Path directory = temporaryDirectory.resolve("malformed-utf8");
        Files.createDirectories(directory);
        Path primary = directory.resolve("balances.yml");
        byte[] malformed = new byte[] {
                'b', 'a', 'l', 'a', 'n', 'c', 'e', 's', ':', ' ', '{', '}', (byte) 0x0A, (byte) 0xC3
        };
        Files.write(primary, malformed);

        assertThrows(IOException.class, () -> new NativeEconomyProvider(plugin, directory));
        assertTrue(java.util.Arrays.equals(malformed, Files.readAllBytes(primary)));
    }

    @Test
    void rejectsHardLinkedEconomyStoragePathsBeforeAnyWriteCanTruncateThem() throws Exception {
        Path primary = temporaryDirectory.resolve("balances.yml");
        Path temporary = temporaryDirectory.resolve("balances.yml.tmp");
        byte[] original = "balances: {}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(primary, original);
        try {
            Files.createLink(temporary, primary);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            Assumptions.assumeTrue(false, "Hard links are not supported in this test environment.");
            return;
        }

        assertThrows(IOException.class,
                () -> NativeEconomyProvider.requireDistinctStorageFiles(primary, temporary));
        assertTrue(java.util.Arrays.equals(original, Files.readAllBytes(primary)));
        assertTrue(java.util.Arrays.equals(original, Files.readAllBytes(temporary)));
    }



    @Test
    void atomicTransferReceiptAndAllAccountBalancesSurviveRestart() throws Exception {
        Path directory = temporaryDirectory.resolve("atomic-transfer-restart");
        UUID sender = UUID.fromString("00000000-0000-0000-0000-000000000041");
        UUID recipient = UUID.fromString("00000000-0000-0000-0000-000000000042");
        UUID treasury = UUID.fromString("00000000-0000-0000-0000-000000000043");
        NativeEconomyProvider provider = new NativeEconomyProvider(plugin, directory);
        assertTrue(provider.supportsAtomicTransfers());
        assertTrue(provider.supportsDurableTransferReceipts());
        assertEquals(EconomyTransactionOutcome.Status.APPLIED,
                provider.transact(sender, new BigDecimal("30.00"), "transfer-fund", true).status());

        EconomyTransferOutcome applied = provider.transfer(sender, recipient,
                new BigDecimal("12.00"), new BigDecimal("2.00"), treasury, "atomic-transfer-1");
        assertEquals(EconomyTransferOutcome.Status.APPLIED, applied.status());
        assertEquals(new BigDecimal("18.00"), provider.balance(sender));
        assertEquals(new BigDecimal("10.00"), provider.balance(recipient));
        assertEquals(new BigDecimal("2.00"), provider.balance(treasury));
        assertTrue(provider.hasProcessedTransfer(sender, recipient, new BigDecimal("12.00"),
                new BigDecimal("2.00"), treasury, "atomic-transfer-1"));
        assertFalse(provider.hasProcessedTransfer(sender, recipient, new BigDecimal("12.00"),
                new BigDecimal("1.00"), treasury, "atomic-transfer-1"));

        NativeEconomyProvider recovered = new NativeEconomyProvider(plugin, directory);
        assertTrue(recovered.supportsAtomicTransfers());
        assertTrue(recovered.supportsDurableTransferReceipts());
        assertEquals(new BigDecimal("18.00"), recovered.balance(sender));
        assertEquals(new BigDecimal("10.00"), recovered.balance(recipient));
        assertEquals(new BigDecimal("2.00"), recovered.balance(treasury));
        assertTrue(recovered.hasProcessedTransfer(sender, recipient, new BigDecimal("12.00"),
                new BigDecimal("2.00"), treasury, "atomic-transfer-1"));

        EconomyTransferOutcome duplicate = recovered.transfer(sender, recipient,
                new BigDecimal("12.00"), new BigDecimal("2.00"), treasury, "atomic-transfer-1");
        assertEquals(EconomyTransferOutcome.Status.DUPLICATE, duplicate.status());
        assertEquals(new BigDecimal("18.00"), recovered.balance(sender));
        assertEquals(new BigDecimal("10.00"), recovered.balance(recipient));
        assertEquals(new BigDecimal("2.00"), recovered.balance(treasury));
        assertThrows(IllegalArgumentException.class, () -> recovered.transfer(sender, recipient,
                new BigDecimal("12.00"), new BigDecimal("1.00"), treasury, "atomic-transfer-1"));
    }



    @Test
    void scopedNativeEconomySeparatesBalancesAndReceiptsAcrossSessions() throws Exception {
        UUID account = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        NativeEconomyProvider test = new NativeEconomyProvider(plugin,
                com.platinum.core.setup.TestModeStorageScope.test(sessionId));
        NativeEconomyProvider live = new NativeEconomyProvider(plugin,
                com.platinum.core.setup.TestModeStorageScope.live());
        NativeEconomyProvider other = new NativeEconomyProvider(plugin,
                com.platinum.core.setup.TestModeStorageScope.test(UUID.randomUUID()));

        assertEquals(EconomyTransactionOutcome.Status.APPLIED,
                test.transact(account, new BigDecimal("12.00"), "scoped-test-deposit", true).status());

        assertEquals(new BigDecimal("12.00"), test.balance(account));
        assertEquals(BigDecimal.ZERO.setScale(2), live.balance(account));
        assertEquals(BigDecimal.ZERO.setScale(2), other.balance(account));
        assertTrue(test.hasProcessedTransaction("scoped-test-deposit"));
        assertFalse(live.hasProcessedTransaction("scoped-test-deposit"));
        assertFalse(other.hasProcessedTransaction("scoped-test-deposit"));
        assertTrue(Files.exists(plugin.getDataFolder().toPath().resolve("test-" + sessionId)
                .resolve("economy").resolve("balances.yml")));
        assertTrue(Files.exists(plugin.getDataFolder().toPath().resolve("test-" + sessionId)
                .resolve("economy").resolve("transactions.log")));
    }
}
