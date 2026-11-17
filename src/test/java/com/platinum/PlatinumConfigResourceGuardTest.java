package com.platinum;

import com.platinum.core.setup.TestModeStorageScope;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlatinumConfigResourceGuardTest {

    @Test
    void blocksEveryJavaPluginResourceCopyInTestScope() {
        TestModeStorageScope testScope = TestModeStorageScope.test(
                UUID.fromString("a3e0c22d-0f75-4f13-9a10-4a2d5c8f9e10"));

        assertThrows(IllegalStateException.class,
                () -> Platinum.requireLivePluginResourceCopyScope(testScope));
    }

    @Test
    void retainsHistoricalResourceCopyPermissionInLiveScope() {
        assertDoesNotThrow(() ->
                Platinum.requireLivePluginResourceCopyScope(TestModeStorageScope.live()));
    }

    @Test
    void detachedTestSnapshotCannotMutateTheLoadedLiveConfiguration() {
        org.bukkit.configuration.file.YamlConfiguration live =
                new org.bukkit.configuration.file.YamlConfiguration();
        live.set("core.setup.owner-uuid", "live-owner");
        org.bukkit.configuration.file.YamlConfiguration defaults =
                new org.bukkit.configuration.file.YamlConfiguration();
        defaults.set("core.network.server-id", "default-server");
        live.setDefaults(defaults);

        var detached = Platinum.detachedConfigSnapshot(live);
        detached.set("core.setup.owner-uuid", "test-owner");
        detached.set("core.network.server-id", "test-server");

        org.junit.jupiter.api.Assertions.assertEquals(
                "live-owner", live.getString("core.setup.owner-uuid"));
        org.junit.jupiter.api.Assertions.assertEquals(
                "default-server", live.getString("core.network.server-id"));
        org.junit.jupiter.api.Assertions.assertEquals(
                "test-server", detached.getString("core.network.server-id"));
        detached.getDefaults().set("core.network.server-id", "test-default-server");
        org.junit.jupiter.api.Assertions.assertEquals(
                "default-server", defaults.getString("core.network.server-id"));
    }

    @Test
    void rejectsMissingScopeBeforeBootstrapHasCapturedItsStorageScope() {
        assertThrows(NullPointerException.class,
                () -> Platinum.requireLivePluginResourceCopyScope(null));
    }
}
