package com.platinum.core.shop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AutoSellSaleIdentityTest {
    @Test
    void sameChestSequenceAndContentsProduceSameTransactionId() {
        String first = AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:12;");
        String retry = AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:12;");
        assertEquals(first, retry);
    }

    @Test
    void differentContentsOrSequenceProduceDifferentTransactionIds() {
        String original = AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:12;");
        assertNotEquals(original, AutoSellSaleIdentity.transactionId("world:1:64:2", 4, "0:IRON:11;"));
        assertNotEquals(original, AutoSellSaleIdentity.transactionId("world:1:64:2", 5, "0:IRON:12;"));
    }

    @Test
    void invalidIdentityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AutoSellSaleIdentity.transactionId("", 0, "0:IRON:1;"));
        assertThrows(IllegalArgumentException.class,
                () -> AutoSellSaleIdentity.transactionId("world:0:0:0", -1, "0:IRON:1;"));
    }
}


class ShopOrderLedgerRecoveryTest {
    @TempDir Path directory;
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String ORDER = "00000000-0000-0000-0000-000000000010";

    @Test
    void preparedOrderAndItemSnapshotSurviveReload() throws Exception {
        Path file = directory.resolve("purchases.yml");
        ShopOrderLedger ledger = new ShopOrderLedger(file);
        ledger.create(ORDER, OWNER, "shop:" + ORDER, new BigDecimal("12.50"),
                new ItemStack(Material.DIAMOND, 2));
        ShopOrderLedger.Order recovered = new ShopOrderLedger(file).ordersFor(OWNER).getFirst();
        assertEquals(ORDER, recovered.id());
        assertEquals(ShopOrderLedger.State.PREPARED, recovered.state());
        assertEquals(new BigDecimal("12.50"), recovered.price());
        assertEquals(Material.DIAMOND, recovered.item().getType());
        assertEquals(2, recovered.item().getAmount());
    }

    @Test
    void orderMustFollowPreparedPaidDeliveredSequence() throws Exception {
        ShopOrderLedger ledger = new ShopOrderLedger(directory.resolve("purchases.yml"));
        ledger.create(ORDER, OWNER, "shop:" + ORDER, new BigDecimal("1.00"), new ItemStack(Material.STONE));
        assertThrows(IllegalStateException.class,
                () -> ledger.setState(ORDER, ShopOrderLedger.State.DELIVERED));
        ledger.setState(ORDER, ShopOrderLedger.State.PAID);
        ledger.setState(ORDER, ShopOrderLedger.State.DELIVERED);
        assertEquals(ShopOrderLedger.State.DELIVERED, ledger.ordersFor(OWNER).getFirst().state());
        assertThrows(IllegalStateException.class,
                () -> ledger.setState(ORDER, ShopOrderLedger.State.CANCELLED));
    }

    @Test
    void duplicateOrderIdsAndMalformedIdsAreRejected() throws Exception {
        ShopOrderLedger ledger = new ShopOrderLedger(directory.resolve("purchases.yml"));
        ledger.create(ORDER, OWNER, "shop:" + ORDER, new BigDecimal("1.00"), new ItemStack(Material.STONE));
        assertThrows(IllegalArgumentException.class,
                () -> ledger.create(ORDER, OWNER, "shop:" + ORDER, new BigDecimal("1.00"), new ItemStack(Material.STONE)));
        assertThrows(IllegalArgumentException.class,
                () -> ledger.setState("not-an-order-id", ShopOrderLedger.State.PAID));
    }
}


class SpawnerOwnershipRulesTest {
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void onlyOwnerOrAdministratorCanBreakOwnedSpawner() {
        assertTrue(SpawnerOwnershipRules.canBreak(OWNER.toString(), OWNER, false));
        assertFalse(SpawnerOwnershipRules.canBreak(OWNER.toString(), OTHER, false));
        assertTrue(SpawnerOwnershipRules.canBreak(OWNER.toString(), OTHER, true));
    }

    @Test
    void missingOrMalformedOwnerFailsClosed() {
        assertFalse(SpawnerOwnershipRules.canBreak(null, OWNER, false));
        assertFalse(SpawnerOwnershipRules.canBreak("not-a-uuid", OWNER, false));
        assertFalse(SpawnerOwnershipRules.canBreak(OWNER.toString(), null, false));
    }
}


class ShopSaleLedgerRecoveryTest {
    @TempDir Path directory;
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String SALE = "00000000-0000-0000-0000-000000000020";

