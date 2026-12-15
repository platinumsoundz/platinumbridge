package com.platinum.core.admin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettingDefinitionTest {

    @Test
    void normalizesStableSettingIds() {
        SettingDefinition<Integer> definition = new SettingDefinition<>(
                "Combat.Damage.Multiplier", Integer.class, 2,
                value -> value >= 1 && value <= 10, false, "Damage multiplier");

        assertEquals("combat.damage.multiplier", definition.id());
    }

    @Test
    void rejectsInvalidDefaultsAndIds() {
        assertThrows(IllegalArgumentException.class, () -> new SettingDefinition<>(
                "combat multiplier", Integer.class, 2,
                value -> value >= 1 && value <= 10, false, "Invalid ID"));

        assertThrows(IllegalArgumentException.class, () -> new SettingDefinition<>(
                "combat.multiplier", Integer.class, 20,
                value -> value >= 1 && value <= 10, false, "Out of range"));
    }
}
