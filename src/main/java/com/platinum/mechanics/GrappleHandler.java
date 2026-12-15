package com.platinum.mechanics;

import com.platinum.Platinum;
import com.platinum.core.item.PlatinumItemFactory;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

public class GrappleHandler implements Listener {
    private final Platinum plugin;
    private final LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();

    public GrappleHandler(Platinum plugin) { this.plugin = plugin; }

    @EventHandler
    public void onGrapple(PlayerFishEvent event) {
        Player player = event.getPlayer();
        ItemStack heldItem = player.getInventory().getItemInMainHand();

        // Prefer persistent identity; retain the exact legacy-name fallback so
        // hooks already distributed to players continue to work.
        boolean isGrapplingHook = plugin.getItemModule() != null
                && plugin.getItemModule().identities().is(heldItem, PlatinumItemFactory.GRAPPLING_HOOK_ID);

        if (!isGrapplingHook) {
            ItemMeta meta = heldItem.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                isGrapplingHook = "§bGrappling Hook".equals(serializer.serialize(meta.displayName()));
            }
        }

        if (isGrapplingHook && (event.getState() == PlayerFishEvent.State.REEL_IN
                || event.getState() == PlayerFishEvent.State.IN_GROUND)) {
            Vector direction = event.getHook().getLocation().toVector()
                    .subtract(player.getLocation().toVector()).normalize();
            double multiplier = plugin.getConfig().getDouble("mechanics.grapple.multiplier", 1.5);
            player.setVelocity(direction.multiply(multiplier));
        }
    }
}
