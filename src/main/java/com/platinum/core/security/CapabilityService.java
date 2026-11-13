package com.platinum.core.security;

import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Central allowlist mapping named Platinum capabilities to Bukkit permissions.
 * Unknown capabilities fail closed.
 */
public final class CapabilityService {
    public record Capability(String id, String permission, String description) {
        public Capability {
            id = normalise(id);
            permission = Objects.requireNonNull(permission, "permission").trim();
            description = Objects.requireNonNullElse(description, "");
            if (!permission.matches("[a-zA-Z0-9._-]+")) {
                throw new IllegalArgumentException("Invalid permission node: " + permission);
            }
        }
    }

    private final Map<String, Capability> capabilities = new LinkedHashMap<>();

    public static CapabilityService standard() {
        CapabilityService service = new CapabilityService();
        service.register(new Capability("admin.panel", "platinum.admin", "Open Platinum administration."));
        service.register(new Capability("admin.health", "platinum.admin", "Inspect runtime health."));
        service.register(new Capability("admin.modules", "platinum.admin", "Inspect module states."));
        service.register(new Capability("admin.platform", "platinum.admin", "Inspect platform compatibility."));
        service.register(new Capability("admin.rewards", "platinum.admin", "Inspect reward processing."));
        service.register(new Capability("admin.survival.manage", "platinum.admin", "Issue approved survival supplies to players."));
        service.register(new Capability("admin.events.manage", "platinum.admin", "Configure and operate world events."));
        service.register(new Capability("admin.economy.reconcile", "platinum.admin", "Inspect and reconcile economy transactions."));
        service.register(new Capability("admin.economy.inspect", "platinum.admin", "Inspect another player's Platinum balance."));
        service.register(new Capability("admin.economy.manage", "platinum.admin", "Adjust player Platinum balances."));
        service.register(new Capability("admin.marketplace.manage", "platinum.admin", "Inspect and reconcile marketplace operations."));
        service.register(new Capability("admin.shop.manage", "platinum.admin", "Reload the native shop catalogue."));
        service.register(new Capability("admin.skills.manage", "platinum.admin", "Adjust player skill progression."));
        service.register(new Capability("admin.progression.inspect", "platinum.admin", "Inspect another player's progression."));
        service.register(new Capability("admin.progression.manage", "platinum.admin", "Adjust player Platinum XP and levels."));
        service.register(new Capability("admin.abilities.inspect", "platinum.admin", "Inspect another player's unlocked abilities."));
        service.register(new Capability("admin.abilities.manage", "platinum.admin", "Grant or revoke player abilities."));
        service.register(new Capability("admin.plugins.inspect", "platinum.admin", "Inspect installed plugin integrations."));
        service.register(new Capability("admin.tombstones.review", "platinum.tombstone.admin", "Review interrupted permanent tombstone claims."));
        service.register(new Capability("vip.ender-chest", "platinum.vip", "Use the VIP Ender Chest convenience feature."));
        service.register(new Capability("explorer.atlas", "platinum.explorer.atlas", "Access the personal World Atlas."));
        service.register(new Capability("population.view", "platinum.population.view", "View registered Living Population NPCs."));
        service.register(new Capability("population.interact", "platinum.population.interact", "Use enabled Living Population services."));
        service.register(new Capability("population.manage", "platinum.population.manage", "Manage Living Population identities and behaviour."));
        service.register(new Capability("population.spawn", "platinum.population.spawn", "Spawn registered Living Population NPCs."));
        service.register(new Capability("population.remove", "platinum.population.remove", "Remove registered Living Population NPCs."));
        service.register(new Capability("population.debug", "platinum.population.debug", "View Living Population diagnostics."));
        service.register(new Capability("population.admin", "platinum.population.admin", "Administer Living Population systems."));
        service.register(new Capability("moderator.reports.review", "platinum.moderator.reports", "Review and resolve player reports without admin access."));
        service.register(new Capability("moderator.players.warn", "platinum.moderator.warn", "Issue and record player warnings."));
        service.register(new Capability("moderator.players.mute", "platinum.moderator.mute", "Apply and remove time-limited chat mutes."));
        service.register(new Capability("moderator.players.kick", "platinum.moderator.kick", "Kick players with a recorded reason."));
        service.register(new Capability("moderator.players.tempban", "platinum.moderator.tempban", "Apply and remove time-limited player bans."));
        service.register(new Capability("admin.config", "platinum.admin", "Validate and reload configuration."));
        service.register(new Capability("developer.tools", "platinum.developer", "Open developer tools."));
        service.register(new Capability("developer.settings", "platinum.developer", "Change registered developer settings."));
        service.register(new Capability("developer.diagnostics", "platinum.developer", "Inspect detailed diagnostics."));
        service.register(new Capability("developer.spawn.edit", "platinum.developer", "Edit and apply spawn-village blueprints."));
        return service;
    }

    public synchronized void register(Capability capability) {
        Objects.requireNonNull(capability, "capability");
        if (capabilities.putIfAbsent(capability.id(), capability) != null) {
            throw new IllegalArgumentException("Duplicate capability: " + capability.id());
        }
    }

    public boolean allows(CommandSender actor, String capabilityId) {
        return actor != null && allows(capabilityId, actor::hasPermission);
    }

    public synchronized boolean allows(String capabilityId, Predicate<String> permissionCheck) {
        Objects.requireNonNull(permissionCheck, "permissionCheck");
        if (capabilityId == null || capabilityId.isBlank()) return false;
        Capability capability;
        try {
            capability = capabilities.get(normalise(capabilityId));
        } catch (IllegalArgumentException invalidId) {
            return false;
        }
        return capability != null && permissionCheck.test(capability.permission());
    }

    public synchronized Capability find(String capabilityId) {
        if (capabilityId == null) return null;
        try { return capabilities.get(normalise(capabilityId)); }
        catch (IllegalArgumentException invalidId) { return null; }
    }

    public synchronized Map<String, Capability> capabilities() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(capabilities));
    }

    private static String normalise(String value) {
        String normalized = Objects.requireNonNull(value, "id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid capability ID: " + value);
        }
        return normalized;
    }
}
