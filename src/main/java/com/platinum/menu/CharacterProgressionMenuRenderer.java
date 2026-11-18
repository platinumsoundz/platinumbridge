package com.platinum.menu;

import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.SkillProgressionService;
import com.platinum.core.profession.ProfessionProgressionService;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Presentation-only renderers for the Skills and Professions screens.
 *
 * <p>Menu ownership, availability checks, profile lookup, navigation, click handling,
 * active-job changes and persistence remain in {@link PlatinumMenu}.</p>
 */
public final class CharacterProgressionMenuRenderer {

    private CharacterProgressionMenuRenderer() { }

    public static void renderSkills(Player player, PlayerProfile profile,
                                    SkillProgressionService service, boolean masteryAvailable,
                                    int returnTarget, Context context) {
        Inventory inventory = context.skillsInventory(returnTarget);
        inventory.setItem(4, context.button(Material.ENCHANTED_BOOK,
                context.legacy(NamedTextColor.AQUA, "") + "Skill Progress",
                "Each skill has its own level and XP track.",
                "Jobs & Professions is a separate main-menu destination."));
        int[] slots = CharacterSkillsMenuComponent.skillSlots();
        int index = 0;
        for (CharacterSkillsMenuComponent.SkillCard skill : CharacterSkillsMenuComponent.skills(service, profile)) {
            if (index >= slots.length) break;
            inventory.setItem(slots[index++], context.button(context.skillIcon(skill.id()),
                    context.legacy(NamedTextColor.GOLD, "") + skill.displayName(),
                    context.legacy(NamedTextColor.GRAY, "") + skill.category().name(),
                    context.legacy(NamedTextColor.GRAY, "") + "Level " + skill.level(),
                    context.legacy(NamedTextColor.GRAY, "") + "Total XP: " + skill.totalExperience(),
                    context.progressBar(skill.percentComplete()),
                    skill.maximumLevelReached() ? context.legacy(NamedTextColor.GREEN, "") + "Maximum level"
                            : context.legacy(NamedTextColor.YELLOW, "").toString()
                                    + skill.experienceRemaining() + " XP to next level",
                    context.legacy(NamedTextColor.AQUA, "") + "Click for skill details"));
        }
        inventory.setItem(25, context.button(
                masteryAvailable ? Material.NETHERITE_SWORD : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(masteryAvailable ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.GRAY, "")
                        + "Equipment Mastery",
                "Track the individual XP and levels of your tools, weapons and armour.",
                "Choose permanent enchantment rewards at mastery levels 5 and 10.",
                masteryAvailable ? "Click to inspect your equipped gear."
                        : "Equipment Mastery is currently unavailable."));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                returnTarget == 2 ? "Return to Character."
                        : returnTarget == 1 ? "Return to your profile."
                        : "Return to Skills & Progression."));
        player.openInventory(inventory);
    }

    public static void renderSkillDetail(Player player, PlayerProfile profile,
                                         SkillProgressionService service, String skillId,
                                         int returnTarget, Context context) {
        CharacterSkillsMenuComponent.SkillDetail detail =
                CharacterSkillsMenuComponent.detail(service, profile, skillId);
        CharacterSkillsMenuComponent.SkillCard snapshot = detail.progress();
        Inventory inventory = context.skillDetailInventory(returnTarget, skillId, snapshot.displayName());
        List<String> details = new ArrayList<>();
        String categoryName = switch (snapshot.category()) {
            case COMBAT -> "Combat";
            case GATHERING -> "Gathering";
            case CRAFTING -> "Crafting";
            case MOVEMENT -> "Movement";
            case GENERAL -> "General";
        };
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Category: " + categoryName);
        details.add(context.legacy(NamedTextColor.GRAY, "") + "XP curve: " + detail.baseXpPerLevel()
                + " base + " + detail.incrementPerLevel() + " per level");
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Maximum level: " + detail.maximumLevel());
        if (!detail.linkedAttributes().isEmpty()) {
            details.add(context.legacy(NamedTextColor.AQUA, "") + "Linked attributes: "
                    + detail.linkedAttributes().stream().sorted()
                    .map(com.platinum.core.profile.CharacterBuildDisplayLabels::attributeName)
                    .collect(java.util.stream.Collectors.joining(", ")));
        }
        if (!detail.attributeBonusesPerLevel().isEmpty()) {
            details.add(context.legacy(NamedTextColor.AQUA, "")
                    + "Character bonuses earned per level after level 1:");
            detail.attributeBonusesPerLevel().entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> details.add(context.legacy(NamedTextColor.GRAY, "")
                            + com.platinum.core.profile.CharacterBuildDisplayLabels.attributeName(entry.getKey())
                            + ": +" + String.format(java.util.Locale.ROOT, "%.3f", entry.getValue())));
        }
        if (!detail.rewardSourceIds().isEmpty()) {
            details.add(context.legacy(NamedTextColor.AQUA, "") + "How to earn this skill XP:");
            detail.rewardSourceIds().stream().sorted().forEach(source ->
                    details.add(context.legacy(NamedTextColor.GRAY, "") + "• "
                            + com.platinum.core.profile.SkillRewardSourceLabels.describe(source)));
        }
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Current level: " + snapshot.level());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Total skill XP: " + snapshot.totalExperience());
        details.add(context.legacy(NamedTextColor.GRAY, "") + context.progressBar(snapshot.percentComplete()));
        details.add(snapshot.maximumLevelReached()
                ? context.legacy(NamedTextColor.GREEN, "") + "Maximum level reached"
                : context.legacy(NamedTextColor.YELLOW, "").toString()
                        + snapshot.experienceRemaining() + " XP to next level");
        details.add(context.legacy(NamedTextColor.GRAY, "")
                + "Skill XP is awarded by supported gameplay actions.");
        inventory.setItem(13, context.button(Material.EXPERIENCE_BOTTLE,
                context.legacy(NamedTextColor.GOLD, "") + "Skill Progress",
                details.toArray(String[]::new)));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back", "Return to all skills."));
        player.openInventory(inventory);
    }

    public static void renderProfessions(Player player, PlayerProfile profile,
                                         ProfessionProgressionService service,
                                         List<CharacterSkillsMenuComponent.ProfessionCard> professions,
                                         String activeJob, boolean requireActiveJob,
                                         Map<String, Double> payouts, Map<String, Double> dailyCaps,
                                         int returnTarget, Context context) {
        Inventory inventory = context.professionsInventory(returnTarget);
        inventory.setItem(4, context.button(Material.ANVIL,
                context.legacy(NamedTextColor.GREEN, "") + "Your Active Job: "
                        + (activeJob.isEmpty() ? "None"
                        : com.platinum.core.profession.ProfessionProgressionLabels.displayName(activeJob)),
                requireActiveJob ? "Cash rewards require your selected active job."
                        : "Cash rewards are automatic; you do not need to select a job.",
                "Selecting one job gives it a 25% profession XP bonus.",
                "Only one active job can be selected at a time.",
                "Your profession levels and XP are kept when changing jobs."));
        int[] slots = CharacterSkillsMenuComponent.professionSlots();
        int index = 0;
        for (CharacterSkillsMenuComponent.ProfessionCard profession : professions) {
            if (index >= slots.length) break;
            boolean active = profession.id().equals(activeJob);
            inventory.setItem(slots[index++], context.button(context.professionIcon(profession.id()),
                    (active ? context.legacy(NamedTextColor.GREEN, "")
                            : context.legacy(NamedTextColor.GOLD, ""))
                            + com.platinum.core.profession.ProfessionProgressionLabels.displayName(profession.id()),
                    active ? context.legacy(NamedTextColor.GREEN, "") + "Selected active job"
                            : context.legacy(NamedTextColor.YELLOW, "") + "Click to select as your active job",
                    context.legacy(NamedTextColor.GRAY, "") + "How to earn XP: "
                            + com.platinum.core.profession.ProfessionProgressionLabels.activity(profession.id()),
                    context.legacy(NamedTextColor.GRAY, "") + "Level " + profession.level(),
                    context.legacy(NamedTextColor.GRAY, "") + "Total XP: " + profession.totalExperience(),
                    context.legacy(NamedTextColor.GREEN, "") + "Cash reward: $"
                            + payouts.getOrDefault(profession.id(), 1.0D),
                    context.legacy(NamedTextColor.GRAY, "") + "Daily cap: $"
                            + dailyCaps.getOrDefault(profession.id(), 100.0D),
                    context.progressBar(profession.percentComplete()),
                    profession.maximumLevelReached()
                            ? context.legacy(NamedTextColor.GREEN, "") + "Maximum level"
                            : context.legacy(NamedTextColor.YELLOW, "").toString()
                                    + profession.experienceRemaining() + " XP to next level",
                    context.legacy(NamedTextColor.GRAY, "")
                            + "Active job earns a 25% XP bonus (minimum +1)."));
        }
        inventory.setItem(25, context.button(Material.BARRIER,
                context.legacy(NamedTextColor.RED, "") + "Clear Active Job",
                activeJob.isEmpty() ? "No active job is selected."
                        : "Current: " + com.platinum.core.profession.ProfessionProgressionLabels.displayName(activeJob),
                "Requires confirmation; profession XP is kept."));
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                returnTarget == 2 ? "Return to Character." : "Return to Skills & Progression."));
        player.openInventory(inventory);
    }

    public interface Context {
        Inventory skillsInventory(int returnTarget);
        Inventory skillDetailInventory(int returnTarget, String skillId, String title);
        Inventory professionsInventory(int returnTarget);
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
        String progressBar(double percent);
        Material skillIcon(String skillId);
        Material professionIcon(String professionId);
    }
}
