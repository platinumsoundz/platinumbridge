package com.platinum.core.death;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneRecordRecoveryTest {
    @TempDir Path directory;
    private static final UUID OWNER = UUID.fromString("10000000-0000-4000-8000-000000000001");
    private static final UUID ACTOR = UUID.fromString("20000000-0000-4000-8000-000000000002");

    @BeforeEach void setUp() { MockBukkit.mock(); }
    @AfterEach void tearDown() { if (MockBukkit.isMocked()) MockBukkit.unmock(); }

    private YamlConfiguration record(UUID id, boolean pending, UUID actor,
                                     List<ItemStack> items, List<ItemStack> pendingItems) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("schema-version", 1);
        yaml.set("id", id.toString());
        yaml.set("owner", OWNER.toString());
        yaml.set("owner-name", "Owner");
        yaml.set("created-at", 1_800_000_000_000L);
        yaml.set("cause", "Test");
        yaml.set("world-uuid", "30000000-0000-4000-8000-000000000003");
        yaml.set("world-name", "world");
        yaml.set("x", 10);
        yaml.set("y", 64);
        yaml.set("z", -5);
        yaml.set("claim-pending", pending);
        yaml.set("pending-actor", actor == null ? "" : actor.toString());
        yaml.set("items", items.stream().map(ItemStack::serialize).toList());
        yaml.set("pending-items", pendingItems.stream().map(ItemStack::serialize).toList());
        return yaml;
    }

    @Test
    void loadsVerifiedBackupSnapshotWithMatchingRecordIdentity() throws Exception {
        UUID id = UUID.fromString("40000000-0000-4000-8000-000000000004");
        Path backup = directory.resolve(id + ".yml.bak");
        Files.writeString(backup, record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 3)), List.of()).saveToString());

        TombstoneService.Tombstone loaded = TombstoneService.readRecord(backup, id + ".yml");
        assertEquals(id, loaded.id);
        assertEquals(OWNER, loaded.owner);
        assertEquals(3, loaded.items.get(0).getAmount());
        assertFalse(loaded.claimPending);
        assertNull(loaded.pendingActor);
        assertTrue(loaded.pendingItems.isEmpty());
    }

    @Test
    void restoresInterruptedClaimIntentForManualReviewWithoutReplayingIt() throws Exception {
        UUID id = UUID.fromString("50000000-0000-4000-8000-000000000005");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, record(id, true, ACTOR,
                List.of(new ItemStack(Material.EMERALD, 2)),
                List.of(new ItemStack(Material.DIAMOND, 4))).saveToString());

        TombstoneService.Tombstone loaded = TombstoneService.readRecord(primary, id + ".yml");
        assertTrue(loaded.claimPending);
        assertEquals(ACTOR, loaded.pendingActor);
        assertEquals(2, loaded.items.get(0).getAmount());
        assertEquals(Material.DIAMOND, loaded.pendingItems.get(0).getType());
        assertEquals(4, loaded.pendingItems.get(0).getAmount());
    }

    @Test
    void rejectsInterruptedClaimWithoutARecordedActor() throws Exception {
        UUID id = UUID.fromString("60000000-0000-4000-8000-000000000006");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, record(id, true, null,
                List.of(new ItemStack(Material.EMERALD, 1)),
                List.of(new ItemStack(Material.DIAMOND, 1))).saveToString());

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }

    @Test
    void rejectsARecordWhoseEmbeddedIdentityDoesNotMatchItsFilename() throws Exception {
        UUID id = UUID.fromString("70000000-0000-4000-8000-000000000007");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 1)), List.of()).saveToString());

        assertThrows(IOException.class,
                () -> TombstoneService.readRecord(primary, UUID.randomUUID() + ".yml"));
    }

    @Test
    void rejectsMalformedYamlWithoutTreatingItAsAnEmptyTombstone() throws Exception {
        UUID id = UUID.fromString("80000000-0000-4000-8000-000000000008");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, "schema-version: [unterminated");
        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }


    @Test
    void rejectsMoreThanTheMaximumNumberOfStoredItems() throws Exception {
        UUID id = UUID.fromString("90000000-0000-4000-8000-000000000009");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, record(id, false, null,
                java.util.Collections.nCopies(46, new ItemStack(Material.DIAMOND, 1)),
                List.of()).saveToString());

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }

    @Test
    void rejectsMalformedPendingActorIdentity() throws Exception {
        UUID id = UUID.fromString("a0000000-0000-4000-8000-00000000000a");
        Path primary = directory.resolve(id + ".yml");
        YamlConfiguration yaml = record(id, true, ACTOR,
                List.of(new ItemStack(Material.EMERALD, 1)),
                List.of(new ItemStack(Material.DIAMOND, 1)));
        yaml.set("pending-actor", "not-a-uuid");
        Files.writeString(primary, yaml.saveToString());

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }

    @Test
    void rejectsPendingPayloadLargerThanTheMaximum() throws Exception {
        UUID id = UUID.fromString("b0000000-0000-4000-8000-00000000000b");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, record(id, true, ACTOR,
                List.of(new ItemStack(Material.EMERALD, 1)),
                java.util.Collections.nCopies(46, new ItemStack(Material.DIAMOND, 1))).saveToString());

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }

    @Test
    void rejectsOrphanedPendingActorAndPayloadWhenClaimIsNotPending() throws Exception {
        UUID id = UUID.fromString("c0000000-0000-4000-8000-00000000000c");
        Path primary = directory.resolve(id + ".yml");
        Files.writeString(primary, record(id, false, ACTOR,
                List.of(new ItemStack(Material.EMERALD, 1)),
                List.of(new ItemStack(Material.DIAMOND, 1))).saveToString());

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }

    @Test
    void rejectsUnsupportedRecordSchemaVersion() throws Exception {
        UUID id = UUID.fromString("d0000000-0000-4000-8000-00000000000d");
        Path primary = directory.resolve(id + ".yml");
        YamlConfiguration yaml = record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 1)), List.of());
        yaml.set("schema-version", 2);
        Files.writeString(primary, yaml.saveToString());

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
    }


    @Test
    void rejectsMalformedUtf8InsteadOfSilentlyReplacingBytes() throws Exception {
        UUID id = UUID.fromString("e0000000-0000-4000-8000-00000000000e");
        Path primary = directory.resolve(id + ".yml");
        byte[] valid = record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 1)), List.of())
                .saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] malformed = java.util.Arrays.copyOf(valid, valid.length + 1);
        malformed[malformed.length - 1] = (byte) 0xC3;
        Files.write(primary, malformed);

        assertThrows(IOException.class, () -> TombstoneService.readRecord(primary, id + ".yml"));
        assertArrayEquals(malformed, Files.readAllBytes(primary));
    }



    @Test
    void prefersValidPrimaryWithoutReadingBackup() throws Exception {
        UUID id = UUID.fromString("f0000000-0000-4000-8000-00000000000f");
        Path primary = directory.resolve(id + ".yml");
        Path backup = directory.resolve(id + ".yml.bak");
        Files.writeString(primary, record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 2)), List.of()).saveToString());
        Files.writeString(backup, "deliberately invalid backup");

        TombstoneService.TombstoneReadResult result =
                TombstoneService.readPrimaryOrBackup(primary, backup, id + ".yml");

        assertFalse(result.usedBackup());
        assertEquals(2, result.record().items.get(0).getAmount());
        assertEquals("deliberately invalid backup", Files.readString(backup));
    }

    @Test
    void fallsBackToValidatedBackupAndPreservesBothFiles() throws Exception {
        UUID id = UUID.fromString("f1000000-0000-4000-8000-000000000001");
        Path primary = directory.resolve(id + ".yml");
        Path backup = directory.resolve(id + ".yml.bak");
        byte[] damagedPrimary = "schema-version: [broken".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] validBackup = record(id, false, null,
                List.of(new ItemStack(Material.EMERALD, 5)), List.of()).saveToString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(primary, damagedPrimary);
        Files.write(backup, validBackup);

        TombstoneService.TombstoneReadResult result =
                TombstoneService.readPrimaryOrBackup(primary, backup, id + ".yml");

        assertTrue(result.usedBackup());
        assertEquals(5, result.record().items.get(0).getAmount());
        assertArrayEquals(damagedPrimary, Files.readAllBytes(primary));
        assertArrayEquals(validBackup, Files.readAllBytes(backup));
    }

    @Test
    void refusesWhenBothPrimaryAndBackupAreInvalidAndPreservesTheirBytes() throws Exception {
        UUID id = UUID.fromString("f2000000-0000-4000-8000-000000000002");
        Path primary = directory.resolve(id + ".yml");
        Path backup = directory.resolve(id + ".yml.bak");
        byte[] primaryBytes = "invalid-primary".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] backupBytes = "invalid-backup".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(primary, primaryBytes);
        Files.write(backup, backupBytes);

        assertThrows(IOException.class,
                () -> TombstoneService.readPrimaryOrBackup(primary, backup, id + ".yml"));
        assertArrayEquals(primaryBytes, Files.readAllBytes(primary));
        assertArrayEquals(backupBytes, Files.readAllBytes(backup));
    }



    @Test
    void loadsBackupWhenPrimaryIsMissingWithoutCreatingOrChangingFiles() throws Exception {
        UUID id = UUID.fromString("f3000000-0000-4000-8000-000000000003");
        Path primary = directory.resolve(id + ".yml");
        Path backup = directory.resolve(id + ".yml.bak");
        byte[] validBackup = record(id, false, null,
                List.of(new ItemStack(Material.GOLD_INGOT, 6)), List.of()).saveToString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(backup, validBackup);

        TombstoneService.TombstoneReadResult result =
                TombstoneService.readPrimaryOrBackup(primary, backup, id + ".yml");

        assertTrue(result.usedBackup());
        assertEquals(6, result.record().items.get(0).getAmount());
        assertFalse(Files.exists(primary));
        assertArrayEquals(validBackup, Files.readAllBytes(backup));
    }


}
