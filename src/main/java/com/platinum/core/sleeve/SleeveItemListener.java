package com.platinum.core.sleeve;

import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.PlayerProfileService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.Material;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.util.Optional;

import java.util.Objects;

/**
 * Turns a canon-configured Sleeve prototype item into its persistent equipped
 * Sleeve when right-clicked. Unconfigured prototypes are safely left untouched.
 */
public final class SleeveItemListener implements Listener {

    private final PlayerProfileService profiles;
    private final SleeveRegistry registry;
    private final SleeveLoadoutService loadouts;
    private final SleeveItemFactory items;

    public SleeveItemListener(PlayerProfileService profiles, SleeveRegistry registry,
                               SleeveLoadoutService loadouts, SleeveItemFactory items) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.loadouts = Objects.requireNonNull(loadouts, "loadouts");
        this.items = Objects.requireNonNull(items, "items");
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND
                || (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }

        ItemStack held = event.getItem();
        var sleeveId = items.identity(held);
        if (sleeveId.isEmpty()) {
            return;
        }

        Player player = event.getPlayer();
        // Sleeve prototypes belong to the separate developer sandbox, not ordinary survival play.
        if (!player.hasPermission("platinum.developer")) {
            return;
        }
        event.setCancelled(true);
        if (!registry.isRegistered(sleeveId.get())) {
            player.sendMessage("§eThis Sleeve is a development prototype and has no canon-approved definition yet.");
            return;
        }

        try {
            PlayerProfile profile;
            try {
                profile = profiles.getOrLoad(player.getUniqueId());
            } catch (RuntimeException unavailable) {
                player.sendMessage("§cYour Platinum profile is unavailable. The prototype was not consumed.");
                return;
            }
            boolean alreadyOwned = profile.hasSleeve(sleeveId.get());
            Optional<com.platinum.core.content.ContentId> previousEquipped = profile.equippedSleeve();
            try {
                loadouts.grant(profile, sleeveId.get());
                loadouts.equip(profile, sleeveId.get());
                profiles.save(player.getUniqueId());
            } catch (IOException | RuntimeException failure) {
                if (!alreadyOwned) profile.lockSleeve(sleeveId.get());
                profile.unequipSleeve();
                previousEquipped.ifPresent(profile::equipSleeve);
                player.sendMessage("§cYour Sleeve could not be saved. The prototype was not consumed.");
                return;
            }

            if (held != null) {
                if (held.getAmount() <= 1) {
                    player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
                } else {
                    held.setAmount(held.getAmount() - 1);
                }
            }
            player.sendMessage("§dSleeve equipped: §f" + registry.find(sleeveId.get()).orElseThrow().displayName());
    }
}
