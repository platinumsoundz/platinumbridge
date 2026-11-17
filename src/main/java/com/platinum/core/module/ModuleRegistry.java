package com.platinum.core.module;

import org.bukkit.plugin.java.JavaPlugin;
import com.platinum.api.event.PlatinumModuleReadinessChangedEvent;
import com.platinum.core.diagnostics.DiagnosticPhase;
import com.platinum.core.diagnostics.DiagnosticService;
import com.platinum.core.diagnostics.DiagnosticSeverity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Owns the lifecycle of first-party PlatinumBridge modules.
 *
 * Modules start in a stable dependency-resolved order and stop in the reverse
 * of that actual order. A failed module is rolled back without preventing
 * independent modules from starting.
 */
public final class ModuleRegistry {

    private final JavaPlugin plugin;
    private final DiagnosticService diagnostics;
    private final com.platinum.core.setup.TestModeStorageScope storageScope;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final FeatureRegistry featureRegistry = new FeatureRegistry();
    private Map<String, FeatureRegistry.Snapshot> featureSnapshots = Map.of();
    private Map<String, List<String>> moduleDependencies = Map.of();
    private boolean started;
    private boolean closed;
    /** Actual dependency-resolved startup order, used for reverse-order shutdown. */
    private List<String> lifecycleOrder = List.of();

    public record ModuleSnapshot(String id, String displayName, ModuleState state, String lastError) { }

    public ModuleRegistry(JavaPlugin plugin) {
        this(plugin, null, defaultStorageScope(plugin));
    }

    public ModuleRegistry(JavaPlugin plugin, DiagnosticService diagnostics) {
        this(plugin, diagnostics, defaultStorageScope(plugin));
    }

    private static com.platinum.core.setup.TestModeStorageScope defaultStorageScope(JavaPlugin plugin) {
        if (plugin instanceof com.platinum.Platinum platinum) return platinum.storageScope();
        return com.platinum.core.setup.TestModeStorageScope.live();
    }

    public ModuleRegistry(JavaPlugin plugin, DiagnosticService diagnostics,
                          com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.storageScope = Objects.requireNonNull(storageScope, "storageScope");
        if (diagnostics != null && !diagnostics.storageScope().equals(this.storageScope)) {
            throw new IllegalArgumentException("Module registry and diagnostic service must share the same immutable storage scope.");
        }
        // Keep registry lifecycle failures in the selected session report even
        // when a caller omits the optional diagnostics dependency.
        this.diagnostics = diagnostics != null ? diagnostics
                : new DiagnosticService(plugin.getLogger(), plugin.getDataFolder().toPath(), this.storageScope);
        if (this.storageScope.isTest()) {
            throw new IllegalStateException("Test Mode is unavailable: the complete isolation assessment and activation gate are not yet integrated.");
        }
    }

    /** Immutable storage scope shared by every module and bootstrap-owned gameplay service. */
    public com.platinum.core.setup.TestModeStorageScope storageScope() {
        return storageScope;
    }

    public synchronized void register(PlatinumModule module) {
        Objects.requireNonNull(module, "module");
        if (started || closed) {
            throw new IllegalStateException("Modules cannot be registered after startup has begun.");
        }

        String id = Objects.requireNonNull(module.id(), "module id").trim().toLowerCase(Locale.ROOT);
        if (!id.matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Invalid module id: " + id);
        }
        if (entries.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate module id: " + id);
        }
        featureRegistry.registerAll(id, Objects.requireNonNull(module.features(), "module features"));
        entries.put(id, new Entry(module));
    }

