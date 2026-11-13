package com.platinum.core.population;

import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import com.platinum.Platinum;
import com.platinum.core.adventure.CompanionAcquisitionEvidence;
import com.platinum.core.adventure.CompanionAcquisitionSource;
import com.platinum.core.adventure.CompanionAcquisitionService;

/** Small, read-only starter services for friendly guide inhabitants. */
public final class PopulationBuiltInActions {
    private PopulationBuiltInActions() { }


    /** Registers explicit friendly-NPC recruitment actions backed by the player's durable companion profile. */
    public static void registerRecruitmentActions(PopulationActionRegistry registry, Platinum plugin) {
        registry.register(new PopulationActionDefinition(
                "companion.recruit.wolf", "platinum.population.action.companion.recruit.wolf",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> recruit(plugin, context, "wolf")));
        registry.register(new PopulationActionDefinition(
                "companion.recruit.horse", "platinum.population.action.companion.recruit.horse",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> recruit(plugin, context, "horse")));
    }

    private static PopulationActionResult recruit(Platinum plugin, PopulationActionContext context,
                                                   String catalogueId) {
        if (plugin == null || context.runtimeEntityId() == null
                || context.npc().role() != PopulationNpcIdentity.Role.FRIENDLY) {
            return PopulationActionResult.denied("This inhabitant cannot recruit companions.");
        }
        if (!plugin.getConfig().getBoolean("core.adventure.enabled", false)
                || !plugin.getConfig().getBoolean("core.adventure.pets.enabled", false)
                || plugin.getAdventureModule() == null) {
            return PopulationActionResult.denied("Companion recruitment is currently disabled.");
        }
        Player player = Bukkit.getPlayer(context.actorId());
        if (player == null) return PopulationActionResult.denied("You must be online to recruit a companion.");
        CompanionAcquisitionEvidence evidence;
        try {
            evidence = new CompanionAcquisitionEvidence(CompanionAcquisitionSource.RECRUITMENT,
                    "npc-recruit:" + context.npc().npcId() + ":" + catalogueId,
                    context.npc().npcId().toString(), System.currentTimeMillis());
        } catch (IllegalArgumentException invalid) {
            return new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "Recruitment evidence could not be created safely.");
        }
        var adventure = plugin.getAdventureModule();
        if (!adventure.recordTrustedCompanionEvidence(player, evidence)) {
            return new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "Recruitment proof could not be saved. Please try again later.");
        }
        CompanionAcquisitionService.Result result =
                adventure.acquireCompanion(player, catalogueId, evidence);
        return switch (result) {
            case GRANTED -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "You recruited a " + catalogueId + " companion. It is waiting in your stable.");
            case ALREADY_GRANTED -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "You have already used this inhabitant's recruitment offer.");
            case ALREADY_OWNED -> PopulationActionResult.denied("You already own this companion family.");
            case OWNERSHIP_LIMIT -> PopulationActionResult.denied("Your companion ownership limit has been reached.");
            case INVALID_EVIDENCE, UNSUPPORTED_SOURCE, SAVE_FAILED ->
                    new PopulationActionResult(PopulationActionResult.Status.FAILED,
                            "Recruitment could not be completed safely. Your companion record was not granted.");
        };
    }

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
