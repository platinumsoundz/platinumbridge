package com.platinum.core.shop;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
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
    void purchaseLedgerRecoversSemanticallyInvalidYamlFromValidatedBackup() throws Exception {
        Path file = temporaryDirectory.resolve("semantic-orders.yml");
        UUID owner = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        ShopOrderLedger ledger = new ShopOrderLedger(file);
        ledger.create(id, owner, "shop:" + id, new BigDecimal("12.50"),
                new ItemStack(Material.DIAMOND, 3));
        ledger.setState(id, ShopOrderLedger.State.PAID);

        String damaged = "orders:\\n  " + id + ":\\n    id: " + id
                + "\\n    owner: invalid-uuid\\n    transaction: shop:" + id
                + "\\n    price: '12.50'\\n    state: PAID\\n";
        java.nio.file.Files.writeString(file, damaged);

        ShopOrderLedger recovered = new ShopOrderLedger(file);
        assertEquals(ShopOrderLedger.State.PREPARED, recovered.ordersFor(owner).getFirst().state());
        recovered.setState(id, ShopOrderLedger.State.PAID);
        assertEquals(ShopOrderLedger.State.PAID,
                new ShopOrderLedger(file).ordersFor(owner).getFirst().state());
        try (var files = java.nio.file.Files.list(temporaryDirectory)) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("semantic-orders.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }

    @Test
    void saleLedgerRecoversSemanticallyInvalidYamlFromValidatedBackup() throws Exception {
        Path file = temporaryDirectory.resolve("semantic-sales.yml");
        UUID owner = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        ShopSaleLedger ledger = new ShopSaleLedger(file);
        ledger.create(id, owner, "market:sell:" + id, new BigDecimal("4.00"),
                List.of(new ShopSaleLedger.Line(9, new ItemStack(Material.OAK_LOG, 16), 7)));
        ledger.setState(id, ShopSaleLedger.State.APPLIED);

        String damaged = "sales:\\n  " + id + ":\\n    id: " + id
                + "\\n    owner: invalid-uuid\\n    transaction: market:sell:" + id
                + "\\n    amount: '4.00'\\n    state: APPLIED\\n    lines: []\\n";
        java.nio.file.Files.writeString(file, damaged);

        ShopSaleLedger recovered = new ShopSaleLedger(file);
        assertEquals(ShopSaleLedger.State.PREPARED, recovered.salesFor(owner).getFirst().state());
        recovered.setState(id, ShopSaleLedger.State.APPLIED);
        assertEquals(ShopSaleLedger.State.APPLIED,
                new ShopSaleLedger(file).salesFor(owner).getFirst().state());
        try (var files = java.nio.file.Files.list(temporaryDirectory)) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("semantic-sales.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, java.nio.file.Files.readString(archive));
        }
    }


    @Test
    void saleSchemaRejectsFractionalAndDuplicateInventorySlots() {
        String id = UUID.randomUUID().toString();
        YamlConfiguration fractional = validSaleYaml(id, List.of(Map.of(
                "slot", 1.5D, "take", 1, "original", new ItemStack(Material.OAK_LOG, 4))));
        assertThrows(java.io.IOException.class, () -> ShopSaleLedger.validate(fractional));

        YamlConfiguration duplicate = validSaleYaml(id, List.of(
                Map.of("slot", 1, "take", 1, "original", new ItemStack(Material.OAK_LOG, 4)),
                Map.of("slot", 1, "take", 1, "original", new ItemStack(Material.BREAD, 2))));
        assertThrows(java.io.IOException.class, () -> ShopSaleLedger.validate(duplicate));
    }

    private static YamlConfiguration validSaleYaml(String id, List<?> lines) {
        YamlConfiguration yaml = new YamlConfiguration();
        String base = "sales." + id;
        yaml.set(base + ".id", id);
        yaml.set(base + ".owner", UUID.randomUUID().toString());
        yaml.set(base + ".transaction", "market:sell:" + id);
        yaml.set(base + ".amount", "4.00");
        yaml.set(base + ".state", ShopSaleLedger.State.PREPARED.name());
        yaml.set(base + ".lines", lines);
        return yaml;
    }

    @Test
    void purchaseAndSaleLedgersRejectNonCanonicalUuidIdentifiers() throws Exception {
        UUID owner = UUID.randomUUID();
        String malformed = "------------------------------------";
        ShopOrderLedger orders = new ShopOrderLedger(temporaryDirectory.resolve("strict-orders.yml"));
        ShopSaleLedger sales = new ShopSaleLedger(temporaryDirectory.resolve("strict-sales.yml"));

        assertThrows(IllegalArgumentException.class, () -> orders.create(malformed, owner,
                "shop:" + malformed, BigDecimal.ONE, new ItemStack(Material.IRON_INGOT)));
        assertThrows(IllegalArgumentException.class, () -> sales.create(malformed, owner,
                "market:sell:" + malformed, BigDecimal.ONE,
                List.of(new ShopSaleLedger.Line(0, new ItemStack(Material.OAK_LOG), 1))));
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
