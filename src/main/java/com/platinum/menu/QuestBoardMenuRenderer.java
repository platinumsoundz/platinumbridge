package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Presentation-only layout for the combined quest, challenge and dungeon activity board. */
public final class QuestBoardMenuRenderer {

    private static final int[] QUEST_SLOTS = {10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22, 23};
    private static final int[] CHALLENGE_SLOTS = {
            24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36,
            37, 38, 39, 44, 45, 46, 47, 48, 50, 51, 52, 53
    };

    private QuestBoardMenuRenderer() { }

    public static int[] questSlots() { return QUEST_SLOTS.clone(); }
    public static int[] challengeSlots() { return CHALLENGE_SLOTS.clone(); }

    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");

        for (int index = 0; index < snapshot.quests().size(); index++) {
            QuestEntry quest = snapshot.quests().get(index);
            inventory.setItem(QUEST_SLOTS[index], context.button(
                    quest.completed() ? Material.LIME_DYE : quest.icon(),
                    context.legacy(NamedTextColor.GOLD, "") + quest.title(),
                    quest.description(),
                    "Progress: " + quest.progress() + "/" + quest.target(),
                    "Reward: " + quest.rewardXp() + " Platinum XP",
                    quest.status(),
                    quest.actionHint()));
        }

        for (int index = 0; index < snapshot.challenges().size(); index++) {
            ChallengeEntry challenge = snapshot.challenges().get(index);
            inventory.setItem(CHALLENGE_SLOTS[index], context.button(
                    challenge.completed() ? Material.LIME_DYE : challenge.icon(),
                    context.legacy(NamedTextColor.AQUA, "") + challenge.title(),
                    challenge.description(),
                    "Progress: " + challenge.progress() + "/" + challenge.target(),
                    "Reward: " + challenge.rewardXp() + " Platinum XP",
                    challenge.completed() ? "COMPLETED" : "ACTIVE"));
        }

        inventory.setItem(40, context.button(Material.COMPASS,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Activity Overview",
                "Active job: " + snapshot.activeProfession(),
                "Active quests: " + snapshot.activeQuests(),
                "Completed quests: " + snapshot.completedQuests(),
                "Active rotating challenges: " + snapshot.activeChallenges(),
                "Dungeon lobbies/runs: " + snapshot.activeDungeonRuns(),
                "World-event contributions advance your Community Spirit quest.",
                "Guild goals share progress from the same objective events; view Community Hub for guild details.",
                "Crypt and arena wave challenges are available below.",
                "Runs use safe loaded ground only; no dungeon map is generated or blocks changed."));
        inventory.setItem(41, context.button(
                snapshot.cryptEnabled() ? Material.COBWEB : Material.GRAY_STAINED_GLASS_PANE,
                (snapshot.cryptEnabled()
                        ? context.legacy(NamedTextColor.GOLD, "")
                        : context.legacy(NamedTextColor.GRAY, "")) + "Expedition • Forgotten Crypt",
                snapshot.cryptEnabled()
                        ? "Three cooperative enemy waves."
                        : "Disabled until disposable staging acceptance.",
                "Create a public lobby or invite nearby players to a private lobby.",
                "Uses already-loaded safe ground; no blocks or terrain are changed."));
        inventory.setItem(42, context.button(
                snapshot.arenaEnabled() ? Material.IRON_SWORD : Material.GRAY_STAINED_GLASS_PANE,
                (snapshot.arenaEnabled()
                        ? context.legacy(NamedTextColor.RED, "")
                        : context.legacy(NamedTextColor.GRAY, "")) + "Arena Trial",
                snapshot.arenaEnabled()
                        ? "Three cooperative enemy waves with an alternate enemy mix."
                        : "Disabled until its parent dungeon feature and arena gate are enabled.",
                "Create a public lobby or invite nearby players to a private lobby.",
                "Uses already-loaded safe ground; no blocks or terrain are changed."));
        inventory.setItem(43, context.button(Material.NETHER_STAR,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Achievements",
                "View your unlocked milestones."));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back"));
    }

    public record Snapshot(List<QuestEntry> quests, List<ChallengeEntry> challenges,
                           long activeQuests, long completedQuests, long activeChallenges,
                           int activeDungeonRuns, String activeProfession,
                           boolean cryptEnabled, boolean arenaEnabled) {
        public Snapshot {
            quests = List.copyOf(Objects.requireNonNull(quests, "quests"));
            challenges = List.copyOf(Objects.requireNonNull(challenges, "challenges"));
            if (quests.size() > QUEST_SLOTS.length || challenges.size() > CHALLENGE_SLOTS.length) {
                throw new IllegalArgumentException("activity entries exceed their display capacity");
            }
            if (activeQuests < 0 || completedQuests < 0 || activeChallenges < 0 || activeDungeonRuns < 0) {
                throw new IllegalArgumentException("activity counts cannot be negative");
            }
            if (activeProfession == null || activeProfession.isBlank()) {
                throw new IllegalArgumentException("active profession display is required");
            }
            if (arenaEnabled && !cryptEnabled) {
                throw new IllegalArgumentException("arena cannot be enabled while the parent crypt is disabled");
            }
        }
    }

    public record QuestEntry(Material icon, String title, String description, long progress,
                             long target, long rewardXp, boolean completed, String status,
                             String actionHint) {
        public QuestEntry {
            Objects.requireNonNull(icon, "icon");
            requireText(title, "title");
            Objects.requireNonNull(description, "description");
            requireText(status, "status");
            requireText(actionHint, "actionHint");
            validateProgress(progress, target, rewardXp);
        }
    }

    public record ChallengeEntry(Material icon, String title, String description, long progress,
                                 long target, long rewardXp, boolean completed) {
        public ChallengeEntry {
            Objects.requireNonNull(icon, "icon");
            requireText(title, "title");
            Objects.requireNonNull(description, "description");
            validateProgress(progress, target, rewardXp);
        }
    }

    private static void validateProgress(long progress, long target, long rewardXp) {
        if (progress < 0 || target < 0 || rewardXp < 0) {
            throw new IllegalArgumentException("progress, target and reward values cannot be negative");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
