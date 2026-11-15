package com.platinum.core.marketplace;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.platinum.test.MockBukkitExtension;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockBukkitExtension.class)
class MarketplaceLedgerTest {
    @TempDir Path temporaryDirectory;

    private MarketplaceLedger open() throws Exception {
        return new MarketplaceLedger(temporaryDirectory.resolve("marketplace.yml"));
    }


    @Test
    void rejectsSymlinkedPrimaryAndBackupWhileRecoveringFromSafeBackup() throws Exception {
        Path file = temporaryDirectory.resolve("marketplace.yml");
        Path backup = temporaryDirectory.resolve("marketplace.yml.bak");
        Path outside = temporaryDirectory.resolve("outside.yml");
        Files.writeString(outside, "external target must remain untouched");
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = new MarketplaceLedger(file);
        ledger.createListing(id, UUID.randomUUID(), "Seller", "misc",
                new BigDecimal("5.00"), 100L, 10_000L, 0, new ItemStack(Material.STONE));

        try {
            Files.delete(file);
            Files.createSymbolicLink(file, outside);
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }

        MarketplaceLedger recovered = new MarketplaceLedger(file);
        assertNotNull(recovered.listing(id));
        assertEquals("external target must remain untouched", Files.readString(outside));

        Files.delete(backup);
        Files.createSymbolicLink(backup, outside);
        assertThrows(java.io.IOException.class, () -> new MarketplaceLedger(file));
    }

    @Test
    void rejectsMarketplaceLedgerInsideSymlinkedParentDirectory() throws Exception {
        Path real = temporaryDirectory.resolve("real-marketplace");
        Files.createDirectory(real);
        Path linked = temporaryDirectory.resolve("linked-marketplace");
        try {
            Files.createSymbolicLink(linked, real.getFileName());
        } catch (UnsupportedOperationException | SecurityException | java.io.IOException unsupported) {
            Assumptions.assumeTrue(false, "Symbolic links are not supported in this test environment.");
            return;
        }
        assertThrows(java.io.IOException.class,
                () -> new MarketplaceLedger(linked.resolve("marketplace.yml")));
        assertFalse(Files.exists(real.resolve("marketplace.yml")));
    }

    @Test
    void listingSettlementCreatesOneDurableMailboxParcelAndReceipt() throws Exception {
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "building", new BigDecimal("50.00"),
                100L, 10_000L, 3, new ItemStack(Material.DIAMOND, 4));
        ledger.activate(id);
        ledger.beginSettlement(id, buyer, new BigDecimal("45.00"), new BigDecimal("2.25"),
                "marketplace:settle:" + id, null);
        ledger.completeSettlement(id, 500L);

