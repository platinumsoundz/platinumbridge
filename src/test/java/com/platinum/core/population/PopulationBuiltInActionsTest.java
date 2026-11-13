package com.platinum.core.population;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PopulationBuiltInActionsTest {
    @Test
    void registersOnlyReadOnlyFriendlyGuideActions() {
        PopulationActionRegistry registry = new PopulationActionRegistry();
        PopulationBuiltInActions.registerGuideActions(registry);
        registry.freeze();

        assertEquals(4, registry.snapshot().size());
        assertTrue(registry.find("guide.welcome").isPresent());
        assertFalse(registry.find("guide.welcome").orElseThrow().mutatesWorld());
        assertEquals(Set.of(PopulationNpcIdentity.Role.FRIENDLY),
                registry.find("guide.quests").orElseThrow().allowedRoles());
    }

    @Test
    void guideActionReturnsBoundedHelpText() {
        PopulationActionRegistry registry = new PopulationActionRegistry();
        PopulationBuiltInActions.registerGuideActions(registry);
        registry.freeze();
        PopulationNpcIdentity npc = new PopulationNpcIdentity(UUID.randomUUID(),
                PopulationNpcIdentity.Role.FRIENDLY, "village", "Guide",
                new PopulationNpcIdentity.Home("minecraft:overworld", 0, 64, 0));
        var context = new PopulationActionContext(UUID.randomUUID(), npc, null, false, false);

        var result = registry.execute("guide.welcome", context, (actor, permission) -> true);

        assertEquals(PopulationActionResult.Status.SUCCESS, result.status());
        assertTrue(result.message().contains("Welcome"));
    }
}