    @Test
    void saleIntentAndOriginalItemSnapshotsSurviveReload() throws Exception {
        Path file = directory.resolve("sales.yml");
        ShopSaleLedger ledger = new ShopSaleLedger(file);
        ledger.create(SALE, OWNER, "market:sell:" + SALE, new BigDecimal("4.50"),
                java.util.List.of(new ShopSaleLedger.Line(3, new ItemStack(Material.IRON_INGOT, 8), 5)));
        ShopSaleLedger.Sale recovered = new ShopSaleLedger(file).salesFor(OWNER).getFirst();
        assertEquals(SALE, recovered.id());
        assertEquals(ShopSaleLedger.State.PREPARED, recovered.state());
        assertEquals(3, recovered.lines().getFirst().slot());
        assertEquals(8, recovered.lines().getFirst().original().getAmount());
        assertEquals(5, recovered.lines().getFirst().take());
    }

    @Test
    void saleStateRequiresPreparedAppliedCompleteSequence() throws Exception {
        ShopSaleLedger ledger = new ShopSaleLedger(directory.resolve("sales.yml"));
        ledger.create(SALE, OWNER, "market:sell:" + SALE, new BigDecimal("1.00"),
                java.util.List.of(new ShopSaleLedger.Line(0, new ItemStack(Material.STONE, 2), 1)));
        assertThrows(IllegalStateException.class, () -> ledger.setState(SALE, ShopSaleLedger.State.COMPLETE));
        ledger.setState(SALE, ShopSaleLedger.State.APPLIED);
        ledger.setState(SALE, ShopSaleLedger.State.COMPLETE);
        assertEquals(ShopSaleLedger.State.COMPLETE, ledger.salesFor(OWNER).getFirst().state());
    }

    @Test
    void invalidSaleSnapshotsAreRejected() throws Exception {
        ShopSaleLedger ledger = new ShopSaleLedger(directory.resolve("sales.yml"));
        assertThrows(IllegalArgumentException.class,
                () -> ledger.create(SALE, OWNER, "market:sell:" + SALE, new BigDecimal("1.00"),
                        java.util.List.of(new ShopSaleLedger.Line(0, new ItemStack(Material.STONE, 2), 3))));
    }
}


class ShopSaleLedgerRecoveryTest {
    @TempDir Path directory;
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String SALE = "00000000-0000-0000-0000-000000000020";

    @Test
    void saleIntentAndOriginalItemSnapshotsSurviveReload() throws Exception {
        Path file = directory.resolve("sales.yml");
        ShopSaleLedger ledger = new ShopSaleLedger(file);
        ledger.create(SALE, OWNER, "market:sell:" + SALE, new BigDecimal("4.50"),
                java.util.List.of(new ShopSaleLedger.Line(3, new ItemStack(Material.IRON_INGOT, 8), 5)));
        ShopSaleLedger.Sale recovered = new ShopSaleLedger(file).salesFor(OWNER).getFirst();
        assertEquals(SALE, recovered.id());
        assertEquals(ShopSaleLedger.State.PREPARED, recovered.state());
        assertEquals(3, recovered.lines().getFirst().slot());
        assertEquals(8, recovered.lines().getFirst().original().getAmount());
        assertEquals(5, recovered.lines().getFirst().take());
    }

    @Test
    void saleStateRequiresPreparedAppliedCompleteSequence() throws Exception {
        ShopSaleLedger ledger = new ShopSaleLedger(directory.resolve("sales.yml"));
        ledger.create(SALE, OWNER, "market:sell:" + SALE, new BigDecimal("1.00"),
                java.util.List.of(new ShopSaleLedger.Line(0, new ItemStack(Material.STONE, 2), 1)));
        assertThrows(IllegalStateException.class,
                () -> ledger.setState(SALE, ShopSaleLedger.State.COMPLETE));
        ledger.setState(SALE, ShopSaleLedger.State.APPLIED);
        ledger.setState(SALE, ShopSaleLedger.State.COMPLETE);
        assertEquals(ShopSaleLedger.State.COMPLETE, ledger.salesFor(OWNER).getFirst().state());
    }

    @Test
    void invalidSaleSnapshotsAreRejected() throws Exception {
        ShopSaleLedger ledger = new ShopSaleLedger(directory.resolve("sales.yml"));
        assertThrows(IllegalArgumentException.class,
                () -> ledger.create(SALE, OWNER, "market:sell:" + SALE, new BigDecimal("1.00"),
                        java.util.List.of(new ShopSaleLedger.Line(0, new ItemStack(Material.STONE, 2), 3))));
    }
}
