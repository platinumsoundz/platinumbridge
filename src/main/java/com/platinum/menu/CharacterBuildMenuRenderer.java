package com.platinum.menu;

import com.platinum.core.profile.CharacterBuildService;
import com.platinum.core.profile.CharacterSkillsMenuComponent;
import com.platinum.core.profile.CharacterStatProvider;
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
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Bukkit-facing presentation for the Character Build screen.
 *
 * The renderer only creates the inventory view. Availability checks, profile
 * lookup, click handling, gameplay actions and durable profile saves remain
 * owned by PlatinumMenu and the existing core services.
 */
final class CharacterBuildMenuRenderer {

    private static final int BACK_SLOT = MenuNavigationLayout.bottomCenterSlot(54);
    private static final int[] SPECIALISATION_SLOTS = CharacterSkillsMenuComponent.specialisationSlots();
    private static final Material[] SPECIALISATION_ICONS = {
            Material.SHIELD, Material.FEATHER, Material.ANVIL,
            Material.NETHER_STAR, Material.DIAMOND, Material.EMERALD
    };

    private CharacterBuildMenuRenderer() { }

    static void render(Context context, Player player, PlayerProfile profile,
                       CharacterBuildService service,
                       SkillProgressionService skillService,
                       ProfessionProgressionService professionService,
                       String activeProfession,
                       CharacterStatProvider statProvider,
                       boolean buildGameplayEnabled,
                       int maximumLevel) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(statProvider, "statProvider");
        Objects.requireNonNull(activeProfession, "activeProfession");
        if (maximumLevel < 1) throw new IllegalArgumentException("Maximum level must be positive.");

        Inventory inventory = context.createInventory(PlatinumMenu.MenuPage.CHARACTER_BUILD,
                context.legacy(NamedTextColor.DARK_PURPLE, "") + "Character • Skills & Build");

        List<CharacterSkillsMenuComponent.SkillCard> skillCards = skillService == null
                ? List.of() : CharacterSkillsMenuComponent.skills(skillService, profile);
        List<String> skillSummary = new ArrayList<>();
        if (skillCards.isEmpty()) {
            skillSummary.add(context.legacy(NamedTextColor.GRAY, "")
                    + "Native skills are currently unavailable.");
        } else {
            skillSummary.add(context.legacy(NamedTextColor.GRAY, "")
                    + "Your individual skill progression:");
            for (CharacterSkillsMenuComponent.SkillCard skill : skillCards) {
                skillSummary.add(context.legacy(NamedTextColor.GRAY, "") + skill.displayName()
                        + ": " + skill.level() + " (" + skill.totalExperience() + " XP)");
            }
        }

        List<String> professionSummary = new ArrayList<>();
        if (professionService == null) {
            professionSummary.add(context.legacy(NamedTextColor.GRAY, "")
                    + "Professions are currently unavailable.");
        } else {
            professionSummary.add(context.legacy(NamedTextColor.GRAY, "")
                    + "Your individual profession progression:");
            for (CharacterSkillsMenuComponent.ProfessionCard profession
                    : CharacterSkillsMenuComponent.professions(professionService, profile)) {
                professionSummary.add(context.legacy(NamedTextColor.GRAY, "")
                        + com.platinum.core.profession.ProfessionProgressionLabels.displayName(profession.id())
                        + ": " + profession.level() + " (" + profession.totalExperience() + " XP)");
            }
        }

        String selectedSpecialisation = service.specialisation(profile);
        inventory.setItem(4, context.button(Material.PLAYER_HEAD,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + player.getName(),
                context.legacy(NamedTextColor.GRAY, "") + "Character level: " + profile.level(),
                context.legacy(NamedTextColor.GRAY, "") + "Total Platinum XP: " + profile.experience(),
                context.legacy(NamedTextColor.GRAY, "") + "Available build points: " + service.availablePoints(profile),
                context.legacy(NamedTextColor.GRAY, "") + "Spent build points: " + service.spentPoints(profile),
                context.legacy(NamedTextColor.GRAY, "") + "Specialisation: " + (selectedSpecialisation.isEmpty()
                        ? "Unselected" : com.platinum.core.profile.CharacterBuildDisplayLabels.specialisationName(selectedSpecialisation)),
                context.legacy(NamedTextColor.GRAY, "") + "Prestige: " + profile.longStatistic("build.prestige"),
                context.legacy(NamedTextColor.GRAY, "") + "Tracked skills: " + skillCards.size(),
                context.legacy(NamedTextColor.GRAY, "") + "Active profession: " + (activeProfession.isEmpty() ? "None"
                        : com.platinum.core.profession.ProfessionProgressionLabels.displayName(activeProfession))));

