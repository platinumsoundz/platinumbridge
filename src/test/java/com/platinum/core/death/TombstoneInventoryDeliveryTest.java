package com.platinum.core.death;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneInventoryDeliveryTest {
    @BeforeEach void setUp() { MockBukkit.mock(); }
    @AfterEach void tearDown() { if (MockBukkit.isMocked()) MockBukkit.unmock(); }

    @Test
    void deliversClonesAndAcceptsOnlyAnEmptyLeftoverMap() {
        ItemStack durable = new ItemStack(Material.DIAMOND, 3);
        AtomicBoolean invoked = new AtomicBoolean();

        boolean delivered = TombstoneInventoryDelivery.deliver(items -> {
            invoked.set(true);
            assertEquals(1, items.length);
            assertEquals(3, items[0].getAmount());
            items[0].setAmount(1);
            return Map.of();
        }, List.of(durable));

        assertTrue(invoked.get());
        assertTrue(delivered);
        assertEquals(3, durable.getAmount(), "the durable pending snapshot must not be mutated");
    }

    @Test
    void treatsAnyLeftoverAsAnUncertainDelivery() {
        ItemStack durable = new ItemStack(Material.EMERALD, 2);

        boolean delivered = TombstoneInventoryDelivery.deliver(items ->
                Map.of(0, items[0]), List.of(durable));

        assertFalse(delivered);
        assertEquals(2, durable.getAmount());
    }

    @Test
    void treatsNullInsertionResultAsUncertain() {
        assertFalse(TombstoneInventoryDelivery.deliver(items -> null,
                List.of(new ItemStack(Material.DIAMOND, 1))));
    }

    @Test
    void doesNotInvokeInventoryForAnEmptyPayload() {
        AtomicBoolean invoked = new AtomicBoolean();

        assertTrue(TombstoneInventoryDelivery.deliver(items -> {
            invoked.set(true);
            return Map.of();
        }, List.of()));
        assertFalse(invoked.get());
    }

    @Test
    void preservesInsertionFailureForClaimFlowToClassifyAsUncertain() {
        assertThrows(IllegalStateException.class, () ->
                TombstoneInventoryDelivery.deliver(items -> {
                    throw new IllegalStateException("injected inventory failure");
                }, List.of(new ItemStack(Material.DIAMOND, 1))));
    }
}
