package com.platinum.core.population;

import java.util.Set;

/** Small, read-only starter services for friendly guide inhabitants. */
public final class PopulationBuiltInActions {
    private PopulationBuiltInActions() { }

    public static void registerGuideActions(PopulationActionRegistry registry) {
        registry.register(new PopulationActionDefinition(
                "guide.welcome", "platinum.population.action.guide.welcome",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                        context.npc().displayName() + ": Welcome! I can explain quests, exploration and expeditions.")));
        registry.register(new PopulationActionDefinition(
                "guide.quests", "platinum.population.action.guide.quests",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                        "Open the Nether Star and choose Activity Board. Accept a quest to track its objective and reward.")));
        registry.register(new PopulationActionDefinition(
                "guide.exploration", "platinum.population.action.guide.exploration",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                        "Explore new biomes, record discoveries and return to safe, claimed areas before travelling farther.")));
        registry.register(new PopulationActionDefinition(
                "guide.dungeons", "platinum.population.action.guide.dungeons",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                        "The Activity Board lists cooperative expeditions. Bring your party and complete every wave before the session expires.")));
    }
}
