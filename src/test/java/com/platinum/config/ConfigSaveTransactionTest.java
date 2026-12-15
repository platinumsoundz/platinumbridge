package com.platinum.config;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ConfigSaveTransactionTest {
    @Test
    void persistsSuccessfulMutation() {
        AtomicReference<String> value = new AtomicReference<>("before");
        AtomicInteger writes = new AtomicInteger();

        ConfigSaveTransaction.Result result = ConfigSaveTransaction.execute(
                () -> value.set("after"),
                () -> value.set("before"),
                writes::incrementAndGet);

        assertTrue(result.saved());
        assertEquals(ConfigSaveTransaction.Status.SAVED, result.status());
        assertEquals("after", value.get());
        assertEquals(1, writes.get());
        assertNull(result.failure());
    }

    @Test
    void restoresPreviousValueWhenPersistenceFails() {
        AtomicReference<String> value = new AtomicReference<>("before");
        RuntimeException storageFailure = new IllegalStateException("disk unavailable");

        ConfigSaveTransaction.Result result = ConfigSaveTransaction.execute(
                () -> value.set("after"),
                () -> value.set("before"),
                () -> { throw storageFailure; });

        assertEquals(ConfigSaveTransaction.Status.FAILED_ROLLED_BACK, result.status());
        assertEquals("before", value.get());
        assertSame(storageFailure, result.failure());
        assertNull(result.rollbackFailure());
    }

    @Test
    void reportsRollbackFailureWithoutHidingOriginalFailure() {
        RuntimeException storageFailure = new IllegalStateException("disk unavailable");
        RuntimeException rollbackFailure = new IllegalStateException("restore failed");

        ConfigSaveTransaction.Result result = ConfigSaveTransaction.execute(
                () -> { throw storageFailure; },
                () -> { throw rollbackFailure; },
                () -> fail("Persistence must not run after apply fails"));

        assertEquals(ConfigSaveTransaction.Status.FAILED_ROLLBACK_FAILED, result.status());
        assertSame(storageFailure, result.failure());
        assertSame(rollbackFailure, result.rollbackFailure());
        assertArrayEquals(new Throwable[] { rollbackFailure }, storageFailure.getSuppressed());
    }

    @Test
    void doesNotPersistWhenMutationFailsAndStillAttemptsRollback() {
        AtomicReference<String> value = new AtomicReference<>("before");
        AtomicInteger rollbacks = new AtomicInteger();
        AtomicInteger writes = new AtomicInteger();

        ConfigSaveTransaction.Result result = ConfigSaveTransaction.execute(
                () -> { value.set("partial"); throw new IllegalArgumentException("invalid"); },
                () -> { value.set("before"); rollbacks.incrementAndGet(); },
                writes::incrementAndGet);

        assertEquals(ConfigSaveTransaction.Status.FAILED_ROLLED_BACK, result.status());
        assertEquals("before", value.get());
        assertEquals(1, rollbacks.get());
        assertEquals(0, writes.get());
    }
}
