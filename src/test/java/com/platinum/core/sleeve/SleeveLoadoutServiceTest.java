package com.platinum.core.sleeve;

import com.platinum.core.profile.PlayerProfile;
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
                Map.of("defence", 2.0D), Set.of("sleeve.guard"), true);
        SleeveDefinition second = new SleeveDefinition(
                SleeveIds.SLEEVE_2, "Second approved Sleeve", "",
                Map.of("movement.speed", 0.1D), Set.of("sleeve.dash"), true);
        registry.register(first);
        registry.register(second);

        SleeveLoadoutService service = new SleeveLoadoutService(registry);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        service.grant(profile, SleeveIds.SLEEVE_1);
        service.grant(profile, SleeveIds.SLEEVE_2);

        service.equip(profile, SleeveIds.SLEEVE_1);
        assertEquals(first, service.equippedDefinition(profile).orElseThrow());
        assertEquals(Map.of("defence", 2.0D), service.activePassiveModifiers(profile));
        assertTrue(service.mayActivate(profile, "sleeve.guard"));
        assertFalse(service.mayActivate(profile, "sleeve.dash"));

        service.equip(profile, SleeveIds.SLEEVE_2);
        assertEquals(second, service.equippedDefinition(profile).orElseThrow());
        assertTrue(service.mayActivate(profile, "sleeve.dash"));
        assertFalse(service.mayActivate(profile, "sleeve.guard"));

        assertEquals(SleeveIds.SLEEVE_2, service.unequip(profile).orElseThrow());
        assertTrue(service.equippedDefinition(profile).isEmpty());
        assertEquals(Map.of(), service.activePassiveModifiers(profile));
    }

    @Test
    void refusesToEquipAnUnregisteredSleeve() {
        SleeveLoadoutService service = new SleeveLoadoutService(new SleeveRegistry());
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        profile.unlockSleeve(SleeveIds.SLEEVE_1);

        assertThrows(IllegalArgumentException.class,
                () -> service.equip(profile, SleeveIds.SLEEVE_1));
    }

    @Test
    void refusesToEquipSleevesThePlayerDoesNotOwn() {
        SleeveRegistry registry = new SleeveRegistry();
        registry.register(new SleeveDefinition(
                SleeveIds.SLEEVE_1, "Approved Sleeve", "", Map.of(), Set.of(), true));
        SleeveLoadoutService service = new SleeveLoadoutService(registry);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());

        assertThrows(IllegalStateException.class,
                () -> service.equip(profile, SleeveIds.SLEEVE_1));
    }

    @Test
    void revokingAnEquippedSleeveAlsoUnequipsIt() {
        SleeveRegistry registry = new SleeveRegistry();
        registry.register(new SleeveDefinition(
                SleeveIds.SLEEVE_1, "Approved Sleeve", "", Map.of(), Set.of(), true));
        SleeveLoadoutService service = new SleeveLoadoutService(registry);
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID());
        service.grant(profile, SleeveIds.SLEEVE_1);
        service.equip(profile, SleeveIds.SLEEVE_1);

        service.revoke(profile, SleeveIds.SLEEVE_1);

        assertFalse(profile.hasSleeve(SleeveIds.SLEEVE_1));
        assertTrue(profile.equippedSleeve().isEmpty());
    }
}
