package com.platinum.core.population;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Bounded registry for player-originated NPC actions. It never dispatches
 * commands, impersonates console, or grants permissions to a handler.
 */
public final class PopulationActionRegistry {
    public static final int MAX_ACTIONS = 64;

    private final Map<String, PopulationActionDefinition> actions = new LinkedHashMap<>();
    private boolean frozen;

    public synchronized void register(PopulationActionDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        if (frozen) throw new IllegalStateException("Population action registry is frozen.");
        if (actions.size() >= MAX_ACTIONS) throw new IllegalStateException("Population action capacity reached.");
        if (actions.putIfAbsent(definition.actionId(), definition) != null) {
            throw new IllegalStateException("Duplicate population action: " + definition.actionId());
        }
    }

    public synchronized void freeze() { frozen = true; }
    public synchronized boolean isFrozen() { return frozen; }

    public synchronized Optional<PopulationActionDefinition> find(String actionId) {
        return Optional.ofNullable(actions.get(Objects.requireNonNull(actionId, "actionId")));
    }

    public synchronized Map<String, PopulationActionDefinition> snapshot() {
        return Map.copyOf(actions);
    }

    public PopulationActionResult execute(String actionId, PopulationActionContext context,
                                           BiPredicate<UUID, String> hasPermission) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(hasPermission, "hasPermission");
        PopulationActionDefinition definition;
        synchronized (this) {
            if (!frozen) return PopulationActionResult.denied("NPC actions are not ready.");
            definition = actions.get(Objects.requireNonNull(actionId, "actionId"));
        }
        if (definition == null) return PopulationActionResult.denied("That NPC action is unavailable.");
        if (!definition.allowedRoles().contains(context.npc().role())) {
            return PopulationActionResult.denied("This NPC cannot perform that action.");
        }
        if (definition.requiresOwner()
                && (context.ownerId() == null || !context.actorId().equals(context.ownerId()))) {
            return PopulationActionResult.denied("Only the registered owner can use that action.");
        }
        if (definition.mutatesWorld() && (context.inSafeZone() || context.targetProtected())) {
            return PopulationActionResult.denied("That action is blocked by the current protection rules.");
        }
        try {
            if (!hasPermission.test(context.actorId(), definition.permission())) {
                return PopulationActionResult.denied("You do not have permission to use that NPC action.");
            }
            PopulationActionResult result = definition.handler().execute(context);
            return result == null
                    ? new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "The NPC action returned no result.")
                    : result;
        } catch (Exception failure) {
            return new PopulationActionResult(PopulationActionResult.Status.FAILED,
                    "The NPC action failed safely: " + failure.getClass().getSimpleName());
        }
    }
}