        MarketplaceLedger reopened = open();
        assertEquals(MarketplaceLedger.ListingState.SOLD, reopened.listing(id).state());
        var parcels = reopened.pendingParcels(buyer);
        assertEquals(1, parcels.size());
        assertEquals(Material.DIAMOND, parcels.getFirst().item().getType());
        assertEquals(4, parcels.getFirst().item().getAmount());
        assertEquals(1, reopened.receiptsFor(buyer, 10).size());
        assertEquals(new BigDecimal("42.75"), reopened.receiptsFor(seller, 10).getFirst().net());
        var summary = reopened.summary();
        assertEquals(0, summary.activeListings());
        assertEquals(1, summary.completedSales());
        assertEquals(new BigDecimal("45.00"), summary.grossSales());
        assertEquals(new BigDecimal("2.25"), summary.fees());
        assertEquals(1, summary.pendingParcels());
    }

    @Test
    void pendingOfferCanBeAcceptedAndOtherOffersAreClosedOnSettlement() throws Exception {
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID(), other = UUID.randomUUID();
        String id = UUID.randomUUID().toString(), offerId = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("100.00"),
                100L, 10_000L, 2, new ItemStack(Material.EMERALD));
        ledger.activate(id);
        ledger.addOffer(id, offerId, buyer, new BigDecimal("75.00"), 200L, 9_000L);
        ledger.addOffer(id, UUID.randomUUID().toString(), other, new BigDecimal("80.00"), 200L, 9_000L);
        ledger.beginSettlement(id, buyer, new BigDecimal("75.00"), new BigDecimal("3.75"),
                "marketplace:settle:" + id, offerId);
        ledger.completeSettlement(id, 600L);

        assertEquals(MarketplaceLedger.OfferState.ACCEPTED, ledger.offer(id, offerId).state());
        assertEquals(1, ledger.offersForListing(id).stream()
                .filter(value -> value.state() == MarketplaceLedger.OfferState.DECLINED).count());
    }

    @Test
    void duplicateOfferIdentifierCannotOverwriteAnExistingOffer() throws Exception {
        UUID seller = UUID.randomUUID(), firstBuyer = UUID.randomUUID(), secondBuyer = UUID.randomUUID();
        String listingId = UUID.randomUUID().toString(), offerId = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(listingId, seller, "Seller", "misc", new BigDecimal("20.00"),
                100L, 10_000L, 2, new ItemStack(Material.EMERALD));
        ledger.activate(listingId);
        ledger.addOffer(listingId, offerId, firstBuyer, new BigDecimal("15.00"), 200L, 9_000L);
        assertThrows(IllegalArgumentException.class, () -> ledger.addOffer(listingId, offerId,
                secondBuyer, new BigDecimal("18.00"), 300L, 9_000L));
        assertEquals(firstBuyer, ledger.offer(listingId, offerId).buyer());
    }

    @Test
    void cancellingListingReturnsEscrowedItemThroughMailbox() throws Exception {
        UUID seller = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.IRON_INGOT, 12));
        ledger.activate(id);
        ledger.returnListing(id, false);

        var returned = ledger.pendingParcels(seller);
        assertEquals(1, returned.size());
        assertEquals(12, returned.getFirst().item().getAmount());
        assertEquals(MarketplaceLedger.ListingState.CANCELLED, ledger.listing(id).state());
    }

    @Test
    void settlementReservationCannotBeClaimedTwice() throws Exception {
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.GOLD_INGOT));
        ledger.activate(id);
        ledger.beginSettlement(id, buyer, new BigDecimal("10.00"), new BigDecimal("0.50"),
                "marketplace:settle:" + id, null);
        assertThrows(IllegalStateException.class, () -> ledger.beginSettlement(id, buyer,
                new BigDecimal("10.00"), new BigDecimal("0.50"), "marketplace:settle:" + id, null));
    }

    @Test
    void simultaneousBuyersCanReserveOnlyOneListing() throws Exception {
        UUID seller = UUID.randomUUID(), buyerOne = UUID.randomUUID(), buyerTwo = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.GOLD_INGOT));
        ledger.activate(id);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> {
                start.await();
                try {
                    ledger.beginSettlement(id, buyerOne, new BigDecimal("10.00"), new BigDecimal("0.50"),
                            "marketplace:settle:" + id, null);
                    return true;
                } catch (IllegalStateException | java.io.IOException rejected) {
                    return false;
                }
            });
            var second = pool.submit(() -> {
                start.await();
                try {
                    ledger.beginSettlement(id, buyerTwo, new BigDecimal("10.00"), new BigDecimal("0.50"),
                            "marketplace:settle:" + id, null);
                    return true;
                } catch (IllegalStateException | java.io.IOException rejected) {
                    return false;
                }
            });
            start.countDown();
            assertEquals(1, (first.get() ? 1 : 0) + (second.get() ? 1 : 0));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void corruptPrimaryRecoversLastKnownGoodBackup() throws Exception {
        UUID seller = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        Path file = temporaryDirectory.resolve("marketplace.yml");
        MarketplaceLedger ledger = new MarketplaceLedger(file);
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.IRON_INGOT));
        ledger.activate(id);
        Path backup = file.resolveSibling("marketplace.yml.bak");
        String verifiedBackup = Files.readString(backup);
        Files.writeString(file, "listings: [this is not valid yaml");
        MarketplaceLedger recovered = new MarketplaceLedger(file);
        assertEquals(MarketplaceLedger.ListingState.ACTIVE, recovered.listing(id).state());
        assertEquals(verifiedBackup, Files.readString(file),
                "restored primary must match the independently validated backup candidate");
        assertEquals(verifiedBackup, Files.readString(backup),
                "recovery must never modify the known-good backup");
    }

    @Test
    void corruptPrimaryIsArchivedBeforeKnownGoodBackupIsRestored() throws Exception {
        UUID seller = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        Path file = temporaryDirectory.resolve("marketplace.yml");
        MarketplaceLedger ledger = new MarketplaceLedger(file);
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.IRON_INGOT));
        ledger.activate(id);
        Files.writeString(file, "listings: [damaged primary snapshot");
        String damaged = Files.readString(file);

        MarketplaceLedger recovered = new MarketplaceLedger(file);

        assertEquals(MarketplaceLedger.ListingState.ACTIVE, recovered.listing(id).state());
        try (var files = Files.list(temporaryDirectory)) {
            Path archive = files.filter(candidate -> candidate.getFileName().toString()
                    .startsWith("marketplace.yml.corrupt-")).findFirst().orElseThrow();
            assertEquals(damaged, Files.readString(archive));
        }
    }

    @Test
    void recoveryBackupRetainsSettlementReservationAcrossPrimaryCorruption() throws Exception {
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        Path file = temporaryDirectory.resolve("marketplace.yml");
        MarketplaceLedger ledger = new MarketplaceLedger(file);
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.GOLD_INGOT));
        ledger.activate(id);
        ledger.beginSettlement(id, buyer, new BigDecimal("10.00"), new BigDecimal("0.50"),
                "marketplace:settle:" + id, null);

        Files.writeString(file, "listings: [corrupt primary");
        MarketplaceLedger recovered = new MarketplaceLedger(file);

        assertEquals(MarketplaceLedger.ListingState.SETTLING, recovered.listing(id).state());
        assertEquals(buyer, recovered.listing(id).buyer());
        assertTrue(Files.readString(file).contains("SETTLING"));
    }

    @Test
    void deliveredMailboxParcelIsNoLongerPendingAfterRestart() throws Exception {
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.IRON_INGOT));
        ledger.activate(id);
        ledger.beginSettlement(id, buyer, new BigDecimal("10.00"), new BigDecimal("0.50"),
                "marketplace:settle:" + id, null);
        ledger.completeSettlement(id, 500L);
        String parcelId = "sale-" + id;
        ledger.markParcelDelivered(parcelId);
        ledger.markParcelDelivered(parcelId);
        assertTrue(open().pendingParcels(buyer).isEmpty());
    }

    @Test
    void rejectsNonCanonicalLedgerIdentifiersAndUnexpectedRootSections() throws Exception {
        Path file = temporaryDirectory.resolve("marketplace.yml");
        org.bukkit.configuration.file.YamlConfiguration invalid =
                new org.bukkit.configuration.file.YamlConfiguration();
        invalid.set("listings.------------------------------------.state", "ACTIVE");
        invalid.save(file.toFile());
        assertThrows(java.io.IOException.class, () -> new MarketplaceLedger(file));

        invalid = new org.bukkit.configuration.file.YamlConfiguration();
        invalid.set("unexpected", true);
        invalid.save(file.toFile());
        assertThrows(java.io.IOException.class, () -> new MarketplaceLedger(file));
    }

    @Test
    void settlementMustMatchTheSelectedPendingOffer() throws Exception {
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID(), otherBuyer = UUID.randomUUID();
        String id = UUID.randomUUID().toString(), offerId = UUID.randomUUID().toString();
        MarketplaceLedger ledger = open();
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("20.00"),
                100L, 10_000L, 4, new ItemStack(Material.EMERALD));
        ledger.activate(id);
        ledger.addOffer(id, offerId, buyer, new BigDecimal("15.00"), 200L, 9_000L);

        assertThrows(IllegalStateException.class, () -> ledger.beginSettlement(id, otherBuyer,
                new BigDecimal("15.00"), new BigDecimal("0.75"), "marketplace:settle:" + id, offerId));
        assertThrows(IllegalStateException.class, () -> ledger.beginSettlement(id, buyer,
                new BigDecimal("14.00"), new BigDecimal("0.70"), "marketplace:settle:" + id, offerId));
        assertThrows(IllegalStateException.class, () -> ledger.beginSettlement(id, buyer,
                new BigDecimal("15.00"), new BigDecimal("0.75"), "wrong-transaction", offerId));

        ledger.beginSettlement(id, buyer, new BigDecimal("15.00"), new BigDecimal("0.75"),
                "marketplace:settle:" + id, offerId);
        assertEquals(MarketplaceLedger.ListingState.SETTLING, open().listing(id).state());
    }

    @Test
    void rejectsSettlementTransactionThatDoesNotMatchItsListing() throws Exception {
        Path file = temporaryDirectory.resolve("marketplace.yml");
        UUID seller = UUID.randomUUID(), buyer = UUID.randomUUID();
        String id = UUID.randomUUID().toString();
        MarketplaceLedger ledger = new MarketplaceLedger(file);
        ledger.createListing(id, seller, "Seller", "misc", new BigDecimal("10.00"),
                100L, 10_000L, 4, new ItemStack(Material.GOLD_INGOT));
        ledger.activate(id);
        ledger.beginSettlement(id, buyer, new BigDecimal("10.00"), new BigDecimal("0.50"),
                "marketplace:settle:" + id, null);
        Files.deleteIfExists(file.resolveSibling("marketplace.yml.bak"));
        org.bukkit.configuration.file.YamlConfiguration invalid =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file.toFile());
        invalid.set("listings." + id + ".settlement.transaction",
                "marketplace:settle:" + UUID.randomUUID());
        invalid.save(file.toFile());

        assertThrows(java.io.IOException.class, () -> new MarketplaceLedger(file));
    }

    @Test
    void refusesInvalidListingPriceAndMalformedIds() throws Exception {
        MarketplaceLedger ledger = open();
        assertThrows(IllegalArgumentException.class, () -> ledger.createListing("bad", UUID.randomUUID(),
                "Seller", "misc", BigDecimal.ZERO, 100L, 200L, 0, new ItemStack(Material.STONE)));
    }
}