        int[] nodeSlots = CharacterSkillsMenuComponent.buildNodeSlots();
        int nodeIndex = 0;
        for (CharacterSkillsMenuComponent.BuildNodeCard node
                : CharacterSkillsMenuComponent.buildNodes(service, profile)) {
            if (nodeIndex >= nodeSlots.length) break;
            List<String> lore = new ArrayList<>();
            lore.add(context.legacy(NamedTextColor.GRAY, "") + "Cost: " + node.cost()
                    + (node.cost() == 1 ? " build point" : " build points"));
            if (!node.prerequisites().isEmpty()) {
                lore.add(context.legacy(NamedTextColor.GRAY, "") + "Requires all: "
                        + node.prerequisites().stream().sorted()
                        .map(com.platinum.core.profile.CharacterBuildDisplayLabels::nodeName)
                        .collect(Collectors.joining(", ")));
                if (!node.unlocked() && !node.missingPrerequisites().isEmpty()) {
                    lore.add(context.legacy(NamedTextColor.RED, "") + "Still needed: "
                            + node.missingPrerequisites().stream().sorted()
                            .map(com.platinum.core.profile.CharacterBuildDisplayLabels::nodeName)
                            .collect(Collectors.joining(", ")));
                }
            }
            node.attributes().forEach((key, value) ->
                    lore.add(context.legacy(NamedTextColor.GRAY, "")
                            + com.platinum.core.profile.CharacterBuildDisplayLabels.attributeName(key) + ": +" + value));
            node.unlocks().stream().sorted().forEach(id -> {
                lore.add(context.legacy(NamedTextColor.AQUA, "") + "Unlocks: " + entitlementName(id));
                lore.add(context.legacy(NamedTextColor.GRAY, "") + entitlementDescription(id));
            });
            lore.add(node.unlocked() ? context.legacy(NamedTextColor.GREEN, "") + "Unlocked"
                    : node.canUnlock() ? context.legacy(NamedTextColor.YELLOW, "") + "Click to unlock"
                    : service.availablePoints(profile) < node.cost()
                    ? context.legacy(NamedTextColor.RED, "") + "Locked • need " + node.cost() + " build points"
                    : context.legacy(NamedTextColor.RED, "") + "Locked • prerequisites incomplete");
            inventory.setItem(nodeSlots[nodeIndex++], context.button(
                    node.unlocked() ? Material.ENCHANTED_BOOK
                            : node.canUnlock() ? Material.BOOK : Material.GRAY_STAINED_GLASS_PANE,
                    context.legacy(NamedTextColor.GOLD, "")
                            + com.platinum.core.profile.CharacterBuildDisplayLabels.nodeName(node.id()),
                    lore.toArray(String[]::new)));
        }

        List<CharacterSkillsMenuComponent.SpecialisationCard> specialisations =
                CharacterSkillsMenuComponent.specialisations(service, profile);
        for (int i = 0; i < specialisations.size() && i < SPECIALISATION_SLOTS.length
                && i < SPECIALISATION_ICONS.length; i++) {
            CharacterSkillsMenuComponent.SpecialisationCard specialisation = specialisations.get(i);
            List<String> lore = new ArrayList<>();
            specialisation.attributeBonuses().forEach((key, value) ->
                    lore.add(context.legacy(NamedTextColor.GRAY, "")
                            + com.platinum.core.profile.CharacterBuildDisplayLabels.attributeName(key) + ": +" + value));
            lore.add(specialisation.selected()
                    ? context.legacy(NamedTextColor.GREEN, "") + "Currently selected"
                    : context.legacy(NamedTextColor.YELLOW, "") + "Click to select");
            inventory.setItem(SPECIALISATION_SLOTS[i], context.button(SPECIALISATION_ICONS[i],
                    context.legacy(NamedTextColor.GOLD, "")
                            + com.platinum.core.profile.CharacterBuildDisplayLabels.specialisationName(specialisation.id()),
                    lore.toArray(String[]::new)));
        }

        CharacterStatProvider.Snapshot attributes = statProvider.snapshot(profile, buildGameplayEnabled);
        inventory.setItem(24, context.button(Material.COMPARATOR,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Derived Attributes",
                attributeLine(statProvider, attributes, "health"),
                attributeLine(statProvider, attributes, "stamina"),
                attributeLine(statProvider, attributes, "mining_speed"),
                attributeLine(statProvider, attributes, "gathering_yield"),
                attributeLine(statProvider, attributes, "damage"),
                attributeLine(statProvider, attributes, "defence"),
                attributes.enabled() ? "Bonus = skill levels + unlocked build nodes + specialisation."
                        : "Build bonuses are disabled; base values are shown."));

        inventory.setItem(25, context.button(Material.BARRIER,
                context.legacy(NamedTextColor.RED, "") + "Respec Build",
                "Reset build nodes and specialisation only.",
                "Your XP and inventory are preserved.",
                "Requires a separate confirmation."));

