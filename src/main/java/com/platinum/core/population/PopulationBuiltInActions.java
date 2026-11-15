package com.platinum.core.population;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.platinum.Platinum;
import com.platinum.core.adventure.CompanionAcquisitionEvidence;
import com.platinum.core.adventure.CompanionAcquisitionSource;
import com.platinum.core.adventure.CompanionAcquisitionService;
import com.platinum.core.quest.QuestService;

/** Safe, first-party services exposed through registered friendly NPC actions. */
public final class PopulationBuiltInActions {
    private static final List<String> QUEST_IDS = List.of(
            "gather_wood", "monster_hunter", "angler", "mine_ore", "craft_item",
            "explore_biome", "complete_dungeon", "event_participant", "interact_npc",
            "survive_night", "archaeology", "treasure_hunter", "deliver_item");
    private static final List<String> COMPANION_FAMILIES = List.of("wolf", "cat", "horse", "parrot");

    private PopulationBuiltInActions() { }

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

    public static void registerQuestActions(PopulationActionRegistry registry, Platinum plugin) {
        registry.register(new PopulationActionDefinition(
                "quest.board", "platinum.population.action.quest.board",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> showQuestBoard(plugin, context.actorId())));
        for (String questId : QUEST_IDS) {
            registry.register(new PopulationActionDefinition(
                    "quest.accept." + questId, "platinum.population.action.quest.accept." + questId,
                    Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                    context -> acceptQuest(plugin, context.actorId(), questId)));
        }
    }

    public static void registerEconomyActions(PopulationActionRegistry registry, Platinum plugin) {
        registry.register(new PopulationActionDefinition(
                "banker.balance", "platinum.population.action.banker.balance",
                Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                context -> showBalance(plugin, context.actorId())));
    }

    public static void registerRescueActions(PopulationActionRegistry registry, Platinum plugin) {
        for (String family : COMPANION_FAMILIES) {
            registry.register(new PopulationActionDefinition(
                    "companion.rescue.begin." + family,
                    "platinum.population.action.companion.rescue.begin." + family,
                    Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                    context -> beginRescue(plugin, context, family)));
            registry.register(new PopulationActionDefinition(
                    "companion.rescue.claim." + family,
                    "platinum.population.action.companion.rescue.claim." + family,
                    Set.of(PopulationNpcIdentity.Role.FRIENDLY), false, false,
                    context -> claimRescue(plugin, context, family)));
        }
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
        return acquisitionResult(adventure.acquireCompanion(player, catalogueId, evidence), catalogueId);
    }

