package com.platinum.core.trade;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTradeConfigTest {
    @Test
    void nativePlayerTradingIsDisabledByDefaultUntilReleaseVerification()
            throws IOException, InvalidConfigurationException {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(stream, "config.yml must be present on the test classpath");
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            assertFalse(config.getBoolean("core.modules.trade.enabled"));
            assertFalse(config.getBoolean("core.trade.escrow-verified"));
        }
    }
}


class TradeEscrowLedgerTest {
    @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory;
    private static final java.util.UUID FIRST = java.util.UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final java.util.UUID SECOND = java.util.UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Test
    void openSessionIsCancelledOnRestartAndOffersReturnToOwner() throws Exception {
        java.nio.file.Path file = directory.resolve("escrow.yml");
        TradeEscrowLedger ledger = new TradeEscrowLedger(file);
        String session = ledger.createSession(FIRST, SECOND);
        String offer = ledger.addOffer(session, FIRST, 4, new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND, 3));

        TradeEscrowLedger recovered = new TradeEscrowLedger(file);
        TradeEscrowLedger.Offer pending = recovered.pendingFor(FIRST).getFirst();
        assertEquals(offer, pending.id());
        assertEquals(TradeEscrowLedger.OfferState.RETURN_PENDING, pending.state());
        assertEquals(3, pending.item().getAmount());
    }

    @Test
    void committedOfferIsRoutedToOtherParticipant() throws Exception {
        TradeEscrowLedger ledger = new TradeEscrowLedger(directory.resolve("escrow.yml"));
        String session = ledger.createSession(FIRST, SECOND);
        String offer = ledger.addOffer(session, FIRST, 2,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.IRON_INGOT, 8));
        ledger.commitSession(session);

        TradeEscrowLedger.Offer pending = ledger.pendingFor(SECOND).getFirst();
        assertEquals(offer, pending.id());
        assertEquals(TradeEscrowLedger.OfferState.DELIVERY_PENDING, pending.state());
        assertTrue(ledger.pendingFor(FIRST).isEmpty());
    }

    @Test
    void failedEscrowWriteRollsBackPhantomOfferInMemory() throws Exception {
        java.nio.file.Path file = directory.resolve("escrow.yml");
        TradeEscrowLedger ledger = new TradeEscrowLedger(file);
        String session = ledger.createSession(FIRST, SECOND);

        java.nio.file.Files.delete(file);
        java.nio.file.Files.createDirectory(file);
        assertThrows(java.io.IOException.class, () -> ledger.addOffer(session, FIRST, 1,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND, 1)));
        assertTrue(ledger.pendingFor(FIRST).isEmpty());
    }

    @Test
    void returnedOfferDoesNotBecomePartOfLaterTradeCommit() throws Exception {
        TradeEscrowLedger ledger = new TradeEscrowLedger(directory.resolve("escrow.yml"));
        String session = ledger.createSession(FIRST, SECOND);
        String returned = ledger.addOffer(session, FIRST, 1,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.STONE, 2));
        String traded = ledger.addOffer(session, SECOND, 2,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.GOLD_INGOT, 4));
        ledger.returnOffer(session, returned);
        ledger.commitSession(session);

        java.util.List<TradeEscrowLedger.Offer> pending = ledger.pendingFor(FIRST);
        assertTrue(pending.stream().anyMatch(offer -> offer.id().equals(returned)
                && offer.state() == TradeEscrowLedger.OfferState.RETURN_PENDING));
        assertTrue(pending.stream().anyMatch(offer -> offer.id().equals(traded)
                && offer.state() == TradeEscrowLedger.OfferState.DELIVERY_PENDING));
    }

    @Test
    void corruptPrimaryRecoversFromValidatedBackup() throws Exception {
        java.nio.file.Path file = directory.resolve("escrow.yml");
        TradeEscrowLedger ledger = new TradeEscrowLedger(file);
        String session = ledger.createSession(FIRST, SECOND);
        String offer = ledger.addOffer(session, FIRST, 1,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.GOLD_INGOT, 2));
        java.nio.file.Files.copy(file, directory.resolve("escrow.yml.bak"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        java.nio.file.Files.writeString(file, "sessions: [broken\\n");

        TradeEscrowLedger recovered = new TradeEscrowLedger(file);

        assertTrue(java.nio.file.Files.readString(file).contains("RETURN_PENDING"));
        assertEquals(offer, recovered.pendingFor(FIRST).getFirst().id());
    }

    @Test
    void rejectsSymlinkedPrimaryAndBackupPaths() throws Exception {
        java.nio.file.Path target = directory.resolve("target.yml");
        java.nio.file.Files.writeString(target, "sessions: {}\\n");
        java.nio.file.Path primary = directory.resolve("primary.yml");
        java.nio.file.Files.createSymbolicLink(primary, target.getFileName());
        assertThrows(java.io.IOException.class, () -> new TradeEscrowLedger(primary));

        java.nio.file.Path file = directory.resolve("backup-ledger.yml");
        new TradeEscrowLedger(file);
        java.nio.file.Path backup = directory.resolve("backup-ledger.yml.bak");
        java.nio.file.Files.createSymbolicLink(backup, target.getFileName());
        assertThrows(java.io.IOException.class, () -> new TradeEscrowLedger(file));
    }

    @Test
    void rejectsSymlinkedTemporaryAndParentPaths() throws Exception {
        java.nio.file.Path target = directory.resolve("target-dir");
        java.nio.file.Files.createDirectory(target);
        java.nio.file.Path linkedDirectory = directory.resolve("linked-dir");
        java.nio.file.Files.createSymbolicLink(linkedDirectory, target.getFileName());
        assertFalse(TradeEscrowLedger.isSafeLedgerPath(linkedDirectory.resolve("escrow.yml")));

        java.nio.file.Path file = directory.resolve("temp-ledger.yml");
        java.nio.file.Path temporary = directory.resolve("temp-ledger.yml.tmp");
        java.nio.file.Files.createSymbolicLink(temporary, directory.resolve("target.yml"));
        assertThrows(java.io.IOException.class, () -> new TradeEscrowLedger(file));
    }

    @Test
    void refusesToStartWhenBothLedgerCopiesAreInvalid() throws Exception {
        java.nio.file.Path file = directory.resolve("escrow.yml");
        java.nio.file.Files.writeString(file, "sessions: [primary\\n");
        java.nio.file.Files.writeString(directory.resolve("escrow.yml.bak"), "sessions: [backup\\n");

        assertThrows(java.io.IOException.class, () -> new TradeEscrowLedger(file));
        assertTrue(java.nio.file.Files.readString(file).contains("primary"));
    }

    @Test
    void semanticallyInvalidPrimaryRecoversOnlyFromValidatedBackup() throws Exception {
        java.nio.file.Path file = directory.resolve("semantic.yml");
        TradeEscrowLedger ledger = new TradeEscrowLedger(file);
        String session = ledger.createSession(FIRST, SECOND);
        String offer = ledger.addOffer(session, FIRST, 3,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND, 2));
        java.nio.file.Files.copy(file, directory.resolve("semantic.yml.bak"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        org.bukkit.configuration.file.YamlConfiguration invalid = new org.bukkit.configuration.file.YamlConfiguration();
        invalid.set("sessions." + session + ".first", FIRST.toString());
        invalid.set("sessions." + session + ".second", SECOND.toString());
        invalid.set("sessions." + session + ".state", "OPEN");
        invalid.set("sessions." + session + ".offers." + offer + ".owner", java.util.UUID.randomUUID().toString());
        invalid.set("sessions." + session + ".offers." + offer + ".source_slot", 3);
        invalid.set("sessions." + session + ".offers." + offer + ".item",
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND, 2));
        invalid.set("sessions." + session + ".offers." + offer + ".state", "OFFERED");
        invalid.save(file.toFile());

        TradeEscrowLedger recovered = new TradeEscrowLedger(file);

        assertEquals(offer, recovered.pendingFor(FIRST).getFirst().id());
        assertTrue(java.nio.file.Files.readString(file).contains("RETURN_PENDING"));
    }

    @Test
    void invalidUtf8LedgerIsRejectedWithoutReplacingTheSource() throws Exception {
        java.nio.file.Path file = directory.resolve("invalid-utf8.yml");
        byte[] invalid = new byte[] {(byte) 0xC3, (byte) 0x28};
        java.nio.file.Files.write(file, invalid);
        assertThrows(java.io.IOException.class, () -> new TradeEscrowLedger(file));
        assertArrayEquals(invalid, java.nio.file.Files.readAllBytes(file));
    }

    @Test
    void semanticallyInvalidPrimaryRecoversOnlyFromValidatedBackup() throws Exception {
        java.nio.file.Path file = directory.resolve("semantic.yml");
        TradeEscrowLedger ledger = new TradeEscrowLedger(file);
        String session = ledger.createSession(FIRST, SECOND);
        String offer = ledger.addOffer(session, FIRST, 3,
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND, 2));
        java.nio.file.Files.copy(file, directory.resolve("semantic.yml.bak"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        org.bukkit.configuration.file.YamlConfiguration invalid = new org.bukkit.configuration.file.YamlConfiguration();
        invalid.set("sessions." + session + ".first", FIRST.toString());
        invalid.set("sessions." + session + ".second", SECOND.toString());
        invalid.set("sessions." + session + ".state", "OPEN");
        invalid.set("sessions." + session + ".offers." + offer + ".owner", java.util.UUID.randomUUID().toString());
        invalid.set("sessions." + session + ".offers." + offer + ".source_slot", 3);
        invalid.set("sessions." + session + ".offers." + offer + ".item",
                new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND, 2));
        invalid.set("sessions." + session + ".offers." + offer + ".state", "OFFERED");
        invalid.save(file.toFile());

        TradeEscrowLedger recovered = new TradeEscrowLedger(file);

        assertEquals(offer, recovered.pendingFor(FIRST).getFirst().id());
        assertTrue(java.nio.file.Files.readString(file).contains("RETURN_PENDING"));
    }

    @Test
    void invalidUtf8LedgerIsRejectedWithoutReplacingTheSource() throws Exception {
        java.nio.file.Path file = directory.resolve("invalid-utf8.yml");
        byte[] invalid = new byte[] {(byte) 0xC3, (byte) 0x28};
        java.nio.file.Files.write(file, invalid);
        assertThrows(java.io.IOException.class, () -> new TradeEscrowLedger(file));
        assertArrayEquals(invalid, java.nio.file.Files.readAllBytes(file));
    }

}
