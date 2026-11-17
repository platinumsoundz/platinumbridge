package com.platinum.core.economy;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeEconomyProviderConcurrencyContractTest {

    @Test
    void balanceReadsAndSingleAccountMutationsShareTheProviderMonitor() throws Exception {
        assertSynchronized(NativeEconomyProvider.class.getMethod("balance", java.util.UUID.class));
        assertSynchronized(NativeEconomyProvider.class.getMethod("hasProcessedTransaction", String.class));
        assertSynchronized(NativeEconomyProvider.class.getMethod("transact",
                java.util.UUID.class, java.math.BigDecimal.class, String.class, boolean.class));
    }

    @Test
    void transfersAreSerializedByTheSameProviderMonitor() throws Exception {
        assertSynchronized(NativeEconomyProvider.class.getMethod("transfer",
                java.util.UUID.class, java.util.UUID.class, java.math.BigDecimal.class,
                java.math.BigDecimal.class, java.util.UUID.class, String.class));
        assertSynchronized(NativeEconomyProvider.class.getMethod("hasProcessedTransfer",
                java.util.UUID.class, java.util.UUID.class, java.math.BigDecimal.class,
                java.math.BigDecimal.class, java.util.UUID.class, String.class));
    }

    private static void assertSynchronized(Method method) {
        assertTrue(Modifier.isSynchronized(method.getModifiers()),
                () -> method.getName() + " must share the provider transaction monitor.");
    }
}
