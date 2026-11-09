package com.platinum.mechanics;

import com.platinum.Platinum;
import com.platinum.core.item.PlatinumItemFactory;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.UUID;

public class AttackHandler implements Listener {
    private final Platinum plugin;
    private final HashMap<UUID, Long> attackCooldowns = new HashMap<>();
    private final LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();

    public AttackHandler(Platinum plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onWeaponAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;

        ItemStack heldItem = player.getInventory().getItemInMainHand();
        boolean isPlatinumSword = plugin.getItemModule() != null
                && plugin.getItemModule().identities().is(heldItem, PlatinumItemFactory.PLATINUM_SWORD_ID);

        // Keep existing swords valid during migration. Their legacy display
        // name is gold (§6), matching the original AttackHandler behaviour.
        if (!isPlatinumSword) {
            ItemMeta meta = heldItem.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                isPlatinumSword = "§6Platinum Sword".equals(serializer.serialize(meta.displayName()));
            }
        }

        if (isPlatinumSword) {
            String strengthRaw = plugin.getPlaceholderModule().service().resolve(player, "%platinum_skill.strength%");
            double strengthLevel = 1.0;
            try { strengthLevel = Double.parseDouble(strengthRaw); } catch (Exception e) { strengthLevel = 1.0; }

            double multiplier = plugin.getConfig().getDouble("mechanics.attack.sword-multiplier", 1.5)
                    + (strengthLevel * 0.01);
            event.setDamage(event.getDamage() * multiplier);

            if (System.currentTimeMillis() - attackCooldowns.getOrDefault(player.getUniqueId(), 0L) > 2000) {
                event.getEntity().setVelocity(player.getLocation().getDirection().multiply(1.2));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.0f);
                attackCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
            }
        }
    }
}
