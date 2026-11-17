package com.platinum.core.marketplace;

import com.platinum.core.persistence.SafeFileIO;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Durable state machine for player listings, offers, mailbox parcels and receipts.
 * All state changes are atomic YAML replacements; payment itself is committed by
 * the native economy journal and reconciled against its idempotency key.
 */
final class MarketplaceLedger {
    private static final long MAX_FILE_BYTES = 64L * 1024 * 1024;
    private static final int MAX_LISTINGS = 20_000;
    private static final int MAX_OFFERS = 100_000;
    private static final int MAX_PARCELS = 100_000;
    private static final int MAX_RECEIPTS = 50_000;

    enum ListingState { PREPARED, ACTIVE, SETTLING, SOLD, RETURN_PENDING, CANCELLED, EXPIRED }
    enum OfferState { PENDING, ACCEPTED, DECLINED, EXPIRED }
    enum ParcelState { PENDING, DELIVERED }

    record Listing(String id, UUID seller, String sellerName, String category, BigDecimal price,
                   long createdAt, long expiresAt, int sourceSlot, ItemStack item,
                   ListingState state, UUID buyer, BigDecimal settlementAmount, BigDecimal settlementFee,
                   String transactionId, String offerId) {
        Listing {
            item = item == null ? null : item.clone();
        }
        @Override public ItemStack item() { return item == null ? null : item.clone(); }
    }
    record Offer(String id, String listingId, UUID buyer, BigDecimal amount,
                 long createdAt, long expiresAt, OfferState state) { }
    record Parcel(String id, UUID recipient, UUID sender, String subject,
                  ItemStack item, ParcelState state) {
        Parcel { item = item == null ? null : item.clone(); }
        @Override public ItemStack item() { return item == null ? null : item.clone(); }
    }
    record Receipt(String id, UUID seller, UUID buyer, BigDecimal gross,
                   BigDecimal fee, BigDecimal net, long completedAt) { }

    private final Path file;
    private final YamlConfiguration data = new YamlConfiguration();

