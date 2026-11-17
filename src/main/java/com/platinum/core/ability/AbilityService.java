package com.platinum.core.ability;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import com.platinum.api.event.PlatinumAbilityPreActivateEvent;
import com.platinum.api.event.PlatinumAbilityActivatedEvent;
import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.Platinum;
import com.platinum.core.profile.ProgressionUnlockService;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;
import java.util.UUID;

/**
 * Central ability registry and activation gate.
 *
 * All calls are main-thread only because ability predicates and actions
 * interact with Bukkit player state.
 */
public final class AbilityService {

    private final JavaPlugin plugin;
    private final ProgressionUnlockService progressionUnlocks;
    private final Map<String, AbilityDefinition> abilities = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new LinkedHashMap<>();

    public AbilityService(JavaPlugin plugin) {
        this(plugin, plugin instanceof Platinum platinum
                ? platinum.getProgressionUnlockService() : null);
    }

    public AbilityService(JavaPlugin plugin, ProgressionUnlockService progressionUnlocks) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.progressionUnlocks = progressionUnlocks;
    }

    public void register(AbilityDefinition definition) {
        requirePrimaryThread();
        Objects.requireNonNull(definition, "definition");
        if (abilities.putIfAbsent(definition.id(), definition) != null) {
            throw new IllegalArgumentException("Ability already registered: " + definition.id());
        }
    }

    public boolean unregister(String abilityId) {
        requirePrimaryThread();
        String id = normalizeId(abilityId);
        boolean removed = abilities.remove(id) != null;
        cooldowns.values().forEach(playerCooldowns -> playerCooldowns.remove(id));
        return removed;
    }

    public AbilityResult activate(Player player, String abilityId) {
        requirePrimaryThread();
        if (player == null || !player.isOnline() || player.isDead()) {
            return AbilityResult.PLAYER_UNAVAILABLE;
        }

        AbilityDefinition ability = abilities.get(normalizeId(abilityId));
        if (ability == null) {
            return AbilityResult.UNKNOWN_ABILITY;
        }
        if (ability.permission() != null && !player.hasPermission(ability.permission())) {
            return AbilityResult.NO_PERMISSION;
        }
        if (progressionUnlocks != null && progressionUnlocks.isLevelGated(ability.id())
                && !progressionUnlocks.isUnlocked(player, ability.id())) {
            return AbilityResult.LOCKED;
        }
        if (isCharacterBuildLocked(player, ability.id())) return AbilityResult.LOCKED;

        long now = System.nanoTime();
        long expiresAt = cooldowns.getOrDefault(player.getUniqueId(), Collections.emptyMap())
                .getOrDefault(ability.id(), 0L);
        if (expiresAt > now) {
            return AbilityResult.ON_COOLDOWN;
        }

        try {
            if (!ability.canUse(player)) {
                return AbilityResult.REQUIREMENTS_NOT_MET;
            }

            PlatinumAbilityPreActivateEvent preEvent =
                    new PlatinumAbilityPreActivateEvent(player, ability.id());
            Bukkit.getPluginManager().callEvent(preEvent);
            if (preEvent.isCancelled()) {
                return AbilityResult.CANCELLED;
            }

            // Event listeners may have changed player state or ability eligibility.
            if (!player.isOnline() || player.isDead()) return AbilityResult.PLAYER_UNAVAILABLE;
            if (ability.permission() != null && !player.hasPermission(ability.permission())) {
                return AbilityResult.NO_PERMISSION;
            }
            if (progressionUnlocks != null && progressionUnlocks.isLevelGated(ability.id())
                    && !progressionUnlocks.isUnlocked(player, ability.id())) {
                return AbilityResult.LOCKED;
            }
            if (isCharacterBuildLocked(player, ability.id())) return AbilityResult.LOCKED;
            if (!ability.canUse(player)) return AbilityResult.REQUIREMENTS_NOT_MET;

            long activationTime = System.nanoTime();
            long currentExpiry = cooldowns.getOrDefault(player.getUniqueId(), Collections.emptyMap())
                    .getOrDefault(ability.id(), 0L);
            if (currentExpiry > activationTime) return AbilityResult.ON_COOLDOWN;

            ability.execute(player);
            if (ability.cooldownMillis() > 0) {
                long deadline = AbilityCooldownMath.deadlineAfter(activationTime, ability.cooldownMillis());
                cooldowns.computeIfAbsent(player.getUniqueId(), ignored -> new LinkedHashMap<>())
                        .put(ability.id(), deadline);
            }
            Bukkit.getPluginManager().callEvent(
                    new PlatinumAbilityActivatedEvent(player, ability.id(), ability.cooldownMillis()));
            return AbilityResult.ACTIVATED;
        } catch (RuntimeException exception) {
            plugin.getLogger().severe("Ability '" + ability.id() + "' failed for "
                    + player.getUniqueId() + ": " + exception.getMessage());
            return AbilityResult.EXECUTION_FAILED;
        }
    }

    private boolean isCharacterBuildLocked(Player player, String abilityId) {
        if (!(plugin instanceof Platinum platinum)) return false;
        var registry = platinum.getModuleRegistry();
        var module = platinum.getCharacterBuildModule();
        if (registry == null || module == null
                || registry.stateOf("character-build") != com.platinum.core.module.ModuleState.ENABLED) {
            return false;
        }
        String entitlement = AbilityEntitlementRules.characterBuildEntitlementId(abilityId);
        var service = module.service();
        if (!service.declaresEntitlement(entitlement)) return false;
        var profileModule = platinum.getPlayerProfileModule();
        if (profileModule == null) return true;
        var profile = profileModule.profiles().get(player.getUniqueId());
        return profile.isEmpty() || !service.hasEntitlement(profile.get(), entitlement);
    }

    public long remainingCooldownMillis(Player player, String abilityId) {
        requirePrimaryThread();
        if (player == null) {
            return 0L;
        }
        long expiresAt = cooldowns.getOrDefault(player.getUniqueId(), Collections.emptyMap())
                .getOrDefault(normalizeId(abilityId), 0L);
        return AbilityCooldownMath.remainingMillis(System.nanoTime(), expiresAt);
    }

    public void clearPlayer(UUID playerId) {
        requirePrimaryThread();
        cooldowns.remove(playerId);
    }

    public Map<String, AbilityDefinition> definitions() {
        requirePrimaryThread();
        return Collections.unmodifiableMap(new LinkedHashMap<>(abilities));
    }

    private void requirePrimaryThread() {
        if (!org.bukkit.Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Abilities must be accessed on the server thread.");
        }
    }

    private static String normalizeId(String id) {
        String normalized = Objects.requireNonNull(id, "id").trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid ability id: " + id);
        }
        return normalized;
    }
}
