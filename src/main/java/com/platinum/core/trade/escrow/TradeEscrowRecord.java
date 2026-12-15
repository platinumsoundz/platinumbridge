package com.platinum.core.trade.escrow;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable durable escrow record for one item-only player trade.
 *
 * <p>The escrow payloads themselves live in the persistence adapter; this
 * record carries each offer's SHA-256 fingerprint and stack count so a
 * restart can prove which offers were escrowed, which offer version each
 * player confirmed, and which deliveries/returns were already recorded.
 * Currency is rejected outright: item trades only until an atomic
 * two-account transfer exists (see docs/PLAYER_TRADING_SYSTEM.md).
 *
 * <p>Pure Java, no Bukkit/Paper types, no 5 Sleeves coupling. Player
 * identity is UUID only.
 */
public record TradeEscrowRecord(
        UUID tradeId,
        UUID playerA,
        UUID playerB,
        long offerVersion,
        String offerAHash,
        int offerAStacks,
        String offerBHash,
        int offerBStacks,
        long confirmedVersionA,
        long confirmedVersionB,
        long currencyMinorUnits,
        TradeEscrowState state,
        boolean deliveredToA,
        boolean deliveredToB,
        boolean returnedToA,
        boolean returnedToB,
        long createdAtMillis,
        long updatedAtMillis) {

    /** One player's offer cannot exceed a full inventory of stacks. */
    public static final int MAX_OFFER_STACKS = 36;
    private static final Pattern SHA_256 = Pattern.compile("[a-f0-9]{64}");

    public TradeEscrowRecord {
        Objects.requireNonNull(tradeId, "tradeId");
        Objects.requireNonNull(playerA, "playerA");
        Objects.requireNonNull(playerB, "playerB");
        Objects.requireNonNull(state, "state");
        if (playerA.equals(playerB)) {
            throw new IllegalArgumentException("a player cannot trade with themselves");
        }
        if (offerVersion < 1L) {
            throw new IllegalArgumentException("offerVersion must be >= 1");
        }
        checkOffer(offerAHash, offerAStacks, "offerA");
        checkOffer(offerBHash, offerBStacks, "offerB");
        if (confirmedVersionA < 0L || confirmedVersionA > offerVersion
                || confirmedVersionB < 0L || confirmedVersionB > offerVersion) {
            throw new IllegalArgumentException("confirmed version outside offer version range");
        }
        if (currencyMinorUnits != 0L) {
            throw new IllegalArgumentException(
                    "currency offers are not supported until atomic two-account transfer exists");
        }
        if (createdAtMillis < 0L || updatedAtMillis < createdAtMillis) {
            throw new IllegalArgumentException("timestamps out of order");
        }
        boolean anyDelivered = deliveredToA || deliveredToB;
        boolean anyReturned = returnedToA || returnedToB;
        if (anyDelivered && anyReturned) {
            throw new IllegalArgumentException("escrow cannot be both delivered and returned");
        }
        switch (state) {
            case OPEN -> {
                if (anyDelivered || anyReturned) {
                    throw new IllegalArgumentException("OPEN escrow has no deliveries or returns");
                }
            }
            case COMMITTING -> {
                if (anyReturned) {
                    throw new IllegalArgumentException("COMMITTING escrow has no returns");
                }
            }
            case COMMITTED -> {
                if (!deliveredToA || !deliveredToB || anyReturned) {
                    throw new IllegalArgumentException("COMMITTED requires both deliveries");
                }
            }
            case RETURNING -> {
                if (anyDelivered) {
                    throw new IllegalArgumentException("RETURNING escrow has no deliveries");
                }
            }
            case RETURNED -> {
                if (!returnedToA || !returnedToB || anyDelivered) {
                    throw new IllegalArgumentException("RETURNED requires both returns");
                }
            }
            case REVIEW_REQUIRED -> {
                // Any recorded evidence is preserved for the human reviewer.
            }
        }
    }

    private static void checkOffer(String hash, int stacks, String label) {
        if (hash == null || !SHA_256.matcher(hash).matches()) {
            throw new IllegalArgumentException(label + " hash must be 64 lowercase hex chars");
        }
        if (stacks < 0 || stacks > MAX_OFFER_STACKS) {
            throw new IllegalArgumentException(label + " stacks out of bounds: " + stacks);
        }
    }

    /** A newly persisted escrow: version 1, unconfirmed, nothing moved yet. */
    public static TradeEscrowRecord open(UUID tradeId, UUID playerA, UUID playerB,
                                         String offerAHash, int offerAStacks,
                                         String offerBHash, int offerBStacks,
                                         long nowMillis) {
        return new TradeEscrowRecord(tradeId, playerA, playerB, 1L,
                offerAHash, offerAStacks, offerBHash, offerBStacks, 0L, 0L, 0L,
                TradeEscrowState.OPEN, false, false, false, false, nowMillis, nowMillis);
    }

    /** Both players confirmed exactly the current offer version. */
    public boolean bothConfirmedCurrentVersion() {
        return confirmedVersionA == offerVersion && confirmedVersionB == offerVersion;
    }

    public boolean isTerminal() {
        return state == TradeEscrowState.COMMITTED
                || state == TradeEscrowState.RETURNED
                || state == TradeEscrowState.REVIEW_REQUIRED;
    }

    TradeEscrowRecord copy(long newOfferVersion, String newOfferAHash, int newOfferAStacks,
                           String newOfferBHash, int newOfferBStacks,
                           long newConfirmedA, long newConfirmedB,
                           TradeEscrowState newState,
                           boolean newDeliveredA, boolean newDeliveredB,
                           boolean newReturnedA, boolean newReturnedB, long nowMillis) {
        if (nowMillis < updatedAtMillis) {
            throw new IllegalArgumentException("escrow clock moved backwards");
        }
        return new TradeEscrowRecord(tradeId, playerA, playerB, newOfferVersion,
                newOfferAHash, newOfferAStacks, newOfferBHash, newOfferBStacks,
                newConfirmedA, newConfirmedB, currencyMinorUnits, newState,
                newDeliveredA, newDeliveredB, newReturnedA, newReturnedB,
                createdAtMillis, nowMillis);
    }
}
