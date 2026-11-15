package com.platinum.core.marketplace;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyService;
import com.platinum.core.economy.EconomyTransferResult;
import com.platinum.core.module.ModuleContext;
import com.platinum.core.transaction.MarkedInventoryReceipt;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Player storefronts, fixed-price listings, offers, settlement and durable mailbox. */
public final class MarketplaceService implements Listener {
    private static final BigDecimal MAX_PRICE = new BigDecimal("1000000000000.00");

    public record ListingView(String id, UUID seller, String sellerName, String category,
                              BigDecimal price, long expiresAt, ItemStack item,
                              int pendingOffers) {
        public ListingView { item = item.clone(); }
        @Override public ItemStack item() { return item.clone(); }
    }
    public record OfferView(String id, String listingId, UUID buyer, BigDecimal amount,
                            long expiresAt, String state) { }
    public record CreateResult(boolean successful, String listingId, String message) { }
    public record PurchaseResult(boolean successful, String message) { }
    public record AnalyticsSummary(int activeListings, int pendingOffers, int pendingParcels,
                                   int completedSales, BigDecimal grossSales, BigDecimal fees,
                                   BigDecimal minimumAsk, BigDecimal averageAsk, BigDecimal maximumAsk) { }

    private final Platinum plugin;
    private final ModuleContext moduleContext;
    private final EconomyService economy;
    private final MarketplaceLedger ledger;
    private final NamespacedKey escrowKey;
    private final NamespacedKey deliveryKey;
    private boolean unsupportedSettlementRecoveryWarned;

    public MarketplaceService(ModuleContext moduleContext, EconomyService economy) {
        this.moduleContext = Objects.requireNonNull(moduleContext, "moduleContext");
        this.plugin = (Platinum) moduleContext.plugin();
        this.economy = Objects.requireNonNull(economy, "economy");
        try {
            this.ledger = new MarketplaceLedger(plugin.getDataFolder().toPath().resolve("marketplace/marketplace.yml"));
        } catch (IOException failure) {
            throw new IllegalStateException("Could not open durable marketplace ledger.", failure);
        }
        this.escrowKey = new NamespacedKey(plugin, "marketplace_listing_escrow");
        this.deliveryKey = new NamespacedKey(plugin, "marketplace_mail_delivery");
        recoverSettlements();
    }

