package com.platinum.core.trade;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TradeEscrowLedgerTest {
    @TempDir Path directory;

    @Test
    void committedOffersRemainPendingUntilDeliveryIsRecorded() throws Exception {
        Path file = directory.resolve("escrow.yml");
        TradeEscrowLedger ledger = new TradeEscrowLedger(file);
        UUID owner = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        String session = ledger.createSession(owner, recipient);
        String offer = ledger.addOffer(session, owner, 4, new ItemStack(Material.DIAMOND, 3));

        ledger.commitSession(session);

        var pending = ledger.pendingFor(recipient);
        assertEquals(1, pending.size());
        assertEquals(offer, pending.get(0).id());
        assertEquals(TradeEscrowLedger.OfferState.DELIVERY_PENDING, pending.get(0).state());
        ledger.markDelivered(offer);
        assertEquals(TradeEscrowLedger.OfferState.DELIVERED, ledger.state(offer));
    }

    @Test
    void openSessionIsSafelyReturnedAfterRestart() throws Exception {
        Path file = directory.resolve("escrow.yml");
        UUID owner = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        TradeEscrowLedger first = new TradeEscrowLedger(file);
        String session = first.createSession(owner, recipient);
        String offer = first.addOffer(session, owner, 2, new ItemStack(Material.EMERALD, 5));

        TradeEscrowLedger restarted = new TradeEscrowLedger(file);

        var returned = restarted.pendingFor(owner);
        assertEquals(1, returned.size());
        assertEquals(offer, returned.get(0).id());
        assertEquals(TradeEscrowLedger.OfferState.RETURN_PENDING, returned.get(0).state());
    }

    @Test
    void corruptPrimaryRecoversFromValidatedBackup() throws Exception {
        Path file = directory.resolve("escrow.yml");
        UUID owner = UUID.randomUUID();
        UUID recipient = UUID.randomUUID();
        TradeEscrowLedger first = new TradeEscrowLedger(file);
        String session = first.createSession(owner, recipient);
        String offer = first.addOffer(session, owner, 1, new ItemStack(Material.GOLD_INGOT, 2));
        Files.copy(file, directory.resolve("escrow.yml.bak"), StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(file, "sessions: [broken\n");

        TradeEscrowLedger recovered = new TradeEscrowLedger(file);

        assertTrue(Files.readString(file).contains("RETURN_PENDING"));
        assertEquals(offer, recovered.pendingFor(owner).get(0).id());
    }

    @Test
    void refusesToStartWhenBothLedgerCopiesAreInvalid() throws Exception {
        Path file = directory.resolve("escrow.yml");
        Files.writeString(file, "sessions: [primary\n");
        Files.writeString(directory.resolve("escrow.yml.bak"), "sessions: [backup\n");

        assertThrows(IOException.class, () -> new TradeEscrowLedger(file));
        assertTrue(Files.readString(file).contains("primary"));
    }
}
