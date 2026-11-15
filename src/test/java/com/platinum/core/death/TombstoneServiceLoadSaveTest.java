package com.platinum.core.death;

import com.platinum.Platinum;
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

/**
 * Service-level coverage for startup loading and the durable save path.
 * Complements {@link TombstoneRecordRecoveryTest}, which covers the
 * record reader in isolation; this class exercises {@code loadAll()}
 * and the save/load round trip through a minimal package-private seam.
 */
class TombstoneServiceLoadSaveTest {
    @TempDir Path directory;
    private Platinum plugin;

    /** A real MockBukkit-managed plugin instance without starting the full application. */
    public static final class TestPlatinum extends Platinum {
        @Override public void onEnable() { }
        @Override public void onDisable() { }
    }
    private static final UUID OWNER = UUID.fromString("10000000-0000-4000-8000-000000000001");
    private static final UUID ACTOR = UUID.fromString("20000000-0000-4000-8000-000000000002");
    private static final UUID WORLD = UUID.fromString("30000000-0000-4000-8000-000000000003");

    @BeforeEach void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.loadSimple(TestPlatinum.class);
    }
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
        yaml.set("world-uuid", WORLD.toString());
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

    private TombstoneService newService() {
        return new TombstoneService(plugin, directory);
    }

    @Test
    void loadsNothingFromAnEmptyStorageDirectory() {
        TombstoneService service = newService();
        assertTrue(service.recoveryQueue().isEmpty());
        assertEquals(0, service.ownedCount(OWNER));
    }

    @Test
    void loadsVerifiedPrimaryRecordOnStartup() throws Exception {
        UUID id = UUID.fromString("40000000-0000-4000-8000-000000000004");
        Files.writeString(directory.resolve(id + ".yml"), record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 3)), List.of()).saveToString());

        TombstoneService service = newService();
        assertEquals(1, service.ownedCount(OWNER));
        assertEquals(1, service.list(OWNER, false).size());
        assertEquals(id, service.list(OWNER, false).get(0).id());
    }

    @Test
    void loadsValidatedBackupWhenPrimaryIsDamagedAndPreservesBothFiles() throws Exception {
        UUID id = UUID.fromString("50000000-0000-4000-8000-000000000005");
        Path primary = directory.resolve(id + ".yml");
        Path backup = directory.resolve(id + ".yml.bak");
        Files.writeString(primary, "schema-version: [unclosed");
        Files.writeString(backup, record(id, false, null,
                List.of(new ItemStack(Material.EMERALD, 2)), List.of()).saveToString());

        TombstoneService service = newService();
        assertEquals(1, service.ownedCount(OWNER));
        // The damaged primary must be preserved, not overwritten or deleted.
        assertTrue(Files.exists(primary));
        assertTrue(Files.exists(backup));
    }

    @Test
    void skipsRecordWhenPrimaryAndBackupAreBothInvalid() throws Exception {
        UUID id = UUID.fromString("60000000-0000-4000-8000-000000000006");
        Files.writeString(directory.resolve(id + ".yml"), "schema-version: [unclosed");
        Files.writeString(directory.resolve(id + ".yml.bak"), "not: [valid yaml");

        TombstoneService service = newService();
        assertEquals(0, service.ownedCount(OWNER));
        // Both files must be preserved for manual inspection.
        assertTrue(Files.exists(directory.resolve(id + ".yml")));
        assertTrue(Files.exists(directory.resolve(id + ".yml.bak")));
    }

    @Test
    void ignoresTemporaryAndCorruptArchiveFiles() throws Exception {
        UUID id = UUID.fromString("70000000-0000-4000-8000-000000000007");
        Files.writeString(directory.resolve(id + ".yml"), record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 1)), List.of()).saveToString());
        Files.writeString(directory.resolve(id + ".yml.tmp"), "incomplete write");
        Files.writeString(directory.resolve(id + ".yml.bak.tmp"), "incomplete rotation");
        Files.writeString(directory.resolve(id + ".yml.corrupt-" + UUID.randomUUID()), "archived damage");

        TombstoneService service = newService();
        assertEquals(1, service.ownedCount(OWNER));
    }

    @Test
    void rejectsRecordWhenFilenameIdentityDoesNotMatch() throws Exception {
        UUID id = UUID.fromString("80000000-0000-4000-8000-000000000008");
        Files.writeString(directory.resolve("misnamed.yml"), record(id, false, null,
                List.of(new ItemStack(Material.DIAMOND, 1)), List.of()).saveToString());

        TombstoneService service = newService();
        assertEquals(0, service.ownedCount(OWNER));
    }

    @Test
    void rejectsBackupWhoseRecordIdentityDoesNotMatchItsFilename() throws Exception {
        UUID expectedId = UUID.fromString("a0000000-0000-4000-8000-00000000000a");
        UUID embeddedId = UUID.fromString("b0000000-0000-4000-8000-00000000000b");
        Path primary = directory.resolve(expectedId + ".yml");
        Path backup = directory.resolve(expectedId + ".yml.bak");
        Files.writeString(primary, "schema-version: [damaged");
        Files.writeString(backup, record(embeddedId, false, null,
                List.of(new ItemStack(Material.DIAMOND, 1)), List.of()).saveToString());

        TombstoneService service = newService();

        assertEquals(0, service.ownedCount(OWNER));
        assertTrue(Files.exists(primary));
        assertTrue(Files.exists(backup));
    }

    @Test
    void saveUnlinksHardLinkedTemporaryPathWithoutChangingItsOtherName() throws Exception {
        UUID id = UUID.fromString("d0000000-0000-4000-8000-00000000000d");
        Path external = directory.resolve("unrelated-durable-file.bin");
        Path temporarySnapshot = directory.resolve(id + ".yml.tmp");
        byte[] original = "preserve unrelated durable bytes".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Files.write(external, original);
        try {
            Files.createLink(temporarySnapshot, external);
        } catch (UnsupportedOperationException | SecurityException | IOException unsupported) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false,
                    "Hard links are not supported in this test environment.");
            return;
        }
        TombstoneService.Tombstone tombstone = new TombstoneService.Tombstone(
                id, OWNER, "Owner", 1_800_000_000_000L, "Test", WORLD, "world",
                10, 64, -5, List.of(new ItemStack(Material.DIAMOND, 2)));

        newService().saveRecord(tombstone);

        assertArrayEquals(original, Files.readAllBytes(external));
        assertTrue(Files.exists(directory.resolve(id + ".yml")));
        assertFalse(Files.exists(temporarySnapshot));
        assertEquals(1, newService().ownedCount(OWNER));
    }


    @Test
    void pendingClaimRemainsInRecoveryQueueAndIsNeverPublicAfterRestart() throws Exception {
        UUID id = UUID.fromString("c0000000-0000-4000-8000-00000000000c");
        TombstoneService.Tombstone pending = new TombstoneService.Tombstone(
                id, OWNER, "Owner", 1L, "Test", WORLD, "world",
                10, 64, -5, List.of(new ItemStack(Material.DIAMOND, 1)));
        pending.claimPending = true;
        pending.pendingActor = ACTOR;
        pending.pendingItems.add(new ItemStack(Material.EMERALD, 1));

        TombstoneService writer = newService();
        writer.saveRecord(pending);

        TombstoneService restarted = newService();

        assertEquals(1, restarted.recoveryQueue().size());
        assertEquals(id, restarted.recoveryQueue().getFirst().id());
        assertTrue(restarted.publicList().isEmpty());
        assertTrue(restarted.list(OWNER, false).getFirst().claimPending());
    }

    @Test
    void persistsThenRestoresClaimPendingStateAcrossRestart() throws Exception {
        UUID id = UUID.fromString("90000000-0000-4000-8000-000000000009");
        TombstoneService.Tombstone original = new TombstoneService.Tombstone(
                id, OWNER, "Owner", 1_800_000_000_000L, "Test", WORLD, "world",
                10, 64, -5, List.of(new ItemStack(Material.DIAMOND, 5)));
        original.claimPending = true;
        original.pendingActor = ACTOR;
        original.pendingItems.add(new ItemStack(Material.EMERALD, 2));

        TombstoneService service = newService();
        service.saveRecord(original);

        // Simulate a server restart: a fresh service must restore the same record.
        TombstoneService restarted = newService();
        assertEquals(1, restarted.ownedCount(OWNER));
        assertEquals(id, restarted.list(OWNER, false).get(0).id());
        assertTrue(restarted.list(OWNER, false).get(0).claimPending());
        assertEquals(ACTOR, restarted.list(OWNER, false).get(0).pendingActor());
        assertEquals(1, restarted.list(OWNER, false).get(0).itemStacks());
    }

    private int count(Player player, Material material) {
        int total = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.getType() == material) total += item.getAmount();
        }
        return total;
    }

    @Test
    void completesRealServiceClaimAndPersistsTheReceiptAcrossRestart() throws Exception {
        Player owner = MockBukkit.getMock().addPlayer("Owner");
        UUID id = UUID.fromString("e0000000-0000-4000-8000-00000000000e");
        TombstoneService.Tombstone tombstone = new TombstoneService.Tombstone(
                id, owner.getUniqueId(), owner.getName(), 1L, "Test", WORLD, "world",
                10, 64, -5, List.of(new ItemStack(Material.DIAMOND, 3),
                        new ItemStack(Material.EMERALD, 2)));

        TombstoneService service = newService();
        service.saveRecord(tombstone);
        service.claim(owner, tombstone, List.of(0, 1));

        assertEquals(3, count(owner, Material.DIAMOND));
        assertEquals(2, count(owner, Material.EMERALD));
        assertFalse(tombstone.claimPending);
        assertTrue(tombstone.items.isEmpty());

        TombstoneService restarted = newService();
        TombstoneService.Summary receipt = restarted.list(owner.getUniqueId(), false).getFirst();
        assertFalse(receipt.claimPending());
        assertEquals(0, receipt.itemStacks());
        assertTrue(restarted.recoveryQueue().isEmpty());
    }

    @Test
    void partialInventoryInsertionRemainsLockedAfterRestartAndIsNeverReplayed() throws Exception {
        Player owner = MockBukkit.getMock().addPlayer("Owner");
        UUID id = UUID.fromString("f0000000-0000-4000-8000-00000000000f");
        TombstoneService.Tombstone tombstone = new TombstoneService.Tombstone(
                id, owner.getUniqueId(), owner.getName(), 1L, "Test", WORLD, "world",
                10, 64, -5, List.of(new ItemStack(Material.DIAMOND, 3),
                        new ItemStack(Material.EMERALD, 2)));

        TombstoneService service = new TombstoneService(plugin, directory, (actor, items) -> {
            actor.getInventory().addItem(items[0]);
            Map<Integer, ItemStack> leftovers = new HashMap<>();
            leftovers.put(1, items[1].clone());
            return leftovers;
        });
        service.saveRecord(tombstone);
        service.claim(owner, tombstone, List.of(0, 1));

        assertEquals(3, count(owner, Material.DIAMOND));
        assertEquals(0, count(owner, Material.EMERALD));
        assertTrue(tombstone.claimPending);
        assertEquals(2, tombstone.pendingItems.size());

        TombstoneService restarted = newService();
        assertEquals(1, restarted.recoveryQueue().size());
        assertEquals(id, restarted.recoveryQueue().getFirst().id());
        assertTrue(restarted.publicList().isEmpty());
        assertFalse(restarted.open(owner, id));
        assertEquals(3, count(owner, Material.DIAMOND));
        assertEquals(0, count(owner, Material.EMERALD));
    }

}
