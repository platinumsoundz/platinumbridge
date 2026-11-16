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
    void rejectsMissingScopeBeforeBootstrapHasCapturedItsStorageScope() {
        assertThrows(NullPointerException.class,
                () -> Platinum.requireLivePluginResourceCopyScope(null));
    }
}
