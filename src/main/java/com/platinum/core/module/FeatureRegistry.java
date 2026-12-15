package com.platinum.core.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Resolves independently configurable features owned by lifecycle modules.
 * A module may be available while one of its optional features is disabled or blocked.
 */
public final class FeatureRegistry {
    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9._-]*");
    private static final Pattern CONFIG_PATH = Pattern.compile("[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)*");

    public enum State { ENABLED, DISABLED, BLOCKED }

    public record Definition(String id, String configPath, List<String> dependencies, boolean enabledByDefault) {
        public Definition {
            id = normaliseId(id, "feature ID");
            if (configPath == null || !CONFIG_PATH.matcher(configPath).matches()) {
                throw new IllegalArgumentException("Invalid feature config path: " + configPath);
            }
            dependencies = normaliseDependencies(dependencies);
        }
    }

    public record Snapshot(String id, String ownerModuleId, State state, String reason, List<String> dependencies) {
        public Snapshot {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(ownerModuleId, "ownerModuleId");
            Objects.requireNonNull(state, "state");
            reason = reason == null ? "" : reason;
            dependencies = List.copyOf(dependencies);
        }
    }

    private final Map<String, OwnedDefinition> definitions = new LinkedHashMap<>();

    /** Registers a module's complete feature declaration atomically. */
    public synchronized void registerAll(String ownerModuleId, List<Definition> moduleFeatures) {
        String owner = normaliseId(ownerModuleId, "owner module ID");
        Objects.requireNonNull(moduleFeatures, "moduleFeatures");
        Map<String, OwnedDefinition> pending = new LinkedHashMap<>();
        for (Definition definition : moduleFeatures) {
            Objects.requireNonNull(definition, "feature definition");
            String id = definition.id();
            if (definitions.containsKey(id) || pending.containsKey(id)) {
                throw new IllegalArgumentException("Duplicate feature ID: " + id);
            }
            pending.put(id, new OwnedDefinition(owner, definition));
        }
        definitions.putAll(pending);
    }

    public synchronized Map<String, Definition> definitions() {
        Map<String, Definition> copy = new LinkedHashMap<>();
        definitions.forEach((id, owned) -> copy.put(id, owned.definition()));
        return Collections.unmodifiableMap(copy);
    }

    /**
     * Config values are keyed by full config path. Missing values use the
     * feature's declared default. ENABLING is accepted for the owning module
     * so its startup method can conditionally register feature resources.
     */
    public synchronized Map<String, Snapshot> resolve(
            Map<String, ModuleState> moduleStates, Map<String, Boolean> configValues) {
        Objects.requireNonNull(moduleStates, "moduleStates");
        Objects.requireNonNull(configValues, "configValues");
        configValues.forEach((path, enabled) -> {
            Objects.requireNonNull(path, "configuration path");
            Objects.requireNonNull(enabled, "configuration value");
        });

        Map<String, ModuleState> canonicalModuleStates = new LinkedHashMap<>();
        moduleStates.forEach((id, state) -> canonicalModuleStates.put(
                normaliseId(id, "module ID"), Objects.requireNonNull(state, "module state")));

        Set<String> cyclic = dependencyCycles();
        Map<String, Snapshot> resolved = new LinkedHashMap<>();
        for (String id : dependencyOrder()) {
            OwnedDefinition owned = definitions.get(id);
            Definition definition = owned.definition();
            ModuleState ownerState = canonicalModuleStates.get(owned.ownerModuleId());
            State state;
            String reason;

            if (cyclic.contains(id)) {
                state = State.BLOCKED;
                reason = "Feature dependency cycle detected.";
            } else if (ownerState == ModuleState.DISABLED) {
                // A module disabled by configuration is an intentional off state,
                // not a dependency failure that should generate a warning.
                state = State.DISABLED;
                reason = "Owning module is disabled.";
            } else if (ownerState != ModuleState.ENABLED
                    && ownerState != ModuleState.ENABLING) {
                state = State.BLOCKED;
                reason = ownerState == null ? "Owning module is not registered."
                        : "Owning module is not available (" + ownerState + ").";
            } else if (!configValues.getOrDefault(definition.configPath(), definition.enabledByDefault())) {
                state = State.DISABLED;
                reason = "Feature disabled by configuration.";
            } else {
                String missing = definition.dependencies().stream()
                        .filter(dependency -> !definitions.containsKey(dependency)).findFirst().orElse(null);
                if (missing != null) {
                    state = State.BLOCKED;
                    reason = "Required feature is not registered: " + missing + ".";
                } else {
                    String unavailable = definition.dependencies().stream().filter(dependency -> {
                        Snapshot snapshot = resolved.get(dependency);
                        return snapshot == null || snapshot.state() != State.ENABLED;
                    }).findFirst().orElse(null);
                    if (unavailable != null) {
                        state = State.BLOCKED;
                        reason = "Required feature is unavailable: " + unavailable + ".";
                    } else {
                        state = State.ENABLED;
                        reason = "All module, configuration and feature dependencies are available.";
                    }
                }
            }
            resolved.put(id, new Snapshot(id, owned.ownerModuleId(), state, reason, definition.dependencies()));
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(resolved));
    }

    private List<String> dependencyOrder() {
        Map<String, Integer> indegree = new LinkedHashMap<>();
        Map<String, List<String>> dependants = new LinkedHashMap<>();
        definitions.keySet().forEach(id -> { indegree.put(id, 0); dependants.put(id, new ArrayList<>()); });
        definitions.forEach((id, owned) -> {
            for (String dependency : owned.definition().dependencies()) {
                if (definitions.containsKey(dependency)) {
                    indegree.put(id, indegree.get(id) + 1);
                    dependants.get(dependency).add(id);
                }
            }
        });
        List<String> ready = new ArrayList<>();
        indegree.forEach((id, count) -> { if (count == 0) ready.add(id); });
        List<String> ordered = new ArrayList<>(definitions.size());
        for (int index = 0; index < ready.size(); index++) {
            String id = ready.get(index);
            ordered.add(id);
            for (String dependant : dependants.get(id)) {
                int remaining = indegree.compute(dependant, (key, value) -> value - 1);
                if (remaining == 0) ready.add(dependant);
            }
        }
        for (String id : definitions.keySet()) if (!ordered.contains(id)) ordered.add(id);
        return List.copyOf(ordered);
    }

    private Set<String> dependencyCycles() {
        Set<String> complete = new HashSet<>(), active = new HashSet<>();
        Set<String> cyclic = new LinkedHashSet<>();
        List<String> path = new ArrayList<>();
        for (String id : definitions.keySet()) visit(id, complete, active, cyclic, path);
        return Collections.unmodifiableSet(cyclic);
    }

    private void visit(String id, Set<String> complete, Set<String> active, Set<String> cyclic, List<String> path) {
        if (complete.contains(id)) return;
        if (active.contains(id)) {
            int start = path.indexOf(id);
            if (start >= 0) cyclic.addAll(path.subList(start, path.size()));
            return;
        }
        active.add(id);
        path.add(id);
        for (String dependency : definitions.get(id).definition().dependencies()) {
            if (definitions.containsKey(dependency)) visit(dependency, complete, active, cyclic, path);
        }
        path.remove(path.size() - 1);
        active.remove(id);
        complete.add(id);
    }

    private static List<String> normaliseDependencies(List<String> dependencies) {
        Objects.requireNonNull(dependencies, "dependencies");
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String dependency : dependencies) {
            String id = normaliseId(dependency, "feature dependency ID");
            if (!normalized.add(id)) throw new IllegalArgumentException("Duplicate feature dependency ID: " + id);
        }
        return List.copyOf(normalized);
    }

    private static String normaliseId(String value, String label) {
        if (value == null) throw new IllegalArgumentException(label + " cannot be null.");
        String id = value.trim().toLowerCase(Locale.ROOT);
        if (!ID.matcher(id).matches()) throw new IllegalArgumentException("Invalid " + label + ": " + value);
        return id;
    }

    private record OwnedDefinition(String ownerModuleId, Definition definition) { }
}