    public CreateResult createListing(Player seller, int sourceSlot, BigDecimal rawPrice,
                                      String rawCategory, long durationHours) {
        requirePrimaryThread();
        if (!enabled()) return new CreateResult(false, null, "The marketplace is disabled.");
        if (seller == null || !seller.isOnline()) return new CreateResult(false, null, "You must be online.");
        if (sourceSlot < 0 || sourceSlot >= 36) return new CreateResult(false, null, "Choose an item from your main inventory.");
        BigDecimal price;
        try {
            if (rawPrice == null || rawPrice.signum() <= 0 || rawPrice.compareTo(MAX_PRICE) > 0) {
                return new CreateResult(false, null, "Price must be positive and within the economy limit.");
            }
            price = rawPrice.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException invalid) {
            return new CreateResult(false, null, "Prices can have at most two decimal places.");
        }
        String category = rawCategory == null ? "misc" : rawCategory.trim().toLowerCase(Locale.ROOT);
        if (!category.matches("[a-z0-9_-]{1,24}")) {
            return new CreateResult(false, null, "Category must use 1–24 letters, numbers, dashes or underscores.");
        }
        long duration = Math.max(1L, Math.min(720L, durationHours));
        long now = System.currentTimeMillis();
        long expiresAt = Math.addExact(now, Math.multiplyExact(duration, 3_600_000L));
        long activeCount = ledger.listingsFor(seller.getUniqueId()).stream()
                .filter(value -> value.state() == MarketplaceLedger.ListingState.ACTIVE
                        || value.state() == MarketplaceLedger.ListingState.PREPARED
                        || value.state() == MarketplaceLedger.ListingState.SETTLING).count();
        int maxListings = Math.max(1, Math.min(50,
                plugin.getConfig().getInt("core.marketplace.maximum-listings-per-player", 10)));
        if (activeCount >= maxListings) return new CreateResult(false, null, "You have reached your active listing limit.");
        ItemStack original = seller.getInventory().getItem(sourceSlot);
        if (original == null || original.getType().isAir()) return new CreateResult(false, null, "That inventory slot is empty.");
        ItemStack snapshot = original.clone();
        String id = UUID.randomUUID().toString();
        try {
            ledger.createListing(id, seller.getUniqueId(), seller.getName(), category,
                    price, now, expiresAt, sourceSlot, snapshot);
            // The durable listing snapshot is committed before the source slot is cleared.
            // A restart between these operations is resolved from PREPARED state on join.
            seller.getInventory().setItem(sourceSlot, null);
            // Persist the removal before making the listing visible. If this save
            // fails or the server stops, PREPARED recovery can still cancel safely.
            seller.saveData();
            ledger.activate(id);
            recordMutation(seller, "marketplace.listing.create", id,
                    "item=" + snapshot.getType().name() + ", amount=" + snapshot.getAmount()
                            + ", price=" + price.toPlainString() + ", category=" + category);
            seller.updateInventory();
            return new CreateResult(true, id, "Listing created. The item is held safely until sale, cancellation or expiry.");
        } catch (IOException | RuntimeException failure) {
            try {
                MarketplaceLedger.Listing pending = ledger.listing(id);
                if (pending != null && pending.state() == MarketplaceLedger.ListingState.PREPARED) {
                    ItemStack current = seller.getInventory().getItem(sourceSlot);
                    if (current == null || current.getType().isAir()) {
                        seller.getInventory().setItem(sourceSlot, snapshot.clone());
                        seller.saveData();
                        ledger.cancelPrepared(id);
                    } else if (sameItem(current, snapshot)) {
                        ledger.cancelPrepared(id);
                    }
                }
            } catch (IOException | RuntimeException recoveryFailure) {
                failure.addSuppressed(recoveryFailure);
            }
            plugin.getLogger().severe("[Marketplace] Listing " + id + " needs recovery: " + failure.getMessage());
            seller.sendMessage("§eThe listing could not be completed. Check your inventory and Marketplace Mailbox before retrying.");
            return new CreateResult(false, id, "The listing could not be fully committed; recovery was attempted.");
        }
    }

    public PurchaseResult buyNow(Player buyer, String listingId) {
        requirePrimaryThread();
        if (!enabled()) return new PurchaseResult(false, "The marketplace is disabled.");
        if (buyer == null || !buyer.isOnline()) return new PurchaseResult(false, "You must be online to buy.");
        MarketplaceLedger.Listing listing = ledger.listing(listingId);
        if (!available(listing, buyer)) return new PurchaseResult(false, "That listing is unavailable.");
        return settle(listing, buyer, buyer.getUniqueId(), listing.price(), null);
    }