    MarketplaceLedger(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
        Path backup = backupPath();
        if (!isSafeParentPath(this.file) || !isSafePath(backup)
                || !isSafePath(temporaryPath()) || !isSafePath(backupTemporaryPath())
                || !isSafePath(restoreTemporaryPath())) {
            throw new IOException("Marketplace storage paths are unsafe.");
        }
        Files.createDirectories(this.file.getParent());
        // The primary itself is assessed below with NOFOLLOW_LINKS.
        // A symlinked primary may be replaced only when a validated backup
        // exists; rejecting it here would prevent that safe recovery path.
        if (!isSafeParentPath(this.file) || !isSafePath(backup)
                || !isSafePath(temporaryPath()) || !isSafePath(backupTemporaryPath())
                || !isSafePath(restoreTemporaryPath())) {
            throw new IOException("Marketplace storage paths became unsafe after directory creation.");
        }
        boolean primaryPresent = Files.exists(this.file, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        boolean backupPresent = Files.exists(backup, java.nio.file.LinkOption.NOFOLLOW_LINKS);

        if (backupPresent && !isSafeRegularFile(backup)) {
            throw new IOException("Marketplace backup path is not a safe regular file.");
        }
        if (primaryPresent && !isSafeRegularFile(this.file)) {
            if (!isValidLedgerFile(backup)) {
                throw new IOException("Marketplace primary path is unsafe and no validated backup is available.");
            }
            try {
                loadAndValidate(backup);
            } catch (InvalidConfigurationException invalidBackup) {
                throw new IOException("Marketplace backup ledger contains invalid YAML.", invalidBackup);
            }
            restoreBackup(backup);
            return;
        }
        if (isSafeRegularFile(this.file)) {
            if (Files.size(this.file) > MAX_FILE_BYTES) {
                throw new IOException("Marketplace ledger exceeds its 64 MiB safety limit.");
            }
            try {
                loadAndValidate(this.file);
            } catch (IOException | InvalidConfigurationException | RuntimeException invalid) {
                if (!isValidLedgerFile(backup)) {
                    throw new IOException("Marketplace ledger is invalid and no validated backup is available.", invalid);
                }
                try {
                    loadAndValidate(backup);
                    restoreBackup(backup);
                } catch (IOException | InvalidConfigurationException | RuntimeException backupFailure) {
                    backupFailure.addSuppressed(invalid);
                    throw new IOException("Marketplace primary and backup ledgers are invalid.", backupFailure);
                }
            }
        } else if (backupPresent) {
            if (Files.size(backup) > MAX_FILE_BYTES) {
                throw new IOException("Marketplace backup ledger exceeds its 64 MiB safety limit.");
            }
            try {
                loadAndValidate(backup);
                restoreBackup(backup);
            } catch (IOException | InvalidConfigurationException | RuntimeException invalid) {
                throw new IOException("Marketplace backup ledger is invalid.", invalid);
            }
        }
    }

    private void loadAndValidate(Path source)
            throws IOException, InvalidConfigurationException {
        if (!isSafeRegularFile(source)) {
            throw new IOException("Marketplace ledger path is not a safe regular file.");
        }
        if (Files.size(source) > MAX_FILE_BYTES) {
            throw new IOException("Marketplace ledger exceeds its 64 MiB safety limit.");
        }
        data.loadFromString(SafeFileIO.decodeUtf8Strict(SafeFileIO.readRegularFileNoFollow(source, MAX_FILE_BYTES)));
        validate();
    }

    private boolean isValidLedgerFile(Path source) {
        try {
            loadAndValidate(source);
            return true;
        } catch (IOException | InvalidConfigurationException | RuntimeException invalid) {
            return false;
        }
    }

    private Path backupPath() { return file.resolveSibling(file.getFileName() + ".bak"); }
    private Path temporaryPath() { return file.resolveSibling(file.getFileName() + ".tmp"); }
    private Path backupTemporaryPath() { return file.resolveSibling(file.getFileName() + ".bak.tmp"); }
    private Path restoreTemporaryPath() { return file.resolveSibling(file.getFileName() + ".restore.tmp"); }

    private static boolean isSafePath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize();
        boolean first = true;
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                if (first && !Files.isRegularFile(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
                if (!first && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            }
            first = false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafeParentPath(Path path) {
        if (path == null) return false;
        Path current = path.toAbsolutePath().normalize().getParent();
        while (current != null) {
            if (Files.isSymbolicLink(current)) return false;
            if (Files.exists(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
            current = current.getParent();
        }
        return true;
    }

    private static boolean isSafeRegularFile(Path path) {
        return isSafePath(path) && Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS);
    }

    private void restoreBackup(Path backup) throws IOException {
        // Stage, force and validate the recovery candidate before touching the
        // primary. The verified backup remains intact throughout restoration.
        Path temporary = restoreTemporaryPath();
        if (!isSafeParentPath(file) || !isSafeRegularFile(backup) || !isSafePath(temporary)) {
            throw new IOException("Marketplace restore paths are unsafe.");
        }
        try {
            SafeFileIO.copyRegularFileNoFollow(backup, temporary, MAX_FILE_BYTES);
            try {
                loadAndValidate(temporary);
            } catch (InvalidConfigurationException invalid) {
                throw new IOException("Marketplace backup restore candidate contains invalid YAML.", invalid);
            }

            // Preserve a damaged primary only after the replacement candidate
            // is independently readable and valid.
            if (isSafeRegularFile(file)) {
                Path archive = file.resolveSibling(file.getFileName() + ".corrupt-" + UUID.randomUUID());
                if (!isSafePath(archive)) {
                    throw new IOException("Marketplace corrupt archive path is unsafe.");
                }
                try {
                    Files.move(file, archive, StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                    throw new IOException("Atomic preservation of the damaged marketplace ledger is unavailable.", unsupported);
                }
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    synchronized void createListing(String id, UUID seller, String sellerName, String category,
                                    BigDecimal price, long createdAt, long expiresAt,
                                    int sourceSlot, ItemStack item) throws IOException {
        if (!validId(id) || seller == null || sellerName == null || sellerName.isBlank()
                || category == null || !category.matches("[a-z0-9_-]{1,24}")
                || price == null || price.signum() <= 0 || price.scale() > 2
                || expiresAt <= createdAt || sourceSlot < 0 || sourceSlot >= 41
                || item == null || item.getType().isAir()) {
            throw new IllegalArgumentException("Invalid marketplace listing.");
        }
        ConfigurationSection listings = data.getConfigurationSection("listings");
        if (listings != null && listings.getKeys(false).size() >= MAX_LISTINGS) {
            throw new IOException("Marketplace listing limit reached.");
        }
        String path = listingPath(id);
        if (data.contains(path)) throw new IllegalArgumentException("Listing ID already exists.");
        mutate(() -> {
            data.set(path + ".id", id);
            data.set(path + ".seller", seller.toString());
            data.set(path + ".seller_name", sellerName);
            data.set(path + ".category", category);
            data.set(path + ".price", price.toPlainString());
            data.set(path + ".created_at", createdAt);
            data.set(path + ".expires_at", expiresAt);
            data.set(path + ".source_slot", sourceSlot);
            data.set(path + ".item", item.clone());
            data.set(path + ".state", ListingState.PREPARED.name());
        });
    }

    synchronized Listing listing(String id) {
        String path = listingPath(id);
        if (!data.contains(path + ".id")) return null;
        return readListing(id, path);
    }

    synchronized List<Listing> listings() {
        ConfigurationSection section = data.getConfigurationSection("listings");
        if (section == null) return List.of();
        List<Listing> result = new ArrayList<>();
        for (String id : section.getKeys(false)) result.add(readListing(id, listingPath(id)));
        return List.copyOf(result);
    }

    synchronized List<Listing> activeListings() {
        return listings().stream().filter(value -> value.state() == ListingState.ACTIVE).toList();
    }

    synchronized List<Listing> listingsFor(UUID seller) {
        return listings().stream().filter(value -> value.seller().equals(seller)).toList();
    }

    synchronized void activate(String id) throws IOException {
        transition(id, ListingState.PREPARED, ListingState.ACTIVE);
    }

    synchronized void cancelPrepared(String id) throws IOException {
        transition(id, ListingState.PREPARED, ListingState.CANCELLED);
    }

    synchronized void beginSettlement(String id, UUID buyer, BigDecimal amount, BigDecimal fee,
                                      String transactionId, String offerId) throws IOException {
        Listing listing = listing(id);
        if (listing == null || listing.state() != ListingState.ACTIVE || buyer == null
                || buyer.equals(listing.seller()) || amount == null || amount.signum() <= 0
                || amount.scale() > 2 || fee == null || fee.signum() < 0 || fee.compareTo(amount) >= 0
                || fee.scale() > 2 || !("marketplace:settle:" + id).equals(transactionId)) {
            throw new IllegalStateException("Listing is not available for settlement.");
        }
        if (offerId != null) {
            if (!validId(offerId)) throw new IllegalArgumentException("Invalid settlement offer ID.");
            Offer selected = offer(id, offerId);
            if (selected == null || selected.state() != OfferState.PENDING
                    || !buyer.equals(selected.buyer()) || amount.compareTo(selected.amount()) != 0) {
                throw new IllegalStateException("Settlement does not match a pending buyer offer.");
            }
        }
        mutate(() -> {
            String path = listingPath(id);
            data.set(path + ".state", ListingState.SETTLING.name());
            data.set(path + ".settlement.buyer", buyer.toString());
            data.set(path + ".settlement.amount", amount.toPlainString());
            data.set(path + ".settlement.fee", fee.toPlainString());
            data.set(path + ".settlement.transaction", transactionId);
            data.set(path + ".settlement.offer", offerId);
        });
    }

    synchronized void restoreActive(String id) throws IOException {
        Listing listing = listing(id);
        if (listing == null || listing.state() != ListingState.SETTLING) return;
        mutate(() -> {
            String path = listingPath(id);
            data.set(path + ".state", ListingState.ACTIVE.name());
            data.set(path + ".settlement", null);
        });
    }

    synchronized void completeSettlement(String id, long completedAt) throws IOException {
        Listing listing = listing(id);
        BigDecimal fee = listing == null ? null : listing.settlementFee();
        if (listing == null || listing.state() != ListingState.SETTLING
                || listing.buyer() == null || listing.item() == null || fee == null || fee.signum() < 0) {
            throw new IllegalStateException("No complete settlement is awaiting reconciliation.");
        }
        BigDecimal net = listing.settlementAmount().subtract(fee);
        if (net.signum() <= 0) throw new IllegalArgumentException("Marketplace fee consumes the entire sale.");
        String parcelId = "sale-" + id;
        ConfigurationSection parcels = data.getConfigurationSection("parcels");
        ConfigurationSection receipts = data.getConfigurationSection("receipts");
        if ((parcels != null && parcels.getKeys(false).size() >= MAX_PARCELS)
                || (receipts != null && !receipts.contains(id)
                    && receipts.getKeys(false).size() >= MAX_RECEIPTS)) {
            throw new IOException("Marketplace delivery or receipt capacity reached; settlement is held for recovery.");
        }
        mutate(() -> {
            String path = listingPath(id);
            data.set(path + ".state", ListingState.SOLD.name());
            data.set(path + ".settlement.completed_at", completedAt);
            data.set(path + ".settlement.fee", fee.toPlainString());
            String parcel = parcelPath(parcelId);
            data.set(parcel + ".id", parcelId);
            data.set(parcel + ".recipient", listing.buyer().toString());
            data.set(parcel + ".sender", listing.seller().toString());
            data.set(parcel + ".subject", "Marketplace purchase: " + listing.item().getType().name());
            data.set(parcel + ".item", listing.item());
            data.set(parcel + ".state", ParcelState.PENDING.name());
            String receipt = "receipts." + id;
            data.set(receipt + ".id", id);
            data.set(receipt + ".seller", listing.seller().toString());
            data.set(receipt + ".buyer", listing.buyer().toString());
            data.set(receipt + ".gross", listing.settlementAmount().toPlainString());
            data.set(receipt + ".fee", fee.toPlainString());
            data.set(receipt + ".net", net.toPlainString());
            data.set(receipt + ".completed_at", completedAt);
            if (listing.offerId() != null && !listing.offerId().isBlank()) {
                data.set(offerPath(id, listing.offerId()) + ".state", OfferState.ACCEPTED.name());
            }
            ConfigurationSection offers = data.getConfigurationSection(path + ".offers");
            if (offers != null) for (String offerId : offers.getKeys(false)) {
                String offerPath = offerPath(id, offerId);
                if (OfferState.PENDING.name().equals(data.getString(offerPath + ".state"))) {
                    data.set(offerPath + ".state", OfferState.DECLINED.name());
                }
            }
        });
    }

    synchronized void returnListing(String id, boolean expired) throws IOException {
        Listing listing = listing(id);
        if (listing == null || (listing.state() != ListingState.ACTIVE
                && listing.state() != ListingState.PREPARED)) return;
        ListingState terminal = expired ? ListingState.EXPIRED : ListingState.CANCELLED;
        String parcelId = "return-" + id;
        ConfigurationSection parcels = data.getConfigurationSection("parcels");
        if (parcels != null && !parcels.contains(parcelId) && parcels.getKeys(false).size() >= MAX_PARCELS) {
            throw new IOException("Marketplace mailbox capacity reached; listing remains available for recovery.");
        }
        mutate(() -> {
            String path = listingPath(id);
            data.set(path + ".state", terminal.name());
            String parcel = parcelPath(parcelId);
            data.set(parcel + ".id", parcelId);
            data.set(parcel + ".recipient", listing.seller().toString());
            data.set(parcel + ".sender", listing.seller().toString());
            data.set(parcel + ".subject", expired ? "Expired marketplace listing returned" : "Marketplace listing cancelled");
            data.set(parcel + ".item", listing.item());
            data.set(parcel + ".state", ParcelState.PENDING.name());
        });
    }

    synchronized void addOffer(String listingId, String offerId, UUID buyer, BigDecimal amount,
                               long createdAt, long expiresAt) throws IOException {
        Listing listing = listing(listingId);
        if (listing == null || listing.state() != ListingState.ACTIVE || buyer == null
                || buyer.equals(listing.seller()) || amount == null || amount.signum() <= 0
                || amount.scale() > 2 || expiresAt <= createdAt) {
            throw new IllegalArgumentException("Invalid marketplace offer.");
        }
        if (data.contains(offerPath(listingId, offerId))) {
            throw new IllegalArgumentException("Offer ID already exists.");
        }
        ConfigurationSection offers = data.getConfigurationSection(listingPath(listingId) + ".offers");
        if (offers != null && offers.getKeys(false).size() >= 10) {
            throw new IOException("Listing has reached its offer limit.");
        }
        ConfigurationSection allListings = data.getConfigurationSection("listings");
        int totalOffers = 0;
        if (allListings != null) for (String id : allListings.getKeys(false)) {
            ConfigurationSection existingOffers = data.getConfigurationSection(listingPath(id) + ".offers");
            if (existingOffers != null) totalOffers += existingOffers.getKeys(false).size();
        }
        if (totalOffers >= MAX_OFFERS) throw new IOException("Marketplace offer limit reached.");
        if (offers != null) {
            for (String existing : offers.getKeys(false)) {
                if (buyer.toString().equals(data.getString(offerPath(listingId, existing) + ".buyer"))
                        && OfferState.PENDING.name().equals(data.getString(offerPath(listingId, existing) + ".state"))) {
                    throw new IllegalStateException("You already have a pending offer on this listing.");
                }
            }
        }
        mutate(() -> {
            String path = offerPath(listingId, offerId);
            data.set(path + ".id", offerId);
            data.set(path + ".buyer", buyer.toString());
            data.set(path + ".amount", amount.toPlainString());
            data.set(path + ".created_at", createdAt);
            data.set(path + ".expires_at", expiresAt);
            data.set(path + ".state", OfferState.PENDING.name());
        });
    }

    synchronized List<Offer> offersForListing(String listingId) {
        ConfigurationSection offers = data.getConfigurationSection(listingPath(listingId) + ".offers");
        if (offers == null) return List.of();
        List<Offer> result = new ArrayList<>();
        for (String id : offers.getKeys(false)) {
            String path = offerPath(listingId, id);
            result.add(new Offer(id, listingId, UUID.fromString(data.getString(path + ".buyer")),
                    new BigDecimal(data.getString(path + ".amount")),
                    data.getLong(path + ".created_at"), data.getLong(path + ".expires_at"),
                    OfferState.valueOf(data.getString(path + ".state"))));
        }
        return List.copyOf(result);
    }

    synchronized Offer offer(String listingId, String offerId) {
        return offersForListing(listingId).stream().filter(value -> value.id().equals(offerId)).findFirst().orElse(null);
    }

    synchronized void setOfferState(String listingId, String offerId, OfferState state) throws IOException {
        Offer offer = offer(listingId, offerId);
        if (offer == null || offer.state() != OfferState.PENDING) return;
        mutate(() -> data.set(offerPath(listingId, offerId) + ".state", state.name()));
    }

    synchronized List<Parcel> pendingParcels(UUID recipient) {
        ConfigurationSection section = data.getConfigurationSection("parcels");
        if (section == null) return List.of();
        List<Parcel> result = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            String path = parcelPath(id);
            if (!recipient.toString().equals(data.getString(path + ".recipient"))
                    || !ParcelState.PENDING.name().equals(data.getString(path + ".state"))) continue;
            ItemStack item = data.getItemStack(path + ".item");
            result.add(new Parcel(id, recipient, UUID.fromString(data.getString(path + ".sender")),
                    data.getString(path + ".subject", "Marketplace delivery"), item, ParcelState.PENDING));
        }
        return List.copyOf(result);
    }

    synchronized void markParcelDelivered(String id) throws IOException {
        String path = parcelPath(id);
        if (!ParcelState.PENDING.name().equals(data.getString(path + ".state"))) return;
        mutate(() -> data.set(path + ".state", ParcelState.DELIVERED.name()));
    }

    synchronized List<Receipt> receiptsFor(UUID player, int limit) {
        ConfigurationSection section = data.getConfigurationSection("receipts");
        if (section == null) return List.of();
        List<Receipt> result = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            String path = "receipts." + id;
            UUID seller = UUID.fromString(data.getString(path + ".seller"));
            UUID buyer = UUID.fromString(data.getString(path + ".buyer"));
            if (!player.equals(seller) && !player.equals(buyer)) continue;
            result.add(new Receipt(id, seller, buyer, new BigDecimal(data.getString(path + ".gross")),
                    new BigDecimal(data.getString(path + ".fee")), new BigDecimal(data.getString(path + ".net")),
                    data.getLong(path + ".completed_at")));
        }
        result.sort(java.util.Comparator.comparingLong(Receipt::completedAt).reversed());
        return result.stream().limit(Math.max(1, Math.min(100, limit))).toList();
    }

    synchronized List<Listing> expiredActive(long now) {
        return activeListings().stream().filter(value -> value.expiresAt() <= now).toList();
    }

    record Summary(int activeListings, int pendingOffers, int pendingParcels,
                   int completedSales, BigDecimal grossSales, BigDecimal fees,
                   BigDecimal minimumAsk, BigDecimal averageAsk, BigDecimal maximumAsk) { }

    synchronized Summary summary() {
        List<Listing> active = activeListings();
        int pendingOffers = 0;
        for (Listing listing : listings()) {
            pendingOffers += (int) offersForListing(listing.id()).stream()
                    .filter(offer -> offer.state() == OfferState.PENDING).count();
        }
        int pendingParcels = 0;
        ConfigurationSection parcels = data.getConfigurationSection("parcels");
        if (parcels != null) for (String id : parcels.getKeys(false)) {
            if (ParcelState.PENDING.name().equals(data.getString(parcelPath(id) + ".state"))) pendingParcels++;
        }
        ConfigurationSection receipts = data.getConfigurationSection("receipts");
        int completedSales = receipts == null ? 0 : receipts.getKeys(false).size();
        BigDecimal gross = BigDecimal.ZERO.setScale(2);
        BigDecimal fees = BigDecimal.ZERO.setScale(2);
        if (receipts != null) for (String id : receipts.getKeys(false)) {
            gross = gross.add(new BigDecimal(data.getString("receipts." + id + ".gross")));
            fees = fees.add(new BigDecimal(data.getString("receipts." + id + ".fee")));
        }
        BigDecimal min = active.stream().map(Listing::price).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO.setScale(2));
        BigDecimal max = active.stream().map(Listing::price).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO.setScale(2));
        BigDecimal average = active.isEmpty() ? BigDecimal.ZERO.setScale(2)
                : active.stream().map(Listing::price).reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(active.size()), 2, java.math.RoundingMode.HALF_UP);
        return new Summary(active.size(), pendingOffers, pendingParcels, completedSales,
                gross, fees, min, average, max);
    }

    private Listing readListing(String id, String path) {
        String settlement = path + ".settlement.";
        ItemStack item = data.getItemStack(path + ".item");
        String buyer = data.getString(settlement + "buyer");
        String amount = data.getString(settlement + "amount");
        return new Listing(id, UUID.fromString(data.getString(path + ".seller")),
                data.getString(path + ".seller_name", "Player"),
                data.getString(path + ".category", "misc"),
                new BigDecimal(data.getString(path + ".price")),
                data.getLong(path + ".created_at"), data.getLong(path + ".expires_at"),
                data.getInt(path + ".source_slot"), item, ListingState.valueOf(data.getString(path + ".state")),
                buyer == null ? null : UUID.fromString(buyer),
                amount == null ? null : new BigDecimal(amount),
                data.getString(settlement + "fee") == null ? null : new BigDecimal(data.getString(settlement + "fee")),
                data.getString(settlement + "transaction"), data.getString(settlement + "offer"));
    }

    private void transition(String id, ListingState from, ListingState to) throws IOException {
        Listing listing = listing(id);
        if (listing == null || listing.state() != from) throw new IllegalStateException("Invalid listing state transition.");
        mutate(() -> data.set(listingPath(id) + ".state", to.name()));
    }

    private String listingPath(String id) {
        if (!validId(id)) throw new IllegalArgumentException("Invalid listing ID.");
        return "listings." + id;
    }
    private String offerPath(String listingId, String offerId) {
        if (!validId(offerId)) throw new IllegalArgumentException("Invalid offer ID.");
        return listingPath(listingId) + ".offers." + offerId;
    }
    private String parcelPath(String id) {
        if (id == null || !(id.startsWith("sale-") || id.startsWith("return-"))
                || !isCanonicalUuid(id.substring(id.indexOf('-') + 1))) {
            throw new IllegalArgumentException("Invalid parcel ID.");
        }
        return "parcels." + id;
    }
    private static boolean validId(String id) { return isCanonicalUuid(id); }

    private static boolean isCanonicalUuid(String value) {
        if (value == null) return false;
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static UUID requiredUuid(String value, String field) throws IOException {
        if (!isCanonicalUuid(value)) throw new IOException("Marketplace " + field + " is not a canonical UUID.");
        return UUID.fromString(value);
    }

    private void validate() throws IOException {
        if (data.getKeys(false).stream().anyMatch(key ->
                !key.equals("listings") && !key.equals("parcels") && !key.equals("receipts"))) {
            throw new IOException("Marketplace ledger contains an unexpected root section.");
        }
        ConfigurationSection listings = data.getConfigurationSection("listings");
        if (listings != null && listings.getKeys(false).size() > MAX_LISTINGS) {
            throw new IOException("Marketplace listing count exceeds its safety limit.");
        }
        ConfigurationSection parcels = data.getConfigurationSection("parcels");
        if (parcels != null && parcels.getKeys(false).size() > MAX_PARCELS) {
            throw new IOException("Marketplace parcel count exceeds its safety limit.");
        }
        ConfigurationSection receipts = data.getConfigurationSection("receipts");
        if (receipts != null && receipts.getKeys(false).size() > MAX_RECEIPTS) {
            throw new IOException("Marketplace receipt count exceeds its safety limit.");
        }
        int totalOffers = 0;
        if (listings != null) for (String id : listings.getKeys(false)) {
            if (!validId(id)) throw new IOException("Invalid marketplace listing ID: " + id);
            String path = listingPath(id);
            UUID seller = requiredUuid(data.getString(path + ".seller"), "listing seller");
            String sellerName = data.getString(path + ".seller_name");
            BigDecimal price = new BigDecimal(data.getString(path + ".price"));
            long created = data.getLong(path + ".created_at", -1L);
            long expires = data.getLong(path + ".expires_at", -1L);
            int slot = data.getInt(path + ".source_slot", -1);
            ListingState state = ListingState.valueOf(data.getString(path + ".state"));
            if (sellerName == null || sellerName.isBlank() || price.signum() <= 0 || price.scale() > 2
                    || created < 0 || expires <= created || slot < 0 || slot >= 41) {
                throw new IOException("Marketplace listing metadata is invalid: " + id);
            }
            ItemStack item = data.getItemStack(path + ".item");
            if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
                throw new IOException("Listing item snapshot missing or invalid: " + id);
            }
            if (state == ListingState.SETTLING || state == ListingState.SOLD) {
                String settlement = path + ".settlement.";
                UUID buyer = requiredUuid(data.getString(settlement + "buyer"), "settlement buyer");
                BigDecimal amount = new BigDecimal(data.getString(settlement + "amount"));
                BigDecimal fee = new BigDecimal(data.getString(settlement + "fee"));
                String transaction = data.getString(settlement + "transaction");
                String selectedOfferId = data.getString(settlement + "offer");
                if (buyer.equals(seller) || amount.signum() <= 0 || amount.scale() > 2
                        || fee.signum() < 0 || fee.compareTo(amount) >= 0 || fee.scale() > 2
                        || !("marketplace:settle:" + id).equals(transaction)) {
                    throw new IOException("Marketplace settlement metadata is invalid: " + id);
                }
                if (selectedOfferId != null && !selectedOfferId.isBlank()) {
                    if (!validId(selectedOfferId)) throw new IOException("Marketplace settlement offer ID is invalid: " + id);
                    String selectedOfferPath = offerPath(id, selectedOfferId);
                    UUID offerBuyer = requiredUuid(data.getString(selectedOfferPath + ".buyer"), "settlement offer buyer");
                    BigDecimal offerAmount = new BigDecimal(data.getString(selectedOfferPath + ".amount"));
                    OfferState offerState = OfferState.valueOf(data.getString(selectedOfferPath + ".state"));
                    OfferState expectedState = state == ListingState.SOLD ? OfferState.ACCEPTED : OfferState.PENDING;
                    if (!buyer.equals(offerBuyer) || amount.compareTo(offerAmount) != 0 || offerState != expectedState) {
                        throw new IOException("Marketplace settlement does not match its selected offer: " + id);
                    }
                }
            }
            ConfigurationSection offers = data.getConfigurationSection(path + ".offers");
            if (offers != null) {
                if (offers.getKeys(false).size() > 10) throw new IOException("Listing offer limit exceeded: " + id);
                totalOffers += offers.getKeys(false).size();
                for (String offerId : offers.getKeys(false)) {
                    if (!validId(offerId)) throw new IOException("Invalid marketplace offer ID.");
                    String offer = offerPath(id, offerId);
                    UUID buyer = requiredUuid(data.getString(offer + ".buyer"), "offer buyer");
                    BigDecimal amount = new BigDecimal(data.getString(offer + ".amount"));
                    long offerCreated = data.getLong(offer + ".created_at", -1L);
                    long offerExpires = data.getLong(offer + ".expires_at", -1L);
                    OfferState.valueOf(data.getString(offer + ".state"));
                    if (buyer.equals(seller) || amount.signum() <= 0 || amount.scale() > 2
                            || offerCreated < 0 || offerExpires <= offerCreated) {
                        throw new IOException("Marketplace offer metadata is invalid: " + offerId);
                    }
                }
            }
        }
        if (totalOffers > MAX_OFFERS) throw new IOException("Marketplace offer count exceeds its safety limit.");
        if (parcels != null) for (String id : parcels.getKeys(false)) {
            String path = parcelPath(id);
            requiredUuid(data.getString(path + ".recipient"), "parcel recipient");
            requiredUuid(data.getString(path + ".sender"), "parcel sender");
            ParcelState.valueOf(data.getString(path + ".state"));
            ItemStack item = data.getItemStack(path + ".item");
            if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
                throw new IOException("Marketplace parcel item is invalid: " + id);
            }
        }
        if (receipts != null) for (String id : receipts.getKeys(false)) {
            String path = "receipts." + id;
            if (!validId(id)) throw new IOException("Invalid marketplace receipt ID.");
            requiredUuid(data.getString(path + ".seller"), "receipt seller");
            requiredUuid(data.getString(path + ".buyer"), "receipt buyer");
            BigDecimal gross = new BigDecimal(data.getString(path + ".gross"));
            BigDecimal fee = new BigDecimal(data.getString(path + ".fee"));
            BigDecimal net = new BigDecimal(data.getString(path + ".net"));
            if (gross.signum() <= 0 || fee.signum() < 0 || net.signum() <= 0
                    || gross.compareTo(fee.add(net)) != 0) {
                throw new IOException("Marketplace receipt totals are invalid: " + id);
            }
        }
    }

    private void mutate(Runnable mutation) throws IOException {
        String snapshot = data.saveToString();
        Path temporary = temporaryPath();
        Path backup = backupPath();
        Path backupTemporary = backupTemporaryPath();
        boolean primaryCommitted = false;
        try {
            assertSafeWritePath(file);
            assertSafeWritePath(backup);
            assertSafeWritePath(temporary);
            assertSafeWritePath(backupTemporary);
            mutation.run();
            byte[] bytes = data.saveToString().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > MAX_FILE_BYTES) throw new IOException("Marketplace ledger reached its 64 MiB safety limit.");
            writeAndSync(temporary, bytes);
            // Keep the recovery copy at the same transaction boundary as the
            // candidate primary. A crash after an economy payment must not leave
            // the only backup one state behind the SETTLING/SOLD record.
            writeAndSync(backupTemporary, bytes);
            moveAtomically(backupTemporary, backup);
            moveAtomically(temporary, file);
            primaryCommitted = true;
        } catch (IOException | RuntimeException failure) {
            if (!primaryCommitted) {
                try { data.loadFromString(snapshot); }
                catch (InvalidConfigurationException restoreFailure) { failure.addSuppressed(restoreFailure); }
            }
            if (failure instanceof IOException ioFailure) throw ioFailure;
            throw failure;
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(backupTemporary);
        }
    }

    private static void assertSafeWritePath(Path target) throws IOException {
        if (!isSafePath(target) || (Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(target))) {
            throw new IOException("Refusing to replace an unsafe marketplace file path: " + target.getFileName());
        }
    }

    private void writeAndSync(Path target, byte[] bytes) throws IOException {
        if (!isSafePath(target) || (Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && !isSafeRegularFile(target))) {
            throw new IOException("Refusing to write through an unsafe marketplace file path: " + target.getFileName());
        }
        try (java.nio.channels.FileChannel channel = java.nio.channels.FileChannel.open(target,
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                java.nio.file.StandardOpenOption.WRITE)) {
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
            while (buffer.hasRemaining()) channel.write(buffer);
            channel.force(true);
        }
    }

    private void moveAtomically(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                throw new IOException("Atomic replacement is unavailable; refusing a non-atomic persistence operation.", unsupported);
            }
    }
}
