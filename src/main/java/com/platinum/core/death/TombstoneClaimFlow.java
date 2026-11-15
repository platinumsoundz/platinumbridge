package com.platinum.core.death;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Enforces the durable intent -> source removal -> delivery -> receipt order. */
public final class TombstoneClaimFlow {
    public enum Outcome {
        INTENT_FAILED,
        SOURCE_UPDATE_FAILED,
        DELIVERY_UNCERTAIN,
        RECEIPT_FAILED,
        COMMITTED
    }

    private TombstoneClaimFlow() { }

    public static Outcome execute(BooleanSupplier persistIntent,
                                  BooleanSupplier persistSourceRemoval,
                                  BooleanSupplier deliver,
                                  BooleanSupplier persistReceipt) {
        Objects.requireNonNull(persistIntent, "persistIntent");
        Objects.requireNonNull(persistSourceRemoval, "persistSourceRemoval");
        Objects.requireNonNull(deliver, "deliver");
        Objects.requireNonNull(persistReceipt, "persistReceipt");
        if (!persistIntent.getAsBoolean()) return Outcome.INTENT_FAILED;
        if (!persistSourceRemoval.getAsBoolean()) return Outcome.SOURCE_UPDATE_FAILED;
        if (!deliver.getAsBoolean()) return Outcome.DELIVERY_UNCERTAIN;
        if (!persistReceipt.getAsBoolean()) return Outcome.RECEIPT_FAILED;
        return Outcome.COMMITTED;
    }
}
