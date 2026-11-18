package com.platinum.menu;

import com.platinum.core.item.EquipmentMasteryService;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Presentation-only inventory rendering for equipment mastery and its reward choices. */
public final class EquipmentMasteryMenuRenderer {

    private EquipmentMasteryMenuRenderer() { }

    public static void render(Player player, EquipmentMasteryService mastery, int returnTarget,
                              Context context) {
        Inventory inventory = context.masteryInventory(returnTarget);
        inventory.setItem(4, context.button(Material.ANVIL,
                context.legacy(NamedTextColor.GOLD, "") + "Master the gear you use",
                "Each individual tool or armour piece has its own XP and level.",
                "Level 5: first mastery enchantment. Level 10: second enchantment.",
                "Bonuses travel with the item when it is traded."));
        putMasteryItem(inventory, 10, "Main hand", player.getInventory().getItemInMainHand(), mastery, context);
        putMasteryItem(inventory, 12, "Helmet", player.getInventory().getHelmet(), mastery, context);
        putMasteryItem(inventory, 13, "Chestplate", player.getInventory().getChestplate(), mastery, context);
        putMasteryItem(inventory, 14, "Leggings", player.getInventory().getLeggings(), mastery, context);
        putMasteryItem(inventory, 15, "Boots", player.getInventory().getBoots(), mastery, context);
        putMasteryItem(inventory, 16, "Off hand", player.getInventory().getItemInOffHand(), mastery, context);
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back",
                "Return to your previous Character section."));
        player.openInventory(inventory);
    }

    private static void putMasteryItem(Inventory inventory, int slot, String label, ItemStack item,
                                       EquipmentMasteryService mastery, Context context) {
        var progress = mastery.progress(item);
        if (progress == null) {
            inventory.setItem(slot, context.button(Material.GRAY_STAINED_GLASS_PANE,
                    context.legacy(NamedTextColor.GRAY, "") + label,
                    "No supported equipment item is in this slot."));
            return;
        }
        List<String> details = new ArrayList<>();
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Type: " + progress.category().name());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Mastery level: " + progress.level());
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Total mastery XP: " + progress.experience());
        details.add(mastery.progressPercent(progress) >= 100.0D
                ? context.legacy(NamedTextColor.GREEN, "") + "Mastery progress: MAX"
                : context.progressBar(mastery.progressPercent(progress)));
        if (progress.level() >= mastery.maximumLevel()) {
            details.add(context.legacy(NamedTextColor.GREEN, "") + "Maximum mastery level");
        } else {
            details.add(context.legacy(NamedTextColor.YELLOW, "") + Math.max(0L,
                    progress.nextLevelAt() - progress.experience()) + " XP to next level");
        }
        if (progress.category() == EquipmentMasteryService.Category.PICKAXE) {
            details.add(context.legacy(NamedTextColor.GREEN, "") + "Mining XP bonus: "
                    + Math.round(mastery.miningExperienceBonus(item, progress) * 1000.0D) / 10.0D + "%");
        }
        if (progress.category() == EquipmentMasteryService.Category.SWORD
                || progress.category() == EquipmentMasteryService.Category.AXE) {
            details.add(context.legacy(NamedTextColor.GREEN, "") + "Melee damage bonus: "
                    + Math.round(mastery.weaponDamageBonus(item, progress) * 1000.0D) / 10.0D + "%");
        }
        if (progress.category() == EquipmentMasteryService.Category.BOW
                || progress.category() == EquipmentMasteryService.Category.CROSSBOW) {
            details.add(context.legacy(NamedTextColor.GREEN, "") + "Projectile damage bonus: "
                    + Math.round(mastery.projectileDamageBonus(item, progress) * 1000.0D) / 10.0D + "%");
        }
        if (progress.category() == EquipmentMasteryService.Category.ARMOUR) {
            details.add(context.legacy(NamedTextColor.GREEN, "") + "Damage reduction: "
                    + Math.round(mastery.armourDamageReduction(item, progress) * 1000.0D) / 10.0D + "%");
        }
        double durabilityChance = mastery.durabilitySaveChance(item, progress);
        if (durabilityChance > 0.0D) {
            details.add(context.legacy(NamedTextColor.GREEN, "") + "Durability save chance: "
                    + Math.round(durabilityChance * 1000.0D) / 10.0D + "%");
        }
        if (item.getEnchantments().isEmpty()) {
            details.add(context.legacy(NamedTextColor.GRAY, "") + "No enchantments unlocked yet.");
        } else {
            item.getEnchantments().forEach((enchantment, level) -> details.add(
                    context.legacy(NamedTextColor.AQUA, "") + "Enchantment: "
                            + enchantment.getKey().getKey().replace('_', ' ') + " " + level));
        }
        if (mastery.hasRewardChoiceAvailable(item, 5)) {
            details.add(context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Level 5 enchantment choice available.");
        }
        if (mastery.hasRewardChoiceAvailable(item, 10)) {
            details.add(context.legacy(NamedTextColor.LIGHT_PURPLE, "") + "Level 10 enchantment choice available.");
        }
        details.add(context.legacy(NamedTextColor.GRAY, "")
                + "Rarity tags and content attributes apply bounded bonus modifiers.");
        details.add(context.legacy(NamedTextColor.AQUA, "") + "Click to view milestone enchantment choices.");
        details.add(context.legacy(NamedTextColor.GRAY, "") + "Use this exact item to keep progressing it.");
        inventory.setItem(slot, context.button(item.getType(),
                context.legacy(NamedTextColor.GOLD, "") + label, details.toArray(String[]::new)));
    }

    public static void renderRewards(Player player, ItemStack item, EquipmentMasteryService mastery,
                                     int returnTarget, String itemKey, Context context) {
        var progress = mastery.progress(item);
        Inventory inventory = context.rewardsInventory(returnTarget, itemKey);
        inventory.setItem(4, context.button(Material.ENCHANTED_BOOK,
                context.legacy(NamedTextColor.LIGHT_PURPLE, "") + item.getType().name().replace('_', ' '),
                "Mastery level: " + progress.level(),
                "Choose one compatible enchantment at each unlocked milestone.",
                "A choice is permanent for this individual item."));
        putRewardChoices(inventory, 11, 12, item, mastery, 5, context);
        putRewardChoices(inventory, 14, 15, item, mastery, 10, context);
        inventory.setItem(49, context.button(Material.ARROW,
                context.legacy(NamedTextColor.YELLOW, "") + "Back", "Return to Equipment Mastery."));
        player.openInventory(inventory);
    }

    private static void putRewardChoices(Inventory inventory, int firstSlot, int secondSlot,
                                         ItemStack item, EquipmentMasteryService mastery,
                                         int milestone, Context context) {
        String selected = mastery.selectedReward(item, milestone);
        if (selected != null) {
            inventory.setItem(firstSlot, context.button(Material.ENCHANTED_BOOK,
                    context.legacy(NamedTextColor.GREEN, "") + "Level " + milestone + " reward selected",
                    selected.replace('_', ' '), "This item's milestone choice is already claimed."));
            return;
        }
        if (!mastery.hasRewardChoiceAvailable(item, milestone)) {
            inventory.setItem(firstSlot, context.button(Material.BOOK,
                    context.legacy(NamedTextColor.GRAY, "") + "Level " + milestone + " milestone",
                    "Reach mastery level " + milestone + " to unlock this choice."));
            return;
        }
        List<EquipmentMasteryService.RewardChoice> choices = mastery.rewardChoices(item, milestone);
        if (choices.isEmpty()) {
            inventory.setItem(firstSlot, context.button(Material.BOOK,
                    context.legacy(NamedTextColor.GRAY, "") + "No compatible choices",
                    "Existing enchantments prevent the available milestone options."));
            return;
        }
        int[] slots = {firstSlot, secondSlot};
        for (int i = 0; i < choices.size() && i < slots.length; i++) {
            var choice = choices.get(i);
            inventory.setItem(slots[i], context.button(Material.ENCHANTED_BOOK,
                    context.legacy(NamedTextColor.GOLD, "") + choice.displayName(),
                    "Level " + milestone + " reward",
                    "Click to apply " + choice.displayName() + " I to this item."));
        }
    }

    public interface Context {
        Inventory masteryInventory(int returnTarget);
        Inventory rewardsInventory(int returnTarget, String itemKey);
        ItemStack button(Material material, String title, String... lore);
        String legacy(NamedTextColor color, String text);
        String progressBar(double percent);
    }
}