        long prestige = profile.longStatistic("build.prestige");
        boolean prestigeReady = profile.level() >= maximumLevel
                && profile.longStatistic("build.prestige-last-level") < maximumLevel;
        inventory.setItem(26, context.button(prestigeReady ? Material.NETHER_STAR : Material.GRAY_STAINED_GLASS_PANE,
                context.legacy(prestigeReady ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.GRAY, "")
                        + "Prestige Milestone",
                "Prestige records a maximum-level milestone.",
                "Current prestige: " + prestige,
                "Maximum level: " + maximumLevel,
                prestigeReady ? "Click to claim your milestone."
                        : profile.level() < maximumLevel ? "Reach maximum level to claim."
                        : "This maximum-level milestone has already been claimed.",
                "Prestige does not reset XP, levels or inventory."));

        inventory.setItem(35, context.button(Material.ENCHANTED_BOOK,
                context.legacy(NamedTextColor.AQUA, "") + "Skills • " + skillCards.size(),
                skillSummary.toArray(String[]::new)));
        inventory.setItem(37, context.button(Material.ANVIL,
                context.legacy(NamedTextColor.GREEN, "") + "Professions",
                professionSummary.toArray(String[]::new)));
        inventory.setItem(39, context.button(Material.PLAYER_HEAD,
                context.legacy(NamedTextColor.YELLOW, "") + "Profile & Privacy",
                "View your profile details and privacy settings."));
        inventory.setItem(BACK_SLOT, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Player & Profile."));
        player.openInventory(inventory);
    }

    private static String attributeLine(CharacterStatProvider provider,
                                        CharacterStatProvider.Snapshot snapshot, String id) {
        CharacterStatProvider.Definition definition = provider.definitions().get(id);
        CharacterStatProvider.Value value = snapshot.values().get(id);
        double total = value == null ? definition.baseValue() : value.value();
        double bonus = value == null ? 0.0D : value.bonus();
        String unit = switch (definition.unit()) {
            case HEALTH_POINTS -> " HP";
            case STAMINA_POINTS -> " stamina";
            case MULTIPLIER -> "×";
            case DAMAGE_REDUCTION_RATIO -> " ratio";
        };
        String summary = definition.displayName() + ": " + String.format(java.util.Locale.ROOT, "%.2f", total) + unit
                + " (base " + String.format(java.util.Locale.ROOT, "%.2f", definition.baseValue())
                + ", bonus +" + String.format(java.util.Locale.ROOT, "%.2f", bonus) + unit.trim() + ")";
        if (value == null || value.sources().isEmpty()) return summary + " • no active source bonus";
        String sources = value.sources().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> sourceLabel(entry.getKey()) + " +"
                        + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue()))
                .collect(Collectors.joining(", "));
        return summary + " • " + sources;
    }

    private static String sourceLabel(String sourceId) {
        if (sourceId.startsWith("skill:")) {
            return sourceId.substring("skill:".length()).replace('_', ' ') + " skill";
        }
        if (sourceId.startsWith("build:")) {
            return com.platinum.core.profile.CharacterBuildDisplayLabels.nodeName(
                    sourceId.substring("build:".length())) + " node";
        }
        if (sourceId.startsWith("specialisation:")) {
            return com.platinum.core.profile.CharacterBuildDisplayLabels.specialisationName(
                    sourceId.substring("specialisation:".length())) + " specialisation";
        }
        return sourceId;
    }

    private static String entitlementName(String entitlementId) {
        return switch (entitlementId) {
            case "passive:unyielding" -> "Unyielding passive";
            case "passive:measured-strike" -> "Measured Strike passive";
            case "passive:deep-survey" -> "Deep Survey passive";
            case "ability:trail-mark" -> "Wayfinder Trail Mark ability";
            default -> "Special ability";
        };
    }

    private static String entitlementDescription(String entitlementId) {
        return switch (entitlementId) {
            case "passive:unyielding" ->
                    "Effect: reduces non-boss PvE mob damage, within the 10% defence cap.";
            case "passive:measured-strike" ->
                    "Effect: increases non-boss PvE damage, within the 15% damage cap.";
            case "passive:deep-survey" ->
                    "Effect: adds 5% ore-drop yield chance on natural ore; placed and formed blocks are excluded.";
            case "ability:trail-mark" ->
                    "Effect: tracks the nearest hostile within 24 blocks for 8 seconds."
                            + " Sneak while grounded and not sprinting to activate; costs 8 stamina."
                            + " Cooldown: 30 seconds. Your previous compass target is restored afterward.";
            default -> "No active gameplay effect is registered for this entitlement yet.";
        };
    }

    interface Context {
        Inventory createInventory(PlatinumMenu.MenuPage page, String title);
        ItemStack button(Material material, String title, String... descriptions);
        String legacy(NamedTextColor color, String value);
    }
}
