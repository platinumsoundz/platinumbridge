package com.platinum.core.shop;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ShopTransactionRecoveryTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void preparedPurchaseIntentSurvivesRestartAndCanBeMarkedPaidAndDelivered() throws Exception {
        Path file = temporaryDirectory.resolve("orders.yml");
        UUID owner = UUID.randomUUID();
        String orderId = UUID.randomUUID().toString();
        String transactionId = "shop:" + orderId;

        ShopOrderLedger before = new ShopOrderLedger(file);
        before.create(orderId, owner, transactionId, new BigDecimal("12.50"),
                new ItemStack(Material.DIAMOND, 3));

        ShopOrderLedger afterRestart = new ShopOrderLedger(file);
        var prepared = afterRestart.ordersFor(owner).getFirst();
        assertEquals(ShopOrderLedger.State.PREPARED, prepared.state());
        assertEquals(transactionId, prepared.transactionId());
        assertEquals(new BigDecimal("12.50"), prepared.price());
        assertEquals(3, prepared.item().getAmount());

        afterRestart.setState(orderId, ShopOrderLedger.State.PAID);
        ShopOrderLedger afterPayment = new ShopOrderLedger(file);
        assertEquals(ShopOrderLedger.State.PAID, afterPayment.ordersFor(owner).getFirst().state());

        afterPayment.setState(orderId, ShopOrderLedger.State.DELIVERED);
        ShopOrderLedger afterDelivery = new ShopOrderLedger(file);
        assertEquals(ShopOrderLedger.State.DELIVERED, afterDelivery.ordersFor(owner).getFirst().state());
    }

    @Test
    void purchaseLedgerRejectsSkippingPaidStateAndDoesNotLosePreparedIntent() throws Exception {
        Path file = temporaryDirectory.resolve("invalid-orders.yml");
        UUID owner = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        ShopOrderLedger ledger = new ShopOrderLedger(file);
        ledger.create(id, owner, "shop:" + id, BigDecimal.ONE, new ItemStack(Material.IRON_INGOT));

        assertThrows(IllegalStateException.class,
                () -> ledger.setState(id, ShopOrderLedger.State.DELIVERED));
        ShopOrderLedger reopened = new ShopOrderLedger(file);
        assertEquals(ShopOrderLedger.State.PREPARED, reopened.ordersFor(owner).getFirst().state());
    }

    @Test
    void preparedSaleIntentRetainsExactInventorySnapshotAcrossRestart() throws Exception {
        Path file = temporaryDirectory.resolve("sales.yml");
        UUID owner = UUID.randomUUID();
        String saleId = UUID.randomUUID().toString();
        String transactionId = "market:sell:" + saleId;
        ItemStack original = new ItemStack(Material.OAK_LOG, 16);

        ShopSaleLedger before = new ShopSaleLedger(file);
        before.create(saleId, owner, transactionId, new BigDecimal("4.00"),
                List.of(new ShopSaleLedger.Line(9, original, 7)));

        ShopSaleLedger afterRestart = new ShopSaleLedger(file);
        var prepared = afterRestart.salesFor(owner).getFirst();
        assertEquals(ShopSaleLedger.State.PREPARED, prepared.state());
        assertEquals(transactionId, prepared.transactionId());
        assertEquals(1, prepared.lines().size());
        assertEquals(9, prepared.lines().getFirst().slot());
        assertEquals(16, prepared.lines().getFirst().original().getAmount());
        assertEquals(7, prepared.lines().getFirst().take());

        afterRestart.setState(saleId, ShopSaleLedger.State.APPLIED);
        ShopSaleLedger afterApplied = new ShopSaleLedger(file);
        assertEquals(ShopSaleLedger.State.APPLIED, afterApplied.salesFor(owner).getFirst().state());
        afterApplied.setState(saleId, ShopSaleLedger.State.COMPLETE);
        assertEquals(ShopSaleLedger.State.COMPLETE,
                new ShopSaleLedger(file).salesFor(owner).getFirst().state());
    }

    @Test
    void saleLedgerRejectsCompletingBeforeInventoryApplication() throws Exception {
        Path file = temporaryDirectory.resolve("invalid-sales.yml");
        UUID owner = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        ShopSaleLedger ledger = new ShopSaleLedger(file);
        ledger.create(id, owner, "market:sell:" + id, BigDecimal.ONE,
                List.of(new ShopSaleLedger.Line(0, new ItemStack(Material.COBBLESTONE, 5), 2)));

        assertThrows(IllegalStateException.class,
                () -> ledger.setState(id, ShopSaleLedger.State.COMPLETE));
        assertEquals(ShopSaleLedger.State.PREPARED,
                new ShopSaleLedger(file).salesFor(owner).getFirst().state());
    }
}
