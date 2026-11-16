package com.platinum.core.setup;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TestModeStorageScopeTest {

    @Test
    void liveScopeHasNoTestSessionAndStableLiveNamespace() {
        TestModeStorageScope scope = TestModeStorageScope.live();

        assertFalse(scope.isTest());
        assertNull(scope.testSessionId());
        assertEquals("live", scope.namespaceSegment());
        assertSame(scope, TestModeStorageScope.live());
    }

    @Test
    void testScopeRequiresAndRetainsItsUniqueSessionIdentity() {
        UUID sessionId = UUID.randomUUID();
        TestModeStorageScope scope = TestModeStorageScope.test(sessionId);

        assertTrue(scope.isTest());
        assertEquals(sessionId, scope.testSessionId());
        assertEquals("test-" + sessionId, scope.namespaceSegment());
        assertNotEquals(TestModeStorageScope.live().namespaceSegment(), scope.namespaceSegment());
    }

    @Test
    void invalidScopeCombinationsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new TestModeStorageScope(TestModeStorageScope.Kind.LIVE, UUID.randomUUID()));
        assertThrows(IllegalArgumentException.class,
                () -> new TestModeStorageScope(TestModeStorageScope.Kind.TEST, null));
        assertThrows(NullPointerException.class, () -> TestModeStorageScope.test(null));
        assertThrows(NullPointerException.class,
                () -> new TestModeStorageScope(null, null));
    }

    @Test
    void scopeIsAnImmutableValueAndCannotBeSwitchedInPlace() {
        UUID sessionId = UUID.randomUUID();
        TestModeStorageScope captured = TestModeStorageScope.test(sessionId);
        TestModeStorageScope live = TestModeStorageScope.live();

        assertEquals(sessionId, captured.testSessionId());
        assertTrue(captured.isTest());
        assertFalse(live.isTest());
        assertNotSame(captured, live);
    }
}
