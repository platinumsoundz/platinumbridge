package com.platinum.core.tombstone;

import com.platinum.core.setup.TestModeStorageScope;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneScopedStorageTest {
    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        if (MockBukkit.isMocked()) {
            MockBukkit.unmock();
        }
    }

    @TempDir Path directory;

    @Test
    void tombstoneRecordsAndTransactionJournalsStayWithinTheirCapturedScope() throws Exception {
        TestModeStorageScope firstScope = TestModeStorageScope.test(UUID.randomUUID());
        TestModeStorageScope secondScope = TestModeStorageScope.test(UUID.randomUUID());
        UUID tombstoneId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        TombstoneRecord record = new TombstoneRecord(tombstoneId, ownerId, "Tester",
                UUID.randomUUID(), "minecraft:overworld", 1, 64, 2,
                1_800_000_000_000L, "Test death",
                ItemStack.serializeItemsAsBytes(new ItemStack[]{new ItemStack(Material.DIAMOND, 1)}), false);

        TombstoneRepository live = new TombstoneRepository(directory, Logger.getLogger("tombstone-scope-test"));
        TombstoneRepository first = new TombstoneRepository(directory, Logger.getLogger("tombstone-scope-test"), firstScope);
        TombstoneRepository second = new TombstoneRepository(directory, Logger.getLogger("tombstone-scope-test"), secondScope);
        live.saveAll(List.of());
        first.saveAll(List.of(record));

        assertTrue(live.loadAll().isEmpty());
        assertEquals(1, first.loadAll().size());
        assertTrue(second.loadAll().isEmpty());
        assertTrue(Files.exists(directory.resolve(firstScope.namespaceSegment()).resolve("tombstones/tombstones.yml")));

        TombstoneTransactionJournal liveJournal = new TombstoneTransactionJournal(
                directory, Logger.getLogger("tombstone-scope-test"));
        TombstoneTransactionJournal firstJournal = new TombstoneTransactionJournal(
                directory, Logger.getLogger("tombstone-scope-test"), firstScope);
        TombstoneTransactionJournal secondJournal = new TombstoneTransactionJournal(
                directory, Logger.getLogger("tombstone-scope-test"), secondScope);
        liveJournal.load();
        firstJournal.load();
        secondJournal.load();

        firstJournal.begin(tombstoneId, ownerId, TombstoneTransaction.Kind.CREATE, 1_800_000_000_000L);

        assertTrue(liveJournal.snapshot().isEmpty());
        assertEquals(1, firstJournal.snapshot().size());
        assertTrue(secondJournal.snapshot().isEmpty());
        assertTrue(Files.exists(directory.resolve(firstScope.namespaceSegment())
                .resolve("tombstones/transactions.yml")));
    }
}
