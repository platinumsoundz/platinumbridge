package com.platinum.core.sleeve;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SleeveLoadoutServiceTest {

    @Test
    void supportsOneEquippedSleeveWithPassiveAndActiveCapabilities() {
        SleeveRegistry registry = new SleeveRegistry();
        SleeveDefinition first = new SleeveDefinition(
                SleeveIds.SLEEVE_1, "First approved Sleeve", "",
                Map.of("defence", 2.0D), Set.of("sleeve.guard"));
        SleeveDefinition second = new SleeveDefinition(
                SleeveIds.SLEEVE_2, "Second approved Sleeve", "",
                Map.of("movement.speed", 0.1D), Set.of("sleeve.dash"));
        registry.register(first);
        registry.register(second);

        SleeveLoadoutService service = new SleeveLoadoutService(registry);
        UUID player = UUID.randomUUID();

        service.equip(player, SleeveIds.SLEEVE_1);
        assertEquals(first, service.equippedDefinition(player).orElseThrow());
        assertEquals(Map.of("defence", 2.0D), service.activePassiveModifiers(player));
        assertTrue(service.mayActivate(player, "sleeve.guard"));
        assertFalse(service.mayActivate(player, "sleeve.dash"));

        service.equip(player, SleeveIds.SLEEVE_2);
        assertEquals(second, service.equippedDefinition(player).orElseThrow());
        assertTrue(service.mayActivate(player, "sleeve.dash"));
        assertFalse(service.mayActivate(player, "sleeve.guard"));

        assertEquals(SleeveIds.SLEEVE_2, service.unequip(player).orElseThrow());
        assertTrue(service.equippedDefinition(player).isEmpty());
        assertEquals(Map.of(), service.activePassiveModifiers(player));
    }

    @Test
    void refusesToEquipAnUnregisteredSleeve() {
        SleeveLoadoutService service = new SleeveLoadoutService(new SleeveRegistry());

        assertThrows(IllegalArgumentException.class,
                () -> service.equip(UUID.randomUUID(), SleeveIds.SLEEVE_1));
    }
}