    private static PopulationActionResult beginRescue(Platinum plugin,
                                                       PopulationActionContext context, String family) {
        Player player = Bukkit.getPlayer(context.actorId());
        if (plugin == null || player == null || context.runtimeEntityId() == null
                || !rescuePrerequisiteMet(plugin, player)) {
            return PopulationActionResult.denied("Complete the Village Protector quest before starting a companion rescue.");
        }
        var adventure = plugin.getAdventureModule();
        if (adventure == null || adventure.companionRoster(player).stream()
                .anyMatch(companion -> companion.catalogueId().equals(family))) {
            return PopulationActionResult.denied("You already own this companion family.");
        }
        String encounterId = rescueEncounterId(context.npc().npcId(), family);
        if (adventure.beginTrustedCompanionRescue(player, encounterId, family).isEmpty()) {
            return PopulationActionResult.denied("A rescue is already active, unavailable, or your stable already contains this companion.");
        }
        return new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                "Your Village Protector completion unlocked a 15-minute " + family
                        + " companion rescue claim. Return to this inhabitant and choose Claim Rescue.");
    }

    private static PopulationActionResult claimRescue(Platinum plugin,
                                                       PopulationActionContext context, String family) {
        Player player = Bukkit.getPlayer(context.actorId());
        if (plugin == null || player == null || context.runtimeEntityId() == null
                || !rescuePrerequisiteMet(plugin, player)) {
            return PopulationActionResult.denied("Your rescue eligibility could not be verified.");
        }
        var adventure = plugin.getAdventureModule();
        if (adventure == null) return PopulationActionResult.denied("Companion rescue is unavailable.");
        CompanionAcquisitionService.Result result = adventure.completeTrustedCompanionRescue(
                player, rescueEncounterId(context.npc().npcId(), family), family);
        return acquisitionResult(result, family);
    }

    private static String rescueEncounterId(UUID npcId, String family) {
        UUID stable = UUID.nameUUIDFromBytes((npcId + ":" + family)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "r:" + stable;
    }

    private static boolean rescuePrerequisiteMet(Platinum plugin, Player player) {
        if (plugin == null || player == null
                || !plugin.getConfig().getBoolean("core.quests.enabled", true)
                || !plugin.getConfig().getBoolean("core.adventure.enabled", false)
                || !plugin.getConfig().getBoolean("core.adventure.pets.enabled", false)) return false;
        try {
            return plugin.getQuestModule().service().states(player).stream()
                    .anyMatch(state -> state.quest().id().equals("monster_hunter") && state.completed());
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private static PopulationActionResult acquisitionResult(CompanionAcquisitionService.Result result,
                                                              String family) {
        return switch (result) {
            case GRANTED -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "You rescued/recruited a " + family + " companion. It is waiting in your stable.");
            case ALREADY_GRANTED -> new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "This companion rescue has already been claimed.");
            case ALREADY_OWNED -> PopulationActionResult.denied("You already own this companion family.");
            case OWNERSHIP_LIMIT -> PopulationActionResult.denied("Your companion ownership limit has been reached.");
            case INVALID_EVIDENCE, UNSUPPORTED_SOURCE, SAVE_FAILED ->
                    new PopulationActionResult(PopulationActionResult.Status.FAILED,
                            "The companion could not be granted safely. Your stable was not changed.");
        };
    }

    private static PopulationActionResult showQuestBoard(Platinum plugin, UUID actorId) {
        Player player = Bukkit.getPlayer(actorId);
        if (plugin == null || player == null || !plugin.getConfig().getBoolean("core.quests.enabled", true)) {
            return PopulationActionResult.denied("The quest board is currently unavailable.");
        }
        try {
            List<QuestService.QuestState> states = plugin.getQuestModule().service().states(player);
            long available = states.stream().filter(state -> state.available()
                    && !state.accepted() && !state.completed()).count();
            long active = states.stream().filter(state -> state.accepted() && !state.completed()).count();
            return new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "Quest board: " + available + " available and " + active + " active. Choose an Accept Quest entry.");
        } catch (RuntimeException unavailable) {
            return new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "The quest board could not be read safely.");
        }
    }

    private static PopulationActionResult acceptQuest(Platinum plugin, UUID actorId, String questId) {
        Player player = Bukkit.getPlayer(actorId);
        if (plugin == null || player == null || !plugin.getConfig().getBoolean("core.quests.enabled", true)) {
            return PopulationActionResult.denied("Quest acceptance is currently unavailable.");
        }
        try {
            QuestService service = plugin.getQuestModule().service();
            QuestService.QuestState state = service.states(player).stream()
                    .filter(candidate -> candidate.quest().id().equals(questId)).findFirst().orElse(null);
            if (state == null || !state.available() || state.accepted() || state.completed()) {
                return PopulationActionResult.denied("That quest is not currently available.");
            }
            return service.accept(player, questId)
                    ? new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "Quest accepted: " + state.quest().title() + ".")
                    : new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "The quest could not be accepted. Your profile was not changed.");
        } catch (RuntimeException unavailable) {
            return new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "Quest acceptance could not be completed safely.");
        }
    }

    private static PopulationActionResult showBalance(Platinum plugin, UUID actorId) {
        Player player = Bukkit.getPlayer(actorId);
        if (plugin == null || player == null || !plugin.getConfig().getBoolean("core.economy.enabled", true)) {
            return PopulationActionResult.denied("The Platinum bank is currently unavailable.");
        }
        try {
            BigDecimal balance = plugin.getEconomyModule().service().balance(actorId);
            if (balance == null) return PopulationActionResult.denied("Your Platinum account is unavailable.");
            return new PopulationActionResult(PopulationActionResult.Status.SUCCESS,
                    "Your Platinum balance is " + balance.toPlainString() + ". This service is read-only.");
        } catch (RuntimeException unavailable) {
            return new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "Your balance could not be read safely.");
        }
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
