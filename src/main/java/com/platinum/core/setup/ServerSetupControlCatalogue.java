package com.platinum.core.setup;

import com.platinum.core.module.FeatureRegistry;
import com.platinum.core.module.ModuleRegistry;
import com.platinum.core.security.CapabilityService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Safe, read-only catalogue assembled from existing capability and feature
 * registries. It intentionally omits permission node values, private player
 * data, diagnostic exception text and execution actions.
 */
public final class ServerSetupControlCatalogue {
    public record Entry(
            String id,
            String source,
            String category,
            String description,
            String controllingRole,
            String status,
            String risk,
            boolean safePreviewSupported) {
        public Entry {
            id = requireText(id, "id");
            source = requireText(source, "source");
            category = requireText(category, "category");
            description = Objects.requireNonNullElse(description, "");
            controllingRole = requireText(controllingRole, "controllingRole");
            status = requireText(status, "status");
            risk = requireText(risk, "risk");
        }
    }

    private ServerSetupControlCatalogue() {}

    public static List<Entry> build(
            Map<String, CapabilityService.Capability> capabilities,
            List<ModuleRegistry.ModuleSnapshot> modules,
            Map<String, FeatureRegistry.Snapshot> features) {
        Objects.requireNonNull(capabilities, "capabilities");
        Objects.requireNonNull(modules, "modules");
        Objects.requireNonNull(features, "features");

        List<Entry> entries = new ArrayList<>();
        capabilities.values().forEach(capability -> {
            String id = capability.id();
            entries.add(new Entry(id, "CAPABILITY", categoryFor(id), capability.description(),
                    roleFor(id), "Registered; execution remains permission-gated",
                    riskFor(id), false));
        });
        for (ModuleRegistry.ModuleSnapshot module : modules) {
            String id = "module." + module.id();
            entries.add(new Entry(id, "MODULE", categoryFor(module.id()),
                    "First-party module: " + module.displayName(),
                    "Server administrator", module.state().name(),
                    riskFor(module.id()), false));
        }
        features.values().forEach(feature -> {
            String id = "feature." + feature.id();
            entries.add(new Entry(id, "FEATURE", categoryFor(feature.id()),
                    "Registered feature owned by module " + feature.ownerModuleId()
                            + ". This catalogue exposes status only.",
                    "Player or server role as separately configured", feature.state().name(),
                    riskFor(feature.id()), false));
        });

        TestModeIsolationRegistry.Snapshot isolation =
                new TestModeIsolationRegistry().snapshot();
        entries.add(new Entry("testmode.isolation", "TEST_MODE", "diagnostics",
                "Test Mode is unavailable. The source-defined isolation inventory is not yet connected to a durable owner-reviewed assessment workflow; no mode switch is exposed.",
                "Owner", "BLOCKED — " + isolation.blockers().size() + " isolation boundaries unverified",
                "CRITICAL", false));

        entries.sort(Comparator.comparing(Entry::category).thenComparing(Entry::id));
        return List.copyOf(entries);
    }

    public static List<Entry> inCategory(List<Entry> entries, String category) {
        Objects.requireNonNull(entries, "entries");
        String normalized = normalizeCategory(category);
        if ("all".equals(normalized)) return List.copyOf(entries);
        return entries.stream().filter(entry -> normalized.equals(entry.category())).toList();
    }

    public static boolean isKnownCategory(String category) {
        try {
            normalizeCategory(category);
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static String normalizeCategory(String value) {
        if (value == null || value.isBlank()) return "all";
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!List.of("all", "player", "moderator", "admin", "owner",
                "roles", "world", "diagnostics").contains(normalized)) {
            throw new IllegalArgumentException("Unknown catalogue category: " + value);
        }
        return normalized;
    }

    private static String categoryFor(String rawId) {
        String id = rawId.toLowerCase(Locale.ROOT);
        if (id.startsWith("moderator.")) return "moderator";
        if (id.startsWith("developer.")) return "owner";
        if (id.startsWith("vip.") || id.contains("permission") || id.contains("role")) return "roles";
        if (id.contains("diagnostic") || id.contains("health") || id.contains("performance")
                || id.contains("readiness") || id.contains("recovery")
                || id.equals("admin.modules") || id.equals("admin.platform")) return "diagnostics";
        if (id.contains("world") || id.contains("spawn") || id.contains("region")
                || id.contains("territory") || id.contains("claim") || id.contains("property")) return "world";
        if (id.startsWith("admin.")) return "admin";
        return "player";
    }

    private static String roleFor(String id) {
        if (id.startsWith("developer.")) return "Owner / Developer";
        if (id.startsWith("admin.")) return "Administrator";
        if (id.startsWith("moderator.")) return "Moderator";
        if (id.startsWith("vip.")) return "VIP";
        return "Player or separately configured role";
    }

    private static String riskFor(String id) {
        String normalized = id.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("developer.") || normalized.contains("ownership")
                || normalized.contains("credential") || normalized.contains("security")
                || normalized.contains("permission")) return "CRITICAL";
        if (normalized.startsWith("admin.") || normalized.contains("staff")
                || normalized.contains("economy.manage") || normalized.contains("world.delete")) return "HIGH";
        if (normalized.startsWith("moderator.")) return "MEDIUM";
        return "LOW";
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required");
        return value.trim();
    }
}
