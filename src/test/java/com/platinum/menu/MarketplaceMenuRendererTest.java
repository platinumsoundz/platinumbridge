package com.platinum.menu;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MarketplaceMenuRendererTest {
    private MarketplaceMenuRenderer.ListingEntry listing() {
        return new MarketplaceMenuRenderer.ListingEntry("listing-1",
                new ItemStack(Material.DIAMOND, 3), "125.00", "Seller", "Valuables");
    }

    @Test
    void listingSnapshotAndItemsAreDefensivelyCopied() {
        int[] slots = {10, 11};
        var listings = new java.util.ArrayList<>(List.of(listing()));
        var snapshot = new MarketplaceMenuRenderer.ListingSnapshot(
                0, 1, listings, slots, 45, 53, 49, 4);
        slots[0] = 1;
        listings.clear();
        assertArrayEquals(new int[]{10, 11}, snapshot.slots());
        assertEquals(1, snapshot.listings().size());
        ItemStack returned = snapshot.listings().get(0).item();
        returned.setAmount(1);
        assertEquals(3, snapshot.listings().get(0).item().getAmount());
    }

    @Test
    void validatesListingPagingAndConfirmationEvidence() {
        assertThrows(IllegalArgumentException.class, () -> new MarketplaceMenuRenderer.ListingSnapshot(
                1, 1, List.of(), new int[0], 45, 53, 49, 4));
        assertThrows(IllegalArgumentException.class, () -> new MarketplaceMenuRenderer.ListingSnapshot(
                0, 1, List.of(listing()), new int[0], 45, 53, 49, 4));
        assertThrows(IllegalArgumentException.class, () -> new MarketplaceMenuRenderer.ListingEntry(
                " ", new ItemStack(Material.DIAMOND), "1", "Seller", "Category"));
        assertThrows(IllegalArgumentException.class, () -> new MarketplaceMenuRenderer.ConfirmationSnapshot(
                Material.AIR, 1, "Seller", "1"));
        assertThrows(IllegalArgumentException.class, () -> new MarketplaceMenuRenderer.ConfirmationSnapshot(
                Material.DIAMOND, 1, " ", "1"));
    }
}
