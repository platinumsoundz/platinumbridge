package com.platinum.core.population;

import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class PopulationExtractionJournalTest {
    @TempDir Path directory;

    @Test
    void preparedAndUnresolvedTransactionsSurviveReload() throws Exception {
        Path file = directory.resolve("extractions.yml");
        PopulationExtractionJournal journal = new PopulationExtractionJournal(file);
        UUID transactionId = UUID.randomUUID();
        UUID npcId = UUID.randomUUID();
        var prepared = PopulationExtractionRecord.prepared(transactionId, npcId,
                "minecraft:overworld", 4, 65, 8, "minecraft:oak_log[axis=y]",
                List.of(new ItemStack(Material.OAK_LOG, 2)), 1_800_000_000_000L);
        journal.create(prepared);
        journal.transition(transactionId, PopulationExtractionRecord.Status.BLOCK_REMOVED,
                1_800_000_000_001L);

        PopulationExtractionJournal restored = new PopulationExtractionJournal(file);
        assertEquals(1, restored.unresolved().size());
        assertEquals(PopulationExtractionRecord.Status.BLOCK_REMOVED,
                restored.find(transactionId).orElseThrow().status());
        assertEquals(2, restored.find(transactionId).orElseThrow().drops().getFirst().getAmount());
    }

    @Test
    void rejectsConcurrentUnresolvedExtractionForSameNpc() throws Exception {
        PopulationExtractionJournal journal = new PopulationExtractionJournal(
                directory.resolve("extractions.yml"));
        UUID npcId = UUID.randomUUID();
        journal.create(PopulationExtractionRecord.prepared(UUID.randomUUID(), npcId,
                "minecraft:overworld", 0, 64, 0, "minecraft:stone",
                List.of(new ItemStack(Material.COBBLESTONE)), 1_800_000_000_000L));
        assertThrows(IllegalStateException.class, () -> journal.create(
                PopulationExtractionRecord.prepared(UUID.randomUUID(), npcId,
                        "minecraft:overworld", 1, 64, 0, "minecraft:stone",
                        List.of(new ItemStack(Material.COBBLESTONE)), 1_800_000_000_001L)));
    }

    @Test
    void rejectsMalformedUtf8AndPreservesTheExtractionJournal() throws Exception {
        Path file = directory.resolve("malformed-extractions.yml");
        byte[] malformed = new byte[] { 's', 'c', 'h', 'e', 'm', 'a', ':', ' ', '1', (byte) 0xC3 };
        Files.write(file, malformed);

        assertThrows(java.io.IOException.class, () -> new PopulationExtractionJournal(file));
        assertArrayEquals(malformed, Files.readAllBytes(file));
    }



    @Test
    void testScopeKeepsExtractionJournalSeparateFromLiveAndOtherSessions() throws Exception {
        UUID sessionId = UUID.randomUUID();
        PopulationExtractionJournal test = new PopulationExtractionJournal(directory,
                com.platinum.core.setup.TestModeStorageScope.test(sessionId));
        PopulationExtractionJournal live = new PopulationExtractionJournal(directory,
                com.platinum.core.setup.TestModeStorageScope.live());
        PopulationExtractionJournal other = new PopulationExtractionJournal(directory,
                com.platinum.core.setup.TestModeStorageScope.test(UUID.randomUUID()));
        UUID transactionId = UUID.randomUUID();
        var record = PopulationExtractionRecord.prepared(transactionId, UUID.randomUUID(),
                "minecraft:overworld", 4, 65, 8, "minecraft:oak_log[axis=y]",
                List.of(new ItemStack(Material.OAK_LOG, 2)), 1_800_000_000_000L);

        test.create(record);

        assertEquals(record, test.find(transactionId).orElseThrow());
        assertTrue(live.find(transactionId).isEmpty());
        assertTrue(other.find(transactionId).isEmpty());
        assertTrue(Files.exists(directory.resolve("test-" + sessionId)
                .resolve("population").resolve("extractions.yml")));
    }
}