    /**
     * Constructs and registers one module without allowing a constructor or
     * registration failure to prevent independent modules from being checked.
     *
     * Returns null when this module could not be constructed or registered.
     * Modules depending on the missing ID will subsequently be marked BLOCKED.
     */
    public synchronized <T extends PlatinumModule> T registerSafely(
            String expectedId, Supplier<T> factory) {
        if (started || closed) {
            throw new IllegalStateException("Modules cannot be registered after startup has begun.");
        }
        String id = expectedId == null ? "core"
                : expectedId.trim().toLowerCase(Locale.ROOT);
        try {
            T module = Objects.requireNonNull(factory, "factory").get();
            Objects.requireNonNull(module, "module factory result");
            String actualId = Objects.requireNonNull(module.id(), "module id")
                    .trim().toLowerCase(Locale.ROOT);
            if (!id.equals(actualId)) {
                throw new IllegalArgumentException("Expected module ID '" + id
                        + "' but factory created '" + actualId + "'.");
            }
            register(module);
            return module;
        } catch (Exception | LinkageError failure) {
            String message = "Module construction or registration failed: " + safeMessage(failure);
            if (diagnostics == null) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE,
                        "[Modules] " + id + ": " + message, failure);
            } else {
                diagnose(DiagnosticSeverity.ERROR, id, DiagnosticPhase.MODULE_STARTUP, message, failure);
            }
            return null;
        }
    }

    public synchronized void enableAll() {
        if (closed) {
            throw new IllegalStateException("Module registry is closed.");
        }
        if (started) {
            return;
        }
        Map<String, ModuleState> previousStates = states();
        started = true;
        Map<String, List<String>> dependencyGraph = dependencyGraph();
        moduleDependencies = Collections.unmodifiableMap(new LinkedHashMap<>(dependencyGraph));
        java.util.Set<String> cyclicModules = dependencyCycles(dependencyGraph);
        lifecycleOrder = dependencyOrder(dependencyGraph);

        for (String id : lifecycleOrder) {
            Entry entry = entries.get(id);
            if (entry.state == ModuleState.FAILED) continue;
            if (cyclicModules.contains(id)) {
                entry.state = ModuleState.BLOCKED;
                entry.lastError = "Dependency cycle detected in the module graph.";
                diagnose(DiagnosticSeverity.ERROR, id, DiagnosticPhase.VALIDATION, entry.lastError, null);
                continue;
            }
            if (!plugin.getConfig().getBoolean("core.modules." + id + ".enabled", true)) {
                entry.state = ModuleState.DISABLED;
                if (diagnostics == null) {
                    plugin.getLogger().info("[Modules] Skipped disabled module " + id + ".");
                }
                diagnose(DiagnosticSeverity.INFO, id, DiagnosticPhase.MODULE_STARTUP,
                        "Module disabled by configuration.", null);
                continue;
            }

            List<String> unavailableDependencies = unavailableDependencies(
                    dependencyGraph.getOrDefault(id, List.of()), states());
            if (!unavailableDependencies.isEmpty()) {
                entry.state = ModuleState.BLOCKED;
                entry.lastError = "Required module(s) unavailable: " + String.join(", ", unavailableDependencies);
                if (diagnostics == null) {
                    plugin.getLogger().warning("[Modules] Blocked " + id + ": " + entry.lastError);
                }
                diagnose(DiagnosticSeverity.WARNING, id, DiagnosticPhase.MODULE_STARTUP,
                        entry.lastError, null);
                continue;
            }

            entry.context = new ModuleContext(plugin, id, diagnostics, storageScope);
            entry.state = ModuleState.ENABLING;
            resolveFeatureStates(false);

            try {
                entry.module.enable(entry.context);
                String blockedReason = entry.context.blockedReason().orElse(null);
                if (blockedReason != null) {
                    entry.state = ModuleState.BLOCKED;
                    entry.lastError = blockedReason;
                    diagnose(DiagnosticSeverity.WARNING, id, DiagnosticPhase.MODULE_STARTUP,
                            "Module intentionally blocked: " + blockedReason, null);
                    rollback(entry);
                    // rollback closes any resources created before the block was declared.
                    entry.state = ModuleState.BLOCKED;
                    entry.lastError = blockedReason;
                    continue;
                }
                entry.state = ModuleState.ENABLED;
                if (diagnostics == null) {
                    plugin.getLogger().info("[Modules] Enabled " + entry.module.displayName() + " (" + id + ").");
                }
                diagnose(DiagnosticSeverity.INFO, id, DiagnosticPhase.MODULE_STARTUP,
                        "Module enabled successfully.", null);
            } catch (Exception | LinkageError failure) {
                entry.state = ModuleState.FAILED;
                entry.lastError = safeMessage(failure);
                if (diagnostics == null) {
                    plugin.getLogger().severe("[Modules] Failed to enable " + id + ": " + entry.lastError);
                }
                diagnose(DiagnosticSeverity.ERROR, id, DiagnosticPhase.MODULE_STARTUP,
                        "Module failed to enable: " + entry.lastError, failure);
                rollback(entry);
            }
        }
        resolveFeatureStates(true);
        publishReadinessChanges(previousStates);
    }

    public synchronized void disableAll() {
        if (closed) {
            return;
        }
        Map<String, ModuleState> previousStates = states();
        List<String> reverse = new ArrayList<>(lifecycleOrder.isEmpty()
                ? entries.keySet() : lifecycleOrder);
        Collections.reverse(reverse);

        for (String id : reverse) {
            Entry entry = entries.get(id);
            if (entry.state == ModuleState.ENABLED || entry.state == ModuleState.DEGRADED) {
                entry.state = ModuleState.DISABLING;
                try {
                    entry.module.disable();
                } catch (Exception | LinkageError failure) {
                    entry.lastError = safeMessage(failure);
                    if (diagnostics == null) {
                        plugin.getLogger().warning("[Modules] Error disabling " + entry.module.id()
                                + ": " + entry.lastError);
                    }
                    diagnose(DiagnosticSeverity.WARNING, entry.module.id(), DiagnosticPhase.MODULE_SHUTDOWN,
                            "Module shutdown failed: " + entry.lastError, failure);
                } finally {
                    if (entry.context != null) {
                        entry.context.close();
                    }
                    entry.state = ModuleState.DISABLED;
                }
            } else {
                if (entry.context != null) {
                    entry.context.close();
                }
                if (entry.state == ModuleState.REGISTERED || entry.state == ModuleState.BLOCKED) {
                    entry.state = ModuleState.DISABLED;
                }
            }
        }
        closed = true;
        // Recompute the final closed-state snapshot without reporting normal shutdown
        // as a feature-validation failure.
        resolveFeatureStates(false);
        publishReadinessChanges(previousStates);
    }

    public synchronized ModuleState stateOf(String moduleId) {
        if (moduleId == null || moduleId.isBlank()) return null;
        Entry entry = entries.get(moduleId.trim().toLowerCase(Locale.ROOT));
        return entry == null ? null : entry.state;
    }

    public synchronized List<ModuleSnapshot> snapshots() {
        List<ModuleSnapshot> snapshot = new ArrayList<>();
        entries.forEach((id, entry) -> snapshot.add(new ModuleSnapshot(
                id, entry.module.displayName(), entry.state, entry.lastError)));
        return List.copyOf(snapshot);
    }

    public synchronized Map<String, ModuleState> states() {
        Map<String, ModuleState> snapshot = new LinkedHashMap<>();
        entries.forEach((id, entry) -> snapshot.put(id, entry.state));
        return Collections.unmodifiableMap(snapshot);
    }

    public synchronized Map<String, FeatureRegistry.Snapshot> featureSnapshots() {
        return featureSnapshots;
    }

    public synchronized boolean isFeatureEnabled(String featureId) {
        if (featureId == null || featureId.isBlank()) return false;
        FeatureRegistry.Snapshot snapshot = featureSnapshots.get(featureId.trim().toLowerCase(Locale.ROOT));
        return snapshot != null && snapshot.state() == FeatureRegistry.State.ENABLED;
    }

    /** Required module IDs for a registered module, in declaration order. */
    public synchronized List<String> dependenciesOf(String moduleId) {
        return dependenciesOf(moduleDependencies, moduleId);
    }

    /** Modules that require the supplied module, in stable registration order. */
    public synchronized List<String> dependantsOf(String moduleId) {
        return dependantsOf(moduleDependencies, moduleId);
    }

    static List<String> dependenciesOf(Map<String, List<String>> graph, String moduleId) {
        Objects.requireNonNull(graph, "graph");
        if (moduleId == null || moduleId.isBlank()) return List.of();
        return graph.getOrDefault(moduleId.trim().toLowerCase(Locale.ROOT), List.of());
    }

    static List<String> dependantsOf(Map<String, List<String>> graph, String moduleId) {
        Objects.requireNonNull(graph, "graph");
        if (moduleId == null || moduleId.isBlank()) return List.of();
        String target = moduleId.trim().toLowerCase(Locale.ROOT);
        return graph.entrySet().stream()
                .filter(entry -> entry.getValue().contains(target))
                .map(Map.Entry::getKey)
                .toList();
    }

    private void resolveFeatureStates(boolean reportBlockedFeatures) {
        Map<String, Boolean> configured = new LinkedHashMap<>();
        featureRegistry.definitions().values().forEach(definition -> configured.put(
                definition.configPath(), plugin.getConfig().getBoolean(
                        definition.configPath(), definition.enabledByDefault())));
        featureSnapshots = featureRegistry.resolve(states(), configured);
        if (reportBlockedFeatures) {
            featureSnapshots.values().stream()
                    .filter(snapshot -> snapshot.state() == FeatureRegistry.State.BLOCKED)
                    .forEach(snapshot -> diagnose(DiagnosticSeverity.WARNING, snapshot.id(),
                            DiagnosticPhase.VALIDATION, snapshot.reason(), null));
        }
    }

    private Map<String, List<String>> dependencyGraph() {
        Map<String, List<String>> graph = new LinkedHashMap<>();
        entries.forEach((id, entry) -> {
            try {
                graph.put(id, normalizeDependencies(entry.module.dependencies()));
            } catch (RuntimeException | LinkageError failure) {
                entry.state = ModuleState.FAILED;
                entry.lastError = "Could not read module dependencies: " + safeMessage(failure);
                graph.put(id, List.of());
                diagnose(DiagnosticSeverity.ERROR, id, DiagnosticPhase.VALIDATION,
                        entry.lastError, failure);
            }
        });
        return graph;
    }

    /**
     * Validates and canonicalises dependency declarations before the startup
     * graph is evaluated. Bad declarations fail only their declaring module;
     * they must never escape and abort the entire registry startup.
     */
    static List<String> normalizeDependencies(List<String> dependencies) {
        Objects.requireNonNull(dependencies, "module dependencies");
        java.util.LinkedHashSet<String> normalized = new java.util.LinkedHashSet<>();
        for (String dependency : dependencies) {
            if (dependency == null) {
                throw new IllegalArgumentException("Module dependency IDs cannot be null.");
            }
            String id = dependency.trim().toLowerCase(Locale.ROOT);
            if (!id.matches("[a-z0-9][a-z0-9._-]*")) {
                throw new IllegalArgumentException("Invalid module dependency ID: " + dependency);
            }
            if (!normalized.add(id)) {
                throw new IllegalArgumentException("Duplicate module dependency ID: " + id);
            }
        }
        return List.copyOf(normalized);
    }

    /**
     * Produces a stable topological startup order. Registration order is retained
     * whenever dependencies permit it. Missing dependency IDs are deliberately
     * ignored here so the normal availability check can mark that module BLOCKED;
     * cycle members and their dependants remain in stable registration order at
     * the end and cannot start until their requirements are enabled.
     */
    static List<String> dependencyOrder(Map<String, List<String>> graph) {
        Objects.requireNonNull(graph, "graph");
        Map<String, Integer> indegree = new LinkedHashMap<>();
        Map<String, List<String>> dependants = new LinkedHashMap<>();
        graph.keySet().forEach(id -> {
            indegree.put(id, 0);
            dependants.put(id, new ArrayList<>());
        });
        graph.forEach((id, dependencies) -> {
            for (String dependency : dependencies) {
                if (graph.containsKey(dependency)) {
                    indegree.put(id, indegree.get(id) + 1);
                    dependants.get(dependency).add(id);
                }
            }
        });
        List<String> ready = new ArrayList<>();
        indegree.forEach((id, count) -> { if (count == 0) ready.add(id); });
        List<String> ordered = new ArrayList<>(graph.size());
        for (int index = 0; index < ready.size(); index++) {
            String id = ready.get(index);
            ordered.add(id);
            for (String dependant : dependants.get(id)) {
                int remaining = indegree.compute(dependant, (key, value) -> value - 1);
                if (remaining == 0) ready.add(dependant);
            }
        }
        // Keep unresolved nodes visible to the startup pass; cycle detection and
        // dependency-state checks will safely block them with diagnostic reasons.
        for (String id : graph.keySet()) if (!ordered.contains(id)) ordered.add(id);
        return List.copyOf(ordered);
    }

    static java.util.Set<String> dependencyCycles(Map<String, List<String>> graph) {
        Objects.requireNonNull(graph, "graph");
        java.util.Set<String> complete = new java.util.HashSet<>();
        java.util.Set<String> active = new java.util.HashSet<>();
        java.util.Set<String> cyclic = new java.util.LinkedHashSet<>();
        List<String> path = new ArrayList<>();
        for (String id : graph.keySet()) visitDependency(id, graph, complete, active, cyclic, path);
        return java.util.Collections.unmodifiableSet(cyclic);
    }

    private static void visitDependency(String id, Map<String, List<String>> graph,
                                         java.util.Set<String> complete, java.util.Set<String> active,
                                         java.util.Set<String> cyclic, List<String> path) {
        if (complete.contains(id)) return;
        if (active.contains(id)) {
            int start = path.indexOf(id);
            if (start >= 0) cyclic.addAll(path.subList(start, path.size()));
            return;
        }
        active.add(id);
        path.add(id);
        for (String dependency : graph.getOrDefault(id, List.of())) {
            String normalized = dependency == null ? "" : dependency.trim().toLowerCase(Locale.ROOT);
            if (graph.containsKey(normalized)) {
                visitDependency(normalized, graph, complete, active, cyclic, path);
            }
        }
        path.remove(path.size() - 1);
        active.remove(id);
        complete.add(id);
    }

    static List<String> unavailableDependencies(PlatinumModule module,
                                                Map<String, ModuleState> currentStates) {
        Objects.requireNonNull(module, "module");
        return unavailableDependencies(module.dependencies(), currentStates);
    }

    static List<String> unavailableDependencies(List<String> dependencies,
                                                Map<String, ModuleState> currentStates) {
        Objects.requireNonNull(dependencies, "dependencies");
        Objects.requireNonNull(currentStates, "currentStates");
        return dependencies.stream()
                .map(dependency -> Objects.requireNonNull(dependency, "dependency")
                        .trim().toLowerCase(Locale.ROOT))
                .filter(dependency -> currentStates.get(dependency) != ModuleState.ENABLED)
                .toList();
    }

    private void publishReadinessChanges(Map<String, ModuleState> previousStates) {
        for (Map.Entry<String, Entry> stored : entries.entrySet()) {
            String id = stored.getKey();
            Entry entry = stored.getValue();
            ModuleState previous = previousStates.getOrDefault(id, ModuleState.REGISTERED);
            if (previous == entry.state) continue;
            try {
                plugin.getServer().getPluginManager().callEvent(
                        new PlatinumModuleReadinessChangedEvent(id, entry.module.displayName(),
                                previous.name(), entry.state.name(), entry.lastError));
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("[Modules] Could not publish readiness event for "
                        + id + ": " + safeMessage(failure));
            }
        }
    }

    private void rollback(Entry entry) {
        try {
            entry.module.disable();
        } catch (Exception | LinkageError cleanupFailure) {
            entry.lastError = safeMessage(cleanupFailure);
            if (diagnostics == null) {
                plugin.getLogger().warning("[Modules] Rollback failed for " + entry.module.id()
                        + ": " + entry.lastError);
            }
            diagnose(DiagnosticSeverity.ERROR, entry.module.id(), DiagnosticPhase.RECOVERY,
                    "Module startup rollback failed: " + entry.lastError, cleanupFailure);
        } finally {
            if (entry.context != null) {
                entry.context.close();
            }
        }
    }

    private void diagnose(DiagnosticSeverity severity, String system, DiagnosticPhase phase,
                          String message, Throwable failure) {
        if (diagnostics != null) {
            diagnostics.record(severity, system, phase, message, failure);
        }
    }

    private static String safeMessage(Throwable failure) {
        String message = failure.getMessage();
        if (message == null || message.isBlank()) message = failure.getClass().getSimpleName();
        return message.length() > 240 ? message.substring(0, 240) : message;
    }

    private static final class Entry {
        private final PlatinumModule module;
        private ModuleContext context;
        private ModuleState state = ModuleState.REGISTERED;
        private String lastError = "";

        private Entry(PlatinumModule module) {
            this.module = module;
        }
    }
}
