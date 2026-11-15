package com.platinum.core.death;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TombstoneClaimFlowTest {
    @Test
    void persistsIntentAndSourceBeforeDeliveryAndFinalReceipt() {
        List<String> steps = new ArrayList<>();
        TombstoneClaimFlow.Outcome result = TombstoneClaimFlow.execute(
                () -> { steps.add("intent"); return true; },
                () -> { steps.add("source"); return true; },
                () -> { steps.add("delivery"); return true; },
                () -> { steps.add("receipt"); return true; });

        assertEquals(TombstoneClaimFlow.Outcome.COMMITTED, result);
        assertEquals(List.of("intent", "source", "delivery", "receipt"), steps);
    }

    @Test
    void failedIntentStopsBeforeAnySourceMutationOrDelivery() {
        List<String> steps = new ArrayList<>();
        TombstoneClaimFlow.Outcome result = TombstoneClaimFlow.execute(
                () -> { steps.add("intent"); return false; },
                () -> { steps.add("source"); return true; },
                () -> { steps.add("delivery"); return true; },
                () -> { steps.add("receipt"); return true; });

        assertEquals(TombstoneClaimFlow.Outcome.INTENT_FAILED, result);
        assertEquals(List.of("intent"), steps);
    }

    @Test
    void failedSourcePersistenceNeverStartsInventoryDelivery() {
        List<String> steps = new ArrayList<>();
        TombstoneClaimFlow.Outcome result = TombstoneClaimFlow.execute(
                () -> { steps.add("intent"); return true; },
                () -> { steps.add("source"); return false; },
                () -> { steps.add("delivery"); return true; },
                () -> { steps.add("receipt"); return true; });

        assertEquals(TombstoneClaimFlow.Outcome.SOURCE_UPDATE_FAILED, result);
        assertEquals(List.of("intent", "source"), steps);
    }

    @Test
    void uncertainDeliveryNeverCommitsTheFinalReceipt() {
        List<String> steps = new ArrayList<>();
        TombstoneClaimFlow.Outcome result = TombstoneClaimFlow.execute(
                () -> { steps.add("intent"); return true; },
                () -> { steps.add("source"); return true; },
                () -> { steps.add("delivery"); return false; },
                () -> { steps.add("receipt"); return true; });

        assertEquals(TombstoneClaimFlow.Outcome.DELIVERY_UNCERTAIN, result);
        assertEquals(List.of("intent", "source", "delivery"), steps);
    }

    @Test
    void finalReceiptFailureIsDistinctFromAnUncertainDelivery() {
        TombstoneClaimFlow.Outcome result = TombstoneClaimFlow.execute(
                () -> true, () -> true, () -> true, () -> false);

        assertEquals(TombstoneClaimFlow.Outcome.RECEIPT_FAILED, result);
    }
}
