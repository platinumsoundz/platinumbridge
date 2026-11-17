package com.platinum.core.shop;

import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ShopScopedLedgerTest {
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

    @TempDir
    Path directory;

    @Test
    void ordersAndSalesAreSeparatedBetweenLiveAndTestSessions() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID session = UUID.randomUUID();
        ItemStack item = new ItemStack(Material.DIAMOND);

        ShopOrderLedger testOrders = new ShopOrderLedger(TestModeStoragePaths.resolve(
                directory, TestModeStorageScope.test(session), "shop/purchases.yml"));
        ShopOrderLedger liveOrders = new ShopOrderLedger(TestModeStoragePaths.resolve(
                directory, TestModeStorageScope.live(), "shop/purchases.yml"));
        ShopOrderLedger otherOrders = new ShopOrderLedger(TestModeStoragePaths.resolve(
                directory, TestModeStorageScope.test(UUID.randomUUID()), "shop/purchases.yml"));

        String orderId = UUID.randomUUID().toString();
        testOrders.create(orderId, owner, "test-transaction",
                new BigDecimal("5.00"), item);

        assertEquals(1, testOrders.ordersFor(owner).size());
        assertTrue(liveOrders.ordersFor(owner).isEmpty());
        assertTrue(otherOrders.ordersFor(owner).isEmpty());

        ShopSaleLedger testSales = new ShopSaleLedger(TestModeStoragePaths.resolve(
                directory, TestModeStorageScope.test(session), "shop/sales.yml"));
        ShopSaleLedger liveSales = new ShopSaleLedger(TestModeStoragePaths.resolve(
                directory, TestModeStorageScope.live(), "shop/sales.yml"));
        ShopSaleLedger otherSales = new ShopSaleLedger(TestModeStoragePaths.resolve(
                directory, TestModeStorageScope.test(UUID.randomUUID()), "shop/sales.yml"));

        String saleId = UUID.randomUUID().toString();
        testSales.create(saleId, owner, "test-sale-transaction",
                new BigDecimal("2.00"), List.of(new ShopSaleLedger.Line(0, item, 1)));

        assertEquals(1, testSales.salesFor(owner).size());
        assertTrue(liveSales.salesFor(owner).isEmpty());
        assertTrue(otherSales.salesFor(owner).isEmpty());
        assertTrue(Files.exists(directory.resolve("test-" + session)
                .resolve("shop").resolve("purchases.yml")));
        assertTrue(Files.exists(directory.resolve("test-" + session)
                .resolve("shop").resolve("sales.yml")));
    }
}
