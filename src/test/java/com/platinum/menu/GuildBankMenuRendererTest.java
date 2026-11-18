package com.platinum.menu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class GuildBankMenuRendererTest {

    @Test
    void overviewRequiresGuildBalanceAndRoleEvidence() {
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.OverviewSnapshot("", "10 Platinum", "MEMBER", false));
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.OverviewSnapshot("Builders", " ", "MEMBER", false));
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.OverviewSnapshot("Builders", "10 Platinum", "", false));
    }

    @Test
    void confirmationAcceptsOnlyKnownTransferActions() {
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.ConfirmationSnapshot("transfer", "10.00", "request", "PREPARED", false));
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.ConfirmationSnapshot("deposit", "10.00", "", "PREPARED", false));
    }

    @Test
    void receiptRejectsConflictingTerminalEvidence() {
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.ReceiptSnapshot(
                        "withdraw", "10.00", "request", "MANUAL_REVIEW", true, true));
    }

    @Test
    void snapshotsRequireCompleteDisplayEvidence() {
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.ReceiptSnapshot("deposit", null, "request", "COMMITTED", true, false));
        assertThrows(IllegalArgumentException.class,
                () -> new GuildBankMenuRenderer.ConfirmationSnapshot("withdraw", "10.00", "request", " ", false));
    }
}
