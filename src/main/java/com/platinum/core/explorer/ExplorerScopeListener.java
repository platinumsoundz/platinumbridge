package com.platinum.core.explorer;

import com.platinum.core.module.ModuleContext;
import com.platinum.core.security.CapabilityService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Main-hand spyglass interaction for the safe, visible-target Scope feature. */
public final class ExplorerScopeListener implements Listener {
    private static String legacyColor(NamedTextColor color) {
        String serialized = LegacyComponentSerializer.legacySection()
                .serialize(Component.text(" ", color));
        return serialized.substring(0, 2);
    }

    private final ModuleContext context;
    private final ExplorerScopeService scope;
    public record Settings(double maximumRange, long cooldownMillis) {
        public Settings {
            maximumRange = clampRange(maximumRange);
            cooldownMillis = clampCooldown(cooldownMillis);
        }
    }

    private final CapabilityService capabilities;
    private volatile Settings settings;
    private final Map<UUID, Long> lastUse = new HashMap<>();

    public ExplorerScopeListener(ModuleContext context, ExplorerScopeService scope,
                                 CapabilityService capabilities, double maximumRange, long cooldownMillis) {
        this.context = java.util.Objects.requireNonNull(context, "context");
        this.scope = java.util.Objects.requireNonNull(scope, "scope");
        this.capabilities = java.util.Objects.requireNonNull(capabilities, "capabilities");
        this.settings = new Settings(maximumRange, cooldownMillis);
    }

    public Settings settings() {
        return settings;
    }

    public void applySettings(Settings next) {
        settings = java.util.Objects.requireNonNull(next, "next");
    }

    static double clampRange(double value) {
        return Double.isFinite(value) ? Math.max(1.0, Math.min(64.0, value)) : 24.0;
    }

    static long clampCooldown(long value) {
        return Math.max(250L, Math.min(10_000L, value));
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.SPYGLASS) return;

        Player player = event.getPlayer();
        if (!capabilities.allows(player, "explorer.scope")
                || !context.isPlatinumFeatureEnabled("explorer.scope", player)) return;

        Settings active = settings;
        long now = System.currentTimeMillis();
        Long previous = lastUse.get(player.getUniqueId());
        if (previous != null && now - previous < active.cooldownMillis()) return;
        lastUse.put(player.getUniqueId(), now);

        RayTraceResult trace = player.getWorld().rayTraceEntities(
                player.getEyeLocation(), player.getEyeLocation().getDirection(),
                active.maximumRange(), 0.25, entity -> entity != player);
        Entity target = trace == null ? null : trace.getHitEntity();
        if (target == null) {
            player.sendMessage(legacyColor(NamedTextColor.GRAY) + "Explorer's Scope: no visible target in range.");
            return;
        }

        scope.inspect(player, target, active.maximumRange()).ifPresentOrElse(observation ->
                player.sendMessage(legacyColor(NamedTextColor.AQUA) + "Scope: " + legacyColor(NamedTextColor.WHITE)
                        + observation.entityType().name().toLowerCase(java.util.Locale.ROOT)
                        + legacyColor(NamedTextColor.GRAY) + " | " + String.format(java.util.Locale.ROOT, "%.1f", observation.distance())
                        + " blocks | " + String.format(java.util.Locale.ROOT, "%.1f", observation.health())
                        + "/" + String.format(java.util.Locale.ROOT, "%.1f", observation.maximumHealth()) + " HP"),
                () -> player.sendMessage(legacyColor(NamedTextColor.GRAY)
                        + "Explorer's Scope: target is not available for inspection."));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastUse.remove(event.getPlayer().getUniqueId());
    }
}
