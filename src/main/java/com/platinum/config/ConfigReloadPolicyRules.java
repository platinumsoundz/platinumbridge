package com.platinum.config;

import java.util.Collection;
import java.util.List;

/** Pure policy for deciding whether changed config paths may be applied live. */
public final class ConfigReloadPolicyRules {
    private ConfigReloadPolicyRules() { }

    public static List<String> unsupportedLivePaths(Collection<String> changedPaths) {
        if (changedPaths == null || changedPaths.isEmpty()) return List.of();
        return changedPaths.stream().filter(path ->
                ConfigSchema.reloadPolicy(path) != ConfigSchema.ReloadPolicy.LIVE).distinct().sorted().toList();
    }

    public static boolean mayReloadLive(Collection<String> changedPaths) {
        return unsupportedLivePaths(changedPaths).isEmpty();
    }
}
