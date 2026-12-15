package com.platinum.core.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AbilityDefinitionTest {

    @Test
    void normalizesStableAbilityId() {
        AbilityDefinition definition = new AbilityDefinition(
                "Movement.DoubleJump", 500, null, player -> true, player -> { });

        assertEquals("movement.doublejump", definition.id());
        assertEquals(500L, definition.cooldownMillis());
    }

    @Test
    void rejectsNegativeCooldown() {
        assertThrows(IllegalArgumentException.class, () ->
                new AbilityDefinition("movement.jump", -1, null, player -> true, player -> { }));
    }

    @Test
    void rejectsInvalidAbilityId() {
        assertThrows(IllegalArgumentException.class, () ->
                new AbilityDefinition("movement jump", 0, null, player -> true, player -> { }));
    }
}