    public boolean offer(Player buyer, String listingId, BigDecimal rawAmount) {
        requirePrimaryThread();
        if (!enabled() || buyer == null || !buyer.isOnline()) return false;
        MarketplaceLedger.Listing listing = ledger.listing(listingId);
        if (!available(listing, buyer)) return false;
        BigDecimal amount;
        try {
            amount = rawAmount.setScale(2, RoundingMode.UNNECESSARY);
            if (amount.signum() <= 0 || amount.compareTo(MAX_PRICE) > 0) return false;
        } catch (RuntimeException invalid) {
            return false;
        }
        BigDecimal balance = economy.balance(buyer.getUniqueId());
        if (balance == null || balance.compareTo(amount) < 0) return false;
        long now = System.currentTimeMillis();
        long offerMinutes = Math.max(5L, Math.min(1440L,
                plugin.getConfig().getLong("core.marketplace.offer-expiry-minutes", 120L)));
        String offerId = UUID.randomUUID().toString();
        try {
            ledger.addOffer(listingId, offerId, buyer.getUniqueId(), amount, now,
                    Math.addExact(now, Math.multiplyExact(offerMinutes, 60_000L)));
            recordMutation(buyer, "marketplace.offer.create", listingId,
                    "offer=" + offerId + ", amount=" + amount.toPlainString());
            buyer.sendMessage("§aOffer sent. Funds are not reserved; your balance is checked again if the seller accepts.");
            Player seller = Bukkit.getPlayer(listing.seller());
            if (seller != null) seller.sendMessage("§6" + buyer.getName() + " offered " + amount
                    + " for your listing " + listingId + ". Use /platinum market offers.");
            return true;
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Marketplace] Could not save offer: " + failure.getMessage());
            return false;
        }
    }

    public PurchaseResult acceptOffer(Player seller, String listingId, String offerId) {
        requirePrimaryThread();
        if (!enabled()) return new PurchaseResult(false, "The marketplace is disabled.");
        if (seller == null || !seller.isOnline()) return new PurchaseResult(false, "You must be online.");
        MarketplaceLedger.Listing listing = ledger.listing(listingId);
        MarketplaceLedger.Offer offer = ledger.offer(listingId, offerId);
        if (listing == null || !listing.seller().equals(seller.getUniqueId())
                || listing.state() != MarketplaceLedger.ListingState.ACTIVE
                || offer == null || offer.state() != MarketplaceLedger.OfferState.PENDING
                || offer.expiresAt() <= System.currentTimeMillis()) {
            return new PurchaseResult(false, "That offer is no longer available.");
        }
        return settle(listing, seller, offer.buyer(), offer.amount(), offerId);
    }

    public boolean declineOffer(Player seller, String listingId, String offerId) {
        requirePrimaryThread();
        if (!enabled()) return false;
        MarketplaceLedger.Listing listing = ledger.listing(listingId);
        if (listing == null || seller == null || !listing.seller().equals(seller.getUniqueId())) return false;
        try {
            ledger.setOfferState(listingId, offerId, MarketplaceLedger.OfferState.DECLINED);
            recordMutation(seller, "marketplace.offer.decline", listingId, "offer=" + offerId);
            return true;
        } catch (IOException failure) {
            plugin.getLogger().warning("[Marketplace] Could not decline offer: " + failure.getMessage());
            return false;
        }
    }

    public boolean cancelListing(Player seller, String listingId) {
        requirePrimaryThread();
        MarketplaceLedger.Listing listing = ledger.listing(listingId);
        if (listing == null || seller == null || !listing.seller().equals(seller.getUniqueId())
                || listing.state() != MarketplaceLedger.ListingState.ACTIVE) return false;
        try {
            ledger.returnListing(listingId, false);
            recordMutation(seller, "marketplace.listing.cancel", listingId,
                    "item=" + listing.item().getType().name() + ", amount=" + listing.item().getAmount());
            deliverMailbox(seller);
            return true;
        } catch (IOException failure) {
            plugin.getLogger().warning("[Marketplace] Could not cancel listing " + listingId + ": " + failure.getMessage());
            return false;
        }
    }

    public List<ListingView> search(String query, String category, int limit) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.length() > 64) needle = needle.substring(0, 64);
        String categoryFilter = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        String finalNeedle = needle;
        return ledger.activeListings().stream()
                .filter(value -> value.expiresAt() > System.currentTimeMillis())
                .filter(value -> categoryFilter.isBlank() || value.category().equals(categoryFilter))
                .filter(value -> finalNeedle.isBlank()
                        || value.sellerName().toLowerCase(Locale.ROOT).contains(finalNeedle)
                        || value.item().getType().name().toLowerCase(Locale.ROOT).contains(finalNeedle)
                        || value.category().contains(finalNeedle))
                .sorted(Comparator.comparing(MarketplaceLedger.Listing::price)
                        .thenComparing(Comparator.comparingLong(MarketplaceLedger.Listing::createdAt).reversed()))
                .limit(Math.max(1, Math.min(100, limit)))
                .map(value -> new ListingView(value.id(), value.seller(), value.sellerName(),
                        value.category(), value.price(), value.expiresAt(), value.item(),
                        (int) ledger.offersForListing(value.id()).stream()
                                .filter(offer -> offer.state() == MarketplaceLedger.OfferState.PENDING).count()))
                .toList();
    }

    public List<ListingView> myListings(Player player) {
        if (player == null) return List.of();
        return ledger.listingsFor(player.getUniqueId()).stream()
                .filter(value -> value.state() == MarketplaceLedger.ListingState.ACTIVE
                        || value.state() == MarketplaceLedger.ListingState.SETTLING)
                .map(value -> new ListingView(value.id(), value.seller(), value.sellerName(),
                        value.category(), value.price(), value.expiresAt(), value.item(),
                        (int) ledger.offersForListing(value.id()).stream()
                                .filter(offer -> offer.state() == MarketplaceLedger.OfferState.PENDING).count()))
                .toList();
    }

    public List<OfferView> offersFor(Player seller) {
        if (seller == null) return List.of();
        return ledger.listingsFor(seller.getUniqueId()).stream()
                .flatMap(listing -> ledger.offersForListing(listing.id()).stream()
                        .filter(offer -> offer.state() == MarketplaceLedger.OfferState.PENDING)
                        .map(offer -> new OfferView(offer.id(), listing.id(), offer.buyer(),
                                offer.amount(), offer.expiresAt(), offer.state().name())))
                .toList();
    }

    public int pendingDeliveries(Player player) {
        return player == null ? 0 : ledger.pendingParcels(player.getUniqueId()).size();
    }

    public void deliverMailbox(Player player) {
        requirePrimaryThread();
        if (player == null || !player.isOnline()) return;
        clearResolvedDeliveryMarkers(player);
        for (MarketplaceLedger.Parcel parcel : ledger.pendingParcels(player.getUniqueId())) {
            ItemStack item = parcel.item();
            if (item == null) continue;
            MarkedInventoryReceipt.Status receipt = MarkedInventoryReceipt.inspect(
                    player.getInventory(), deliveryKey, parcel.id(), item);
            if (receipt == MarkedInventoryReceipt.Status.COMPLETE) {
                markDelivered(player, parcel.id());
                continue;
            }
            if (receipt == MarkedInventoryReceipt.Status.CONFLICT) {
                plugin.getLogger().severe("[Marketplace] Mailbox receipt " + parcel.id()
                        + " conflicts with its stored item snapshot; manual review is required.");
                continue;
            }
            if (receipt == MarkedInventoryReceipt.Status.PARTIAL) {
                try {
                    removeMarkedItem(player, deliveryKey, parcel.id(), false);
                } catch (RuntimeException cleanupFailure) {
                    plugin.getLogger().severe("[Marketplace] Partial mailbox delivery " + parcel.id()
                            + " could not be removed safely; parcel remains pending.");
                    continue;
                }
            }
            if (!canFit(player.getInventory(), item)) continue;
            var meta = item.getItemMeta();
            if (meta == null) continue;
            meta.getPersistentDataContainer().set(deliveryKey, PersistentDataType.STRING, parcel.id());
            item.setItemMeta(meta);
            if (!player.getInventory().addItem(item).isEmpty()) {
                try {
                    removeMarkedItem(player, deliveryKey, parcel.id(), false);
                } catch (RuntimeException cleanupFailure) {
                    plugin.getLogger().severe("[Marketplace] Partial mailbox delivery " + parcel.id()
                            + " remains marked for safe retry: " + cleanupFailure.getMessage());
                }
                continue;
            }
            markDelivered(player, parcel.id());
        }
        player.updateInventory();
    }

    public void recoverPlayer(Player player) {
        requirePrimaryThread();
        if (player == null || !player.isOnline()) return;
        for (MarketplaceLedger.Listing listing : ledger.listingsFor(player.getUniqueId())) {
            if (listing.state() != MarketplaceLedger.ListingState.PREPARED) continue;
            ItemStack marked = findEscrowMarker(player, listing.id());
            try {
                if (marked != null) {
                    removeEscrowMarker(player, listing.id());
                    player.saveData();
                    ledger.activate(listing.id());
                } else {
                    ItemStack source = player.getInventory().getItem(listing.sourceSlot());
                    if (sameItem(source, listing.item())) ledger.cancelPrepared(listing.id());
                    else ledger.activate(listing.id());
                }
            } catch (IOException | RuntimeException failure) {
                plugin.getLogger().severe("[Marketplace] Could not recover prepared listing "
                        + listing.id() + ": " + failure.getMessage());
            }
        }
        recoverSettlements();
        deliverMailbox(player);
    }

    public void tick() {
        requirePrimaryThread();
        long now = System.currentTimeMillis();
        for (MarketplaceLedger.Listing listing : ledger.expiredActive(now)) {
            try {
                ledger.returnListing(listing.id(), true);
                Player seller = Bukkit.getPlayer(listing.seller());
                if (seller != null) deliverMailbox(seller);
            } catch (IOException failure) {
                plugin.getLogger().warning("[Marketplace] Could not expire listing " + listing.id()
                        + ": " + failure.getMessage());
            }
        }
        for (MarketplaceLedger.Listing listing : ledger.listings()) {
            if (listing.state() != MarketplaceLedger.ListingState.ACTIVE) continue;
            for (MarketplaceLedger.Offer offer : ledger.offersForListing(listing.id())) {
                if (offer.state() == MarketplaceLedger.OfferState.PENDING && offer.expiresAt() <= now) {
                    try { ledger.setOfferState(listing.id(), offer.id(), MarketplaceLedger.OfferState.EXPIRED); }
                    catch (IOException failure) {
                        plugin.getLogger().warning("[Marketplace] Could not expire offer " + offer.id());
                    }
                }
            }
        }
        recoverSettlements();
        for (Player player : Bukkit.getOnlinePlayers()) deliverMailbox(player);
    }

    public List<ReceiptView> receipts(Player player, int limit) {
        if (player == null) return List.of();
        return ledger.receiptsFor(player.getUniqueId(), limit).stream()
                .map(value -> new ReceiptView(value.id(), value.seller(), value.buyer(),
                        value.gross(), value.fee(), value.net(), value.completedAt()))
                .toList();
    }

    public record ReceiptView(String id, UUID seller, UUID buyer, BigDecimal gross,
                              BigDecimal fee, BigDecimal net, long completedAt) { }

    public AnalyticsSummary analyticsSummary() {
        requirePrimaryThread();
        MarketplaceLedger.Summary summary = ledger.summary();
        return new AnalyticsSummary(summary.activeListings(), summary.pendingOffers(),
                summary.pendingParcels(), summary.completedSales(), summary.grossSales(),
                summary.fees(), summary.minimumAsk(), summary.averageAsk(), summary.maximumAsk());
    }

    public record ReconciliationResult(int pendingBefore, int pendingAfter, int completed, int restored) { }

    public record RecoveryEvidence(String listingId, UUID seller, UUID buyer,
                                   BigDecimal gross, BigDecimal fee, String transactionId,
                                   boolean receiptLookupSupported, boolean receiptLookupCompleted,
                                   boolean paymentReceiptFound) { }

    /** Read-only inspection of reserved marketplace settlements; never changes a listing or balance. */
    public List<RecoveryEvidence> recoveryEvidence() {
        requirePrimaryThread();
        boolean supported;
        try {
            supported = economy.supportsDurableTransferReceipts();
        } catch (RuntimeException unavailable) {
            supported = false;
        }
        List<RecoveryEvidence> result = new java.util.ArrayList<>();
        for (MarketplaceLedger.Listing listing : ledger.listings()) {
            if (listing.state() != MarketplaceLedger.ListingState.SETTLING) continue;
            boolean completed = false;
            boolean found = false;
            if (supported) {
                try {
                    found = economy.hasProcessedTransfer(listing.buyer(), listing.seller(),
                            listing.settlementAmount(), listing.settlementFee(),
                            null, listing.transactionId());
                    completed = true;
                } catch (RuntimeException lookupFailure) {
                    completed = false;
                }
            }
            result.add(new RecoveryEvidence(listing.id(), listing.seller(), listing.buyer(),
                    listing.settlementAmount(), listing.settlementFee(), listing.transactionId(),
                    supported, completed, found));
        }
        return List.copyOf(result);
    }

    /** Staff-triggered, read-only-to-player-data reconciliation of reserved sales. */
    public ReconciliationResult reconcilePending() {
        requirePrimaryThread();
        List<MarketplaceLedger.Listing> pending = ledger.listings().stream()
                .filter(value -> value.state() == MarketplaceLedger.ListingState.SETTLING).toList();
        int pendingBefore = pending.size();
        recoverSettlements();
        int completed = 0;
        int restored = 0;
        int pendingAfter = 0;
        for (MarketplaceLedger.Listing before : pending) {
            MarketplaceLedger.Listing after = ledger.listing(before.id());
            if (after == null || after.state() == MarketplaceLedger.ListingState.SETTLING) pendingAfter++;
            else if (after.state() == MarketplaceLedger.ListingState.SOLD) completed++;
            else if (after.state() == MarketplaceLedger.ListingState.ACTIVE) restored++;
        }
        return new ReconciliationResult(pendingBefore, pendingAfter, completed, restored);
    }

    private PurchaseResult settle(MarketplaceLedger.Listing listing, Player actor, UUID buyer,
                                  BigDecimal gross, String offerId) {
        if (buyer == null || buyer.equals(listing.seller())) return new PurchaseResult(false, "Invalid buyer.");
        if (!MarketplaceSettlementRules.mayStartSettlement(economy.supportsDurableTransferReceipts())) {
            return new PurchaseResult(false,
                    "Marketplace settlement is paused because the active economy provider cannot prove durable transfer receipts.");
        }
        BigDecimal fee = marketplaceFee(gross);
        String transactionId = "marketplace:settle:" + listing.id();
        try {
            ledger.beginSettlement(listing.id(), buyer, gross, fee, transactionId, offerId);
        } catch (IOException | RuntimeException failure) {
            return new PurchaseResult(false, "The listing could not be reserved safely.");
        }
        // Marketplace fees are destroyed atomically, not accumulated in a spendable system wallet.
        EconomyTransferResult transfer = economy.transfer(buyer, listing.seller(), gross, fee,
                null, transactionId,
                "Marketplace listing " + listing.id());
        if (!transfer.successful() && transfer.status() != EconomyTransferResult.Status.DUPLICATE_TRANSACTION) {
            try { ledger.restoreActive(listing.id()); }
            catch (IOException failure) {
                plugin.getLogger().severe("[Marketplace] Payment rejected but listing state needs recovery: " + listing.id());
            }
            return new PurchaseResult(false, transfer.message());
        }
        recordMutation(actor, "marketplace.purchase.payment_committed", listing.id(),
                "buyer=" + buyer + ", gross=" + gross.toPlainString()
                        + ", fee=" + fee.toPlainString() + ", transaction=" + transactionId
                        + (offerId == null ? "" : ", offer=" + offerId));
        try {
            ledger.completeSettlement(listing.id(), System.currentTimeMillis());
            Player recipient = Bukkit.getPlayer(buyer);
            if (recipient != null) deliverMailbox(recipient);
            Player seller = Bukkit.getPlayer(listing.seller());
            if (seller != null) seller.sendMessage("§aYour marketplace listing sold for " + gross
                    + " (fee " + fee + ", net " + gross.subtract(fee) + ").");
            return new PurchaseResult(true, "Purchase settled. Your item is in your Marketplace Mailbox if it did not fit.");
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().severe("[Marketplace] Payment " + transactionId
                    + " committed but listing settlement is pending recovery: " + failure.getMessage());
            return new PurchaseResult(true, "Payment is committed. Your item delivery is being recovered; do not pay again.");
        }
    }

    private void recoverSettlements() {
        boolean durableReceipts = economy.supportsDurableTransferReceipts();
        if (!durableReceipts) {
            if (!unsupportedSettlementRecoveryWarned) {
                plugin.getLogger().severe("[Marketplace] Settlement recovery is paused: the active economy provider "
                        + "cannot prove exact durable transfer receipts. SETTLING listings remain reserved for manual review.");
                unsupportedSettlementRecoveryWarned = true;
            }
            return;
        }
        unsupportedSettlementRecoveryWarned = false;
        for (MarketplaceLedger.Listing listing : ledger.listings()) {
            if (listing.state() != MarketplaceLedger.ListingState.SETTLING
                    || listing.transactionId() == null) continue;
            try {
                boolean paymentCommitted = economy.hasProcessedTransfer(
                        listing.buyer(), listing.seller(), listing.settlementAmount(),
                        listing.settlementFee(), null, listing.transactionId());
                MarketplaceSettlementRules.RecoveryDecision decision =
                        MarketplaceSettlementRules.recoveryDecision(durableReceipts, paymentCommitted);
                if (decision == MarketplaceSettlementRules.RecoveryDecision.PAYMENT_COMMITTED) {
                    ledger.completeSettlement(listing.id(), System.currentTimeMillis());
                } else if (decision == MarketplaceSettlementRules.RecoveryDecision.PAYMENT_NOT_COMMITTED) {
                    ledger.restoreActive(listing.id());
                }
            } catch (IOException | RuntimeException failure) {
                plugin.getLogger().severe("[Marketplace] Settlement recovery needs manual review for "
                        + listing.id() + ": " + failure.getMessage());
            }
        }
    }

    private void recordMutation(Player actor, String action, String target, String details) {
        var auditModule = plugin.getAuditModule();
        com.platinum.core.audit.PostCommitAudit.record(
                () -> auditModule != null && auditModule.audit().record(actor.getName(),
                        actor.getUniqueId(), action, target, "SUCCESS", details),
                failure -> plugin.getLogger().severe("[Marketplace] " + failure
                        + " after committed action " + action + " target=" + target + "."));
    }

    private BigDecimal marketplaceFee(BigDecimal gross) {
        BigDecimal rate;
        try {
            rate = new BigDecimal(plugin.getConfig().getString("core.marketplace.fee-percent", "0.05"));
        } catch (RuntimeException invalid) {
            rate = new BigDecimal("0.05");
        }
        if (rate.signum() < 0 || rate.compareTo(new BigDecimal("0.20")) > 0) {
            rate = new BigDecimal("0.05");
        }
        BigDecimal fee = gross.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        if (fee.compareTo(gross) >= 0) fee = gross.subtract(new BigDecimal("0.01")).max(BigDecimal.ZERO);
        return fee;
    }

    private boolean enabled() {
        var registry = plugin.getModuleRegistry();
        return registry != null && registry.isFeatureEnabled("marketplace.core");
    }

    private boolean available(MarketplaceLedger.Listing listing, Player buyer) {
        return listing != null && listing.state() == MarketplaceLedger.ListingState.ACTIVE
                && listing.expiresAt() > System.currentTimeMillis()
                && !listing.seller().equals(buyer.getUniqueId());
    }

    private void markDelivered(Player player, String parcelId) {
        try {
            // Persist the tagged item before closing the durable mailbox parcel.
            // If saving fails, the parcel stays pending and can be retried safely.
            player.saveData();
            ledger.markParcelDelivered(parcelId);
            removeDeliveryMarker(player, parcelId);
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().warning("[Marketplace] Delivery receipt remains pending for " + parcelId
                    + ": " + failure.getClass().getSimpleName());
        }
    }

    private void clearResolvedDeliveryMarkers(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String id = item.getItemMeta().getPersistentDataContainer()
                    .get(deliveryKey, PersistentDataType.STRING);
            if (id == null) continue;
            boolean pending = ledger.pendingParcels(player.getUniqueId()).stream()
                    .anyMatch(parcel -> parcel.id().equals(id));
            if (!pending) removeDeliveryMarker(player, id);
        }
    }

    private boolean hasDeliveryMarker(Player player, String id) {
        return findMarker(player, deliveryKey, id) != null;
    }
    private ItemStack findEscrowMarker(Player player, String id) {
        return findMarker(player, escrowKey, id);
    }
    private ItemStack findMarker(Player player, NamespacedKey key, String id) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            if (id.equals(item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING))) return item;
        }
        return null;
    }
    private void removeEscrowMarker(Player player, String id) {
        removeMarkedItem(player, escrowKey, id, false);
    }
    private void removeDeliveryMarker(Player player, String id) {
        removeMarkedItem(player, deliveryKey, id, true);
    }
    private void removeMarkedItem(Player player, NamespacedKey key, String id, boolean keepItem) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.hasItemMeta()) continue;
            var meta = item.getItemMeta();
            if (!id.equals(meta.getPersistentDataContainer().get(key, PersistentDataType.STRING))) continue;
            if (!keepItem) {
                player.getInventory().setItem(slot, null);
            } else {
                meta.getPersistentDataContainer().remove(key);
                item.setItemMeta(meta);
                player.getInventory().setItem(slot, item);
            }
        }
    }
    private boolean sameItem(ItemStack current, ItemStack snapshot) {
        return current != null && snapshot != null && current.getAmount() == snapshot.getAmount()
                && current.isSimilar(snapshot);
    }
    private boolean canFit(Inventory inventory, ItemStack item) {
        int remaining = item.getAmount();
        for (ItemStack existing : inventory.getStorageContents()) {
            if (existing == null || existing.getType().isAir()) {
                remaining -= item.getMaxStackSize();
            } else if (existing.isSimilar(item)) {
                remaining -= Math.max(0, existing.getMaxStackSize() - existing.getAmount());
            }
            if (remaining <= 0) return true;
        }
        return false;
    }
    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Marketplace operations must run on the server thread.");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        moduleContext.runTaskLater(() -> recoverPlayer(event.getPlayer()), 0L);
    }
}
