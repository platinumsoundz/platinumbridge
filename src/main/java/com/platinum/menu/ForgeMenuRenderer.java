package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/** Read-only Forge catalogue and upgrade-confirmation presentation. */
public final class ForgeMenuRenderer {
    private ForgeMenuRenderer() { }

    public static void renderCatalogue(Inventory inventory, CatalogueSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        for (int index = 0; index < snapshot.upgrades().size(); index++) {
            UpgradeEntry upgrade = snapshot.upgrades().get(index);
            java.util.ArrayList<String> lore = new java.util.ArrayList<>();
            lore.add(context.legacy(NamedTextColor.GRAY, "") + upgrade.category() + " • " + upgrade.rarity());
            lore.add(context.legacy(NamedTextColor.GRAY, "") + "Skill: "
                    + (upgrade.requiredSkill().isBlank() ? "None"
                    : upgrade.requiredSkill() + " " + upgrade.requiredSkillLevel()));
            lore.add(context.legacy(NamedTextColor.GRAY, "") + "Currency: " + upgrade.currencyCost());
            upgrade.ingredients().forEach(line ->
                    lore.add(context.legacy(NamedTextColor.GRAY, "") + line));
            lore.add(upgrade.available()
                    ? context.legacy(NamedTextColor.GREEN, "") + "Click to review this upgrade"
                    : context.legacy(NamedTextColor.YELLOW, "") + "Blueprint only • Player upgrades are disabled");
            inventory.setItem(snapshot.slots()[index], upgrade.available()
                    ? context.button(Material.SMITHING_TABLE,
                            context.legacy(NamedTextColor.GOLD, "") + upgrade.displayName(), lore.toArray(String[]::new))
                    : context.futureFeatureButton(upgrade.displayName(), lore.toArray(String[]::new)));
        }
        if (snapshot.upgrades().isEmpty()) {
            inventory.setItem(snapshot.emptySlot(), context.button(Material.BARRIER,
                    context.legacy(NamedTextColor.GRAY, "") + "No upgrade paths configured",
                    "Forge blueprints will appear here."));
        }
        inventory.setItem(snapshot.backSlot(), context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to Economy & Trading."));
    }

    public static void renderConfirmation(Inventory inventory, ConfirmationSnapshot snapshot, Context context) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(context, "context");
        java.util.ArrayList<String> details = new java.util.ArrayList<>();
        details.add(context.legacy(NamedTextColor.GRAY, "") + snapshot.displayName());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Path: " + snapshot.pathId());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Tier: " + snapshot.fromTier() + " → " + snapshot.toTier());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Currency: " + snapshot.currencyCost());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Platinum XP: " + snapshot.experienceCost());
        snapshot.ingredients().forEach(line ->
                details.add(context.legacy(NamedTextColor.GRAY, "") + line));
        if (!snapshot.requiredSkill().isBlank()) {
            details.add(context.legacy(NamedTextColor.GRAY, "") + "Required skill: "
                    + snapshot.requiredSkill() + " level " + snapshot.requiredSkillLevel());
        }
        inventory.setItem(snapshot.detailSlot(), context.button(Material.SMITHING_TABLE,
                context.legacy(NamedTextColor.GOLD, "") + snapshot.displayName(), details.toArray(String[]::new)));
        inventory.setItem(snapshot.confirmSlot(), context.button(Material.LIME_CONCRETE,
                context.legacy(NamedTextColor.GREEN, "") + "Confirm Upgrade",
                "Consume the listed materials and currency."));
        inventory.setItem(snapshot.cancelSlot(), context.button(Material.RED_CONCRETE,
                context.legacy(NamedTextColor.RED, "") + "Cancel",
                "Return to the Forge without spending anything."));
    }

    public record CatalogueSnapshot(List<UpgradeEntry> upgrades, int[] slots,
                                     int emptySlot, int backSlot) {
        public CatalogueSnapshot {
            upgrades = List.copyOf(Objects.requireNonNull(upgrades, "upgrades"));
            slots = Objects.requireNonNull(slots, "slots").clone();
            if (upgrades.size() > slots.length) throw new IllegalArgumentException("upgrades exceed available slots");
            if (emptySlot < 0 || backSlot < 0) throw new IllegalArgumentException("menu slots are required");
        }
        @Override public int[] slots() { return slots.clone(); }
    }

    public record UpgradeEntry(String displayName, String category, String rarity,
                               String requiredSkill, int requiredSkillLevel, String currencyCost,
                               List<String> ingredients, boolean available) {
        public UpgradeEntry {
            if (displayName == null || displayName.isBlank() || category == null || category.isBlank()
                    || rarity == null || rarity.isBlank() || requiredSkill == null || currencyCost == null
                    || currencyCost.isBlank() || requiredSkillLevel < 0) {
                throw new IllegalArgumentException("upgrade display details are required");
            }
            ingredients = List.copyOf(Objects.requireNonNull(ingredients, "ingredients"));
        }
    }

    public record ConfirmationSnapshot(String displayName, String pathId, String fromTier, String toTier,
                                        String currencyCost, long experienceCost, List<String> ingredients,
                                        String requiredSkill, int requiredSkillLevel,
                                        int detailSlot, int confirmSlot, int cancelSlot) {
        public ConfirmationSnapshot {
            if (displayName == null || displayName.isBlank() || pathId == null || pathId.isBlank()
                    || fromTier == null || toTier == null || currencyCost == null || currencyCost.isBlank()
                    || experienceCost < 0 || requiredSkill == null || requiredSkillLevel < 0) {
                throw new IllegalArgumentException("confirmation details are required");
            }
            ingredients = List.copyOf(Objects.requireNonNull(ingredients, "ingredients"));
            if (detailSlot < 0 || confirmSlot < 0 || cancelSlot < 0) {
                throw new IllegalArgumentException("confirmation slots are required");
            }
        }
    }

    public interface Context {
        ItemStack button(Material material, String title, String... lore);
        ItemStack futureFeatureButton(String title, String... lore);
        String legacy(NamedTextColor color, String text);
    }
}
