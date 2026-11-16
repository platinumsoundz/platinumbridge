package com.platinum.core.recovery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecoveryReceiptPolicyTest {
    @Test
    void forgeRefundRequiresBothExactReceiptsAndACompletedSupportedLookup() {
        assertTrue(RecoveryReceiptPolicy.canConfirmForgeRefund(true, true, true, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmForgeRefund(false, true, true, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmForgeRefund(true, false, true, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmForgeRefund(true, true, false, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmForgeRefund(true, true, true, false));
    }

    @Test
    void guildBankCommitRequiresExactTransferReceiptAndCompletedSupportedLookup() {
        assertTrue(RecoveryReceiptPolicy.canConfirmGuildBankCommit(true, true, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmGuildBankCommit(false, true, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmGuildBankCommit(true, false, true));
        assertFalse(RecoveryReceiptPolicy.canConfirmGuildBankCommit(true, true, false));
    }
}
