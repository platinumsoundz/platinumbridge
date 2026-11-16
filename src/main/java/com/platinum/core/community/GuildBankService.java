package com.platinum.core.community;

import com.platinum.Platinum;
import com.platinum.core.economy.EconomyService;
import com.platinum.core.economy.EconomyTransferResult;
import com.platinum.core.transaction.TransactionId;
import com.platinum.core.recovery.RecoveryReceiptPolicy;
import com.platinum.core.setup.TestModeStoragePaths;
import com.platinum.core.setup.TestModeStorageScope;
import org.bukkit.Bukkit;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/** Guild treasury backed by native atomic transfers and durable user-intent receipts. */
public final class GuildBankService {
    private final Platinum plugin;
    private final EconomyService economy;
    private final CommunityService community;
    private final GuildBankRequestJournal journal;

    public GuildBankService(Platinum plugin, EconomyService economy, CommunityService community) {
        this(plugin, economy, community, TestModeStorageScope.live());
    }

    public GuildBankService(Platinum plugin, EconomyService economy, CommunityService community,
                           TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.community = Objects.requireNonNull(community, "community");
        this.journal = new GuildBankRequestJournal(
                TestModeStoragePaths.resolve(plugin.getDataFolder().toPath(), storageScope, "guild-bank/requests.yml"),
                plugin.getLogger());
    }

    public static UUID accountId(UUID guildId) {
        return UUID.nameUUIDFromBytes(("platinum:guild-bank:" + Objects.requireNonNull(guildId))
                .getBytes(StandardCharsets.UTF_8));
    }

    /** Legacy five-second identity retained for source compatibility; new menu flows use durable requests. */
    @Deprecated
    public static String transactionId(UUID memberId, UUID guildId, String action,
                                       BigDecimal amount, long nowMillis) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(guildId, "guildId");
        Objects.requireNonNull(amount, "amount");
        if (!"deposit".equals(action) && !"withdraw".equals(action)) {
            throw new IllegalArgumentException("Unsupported guild bank action.");
        }
        long window = Math.floorDiv(nowMillis, 5_000L);
        String key = "platinum:guild-bank-tx:" + guildId + ":" + memberId + ":" + action + ":"
                + amount.stripTrailingZeros().toPlainString() + ":" + window;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    public boolean journalAvailable() { return journal.available(); }

    /** Explicit staff escalation only; this never retries or performs a transfer. */
    public boolean markManualReview(com.platinum.core.transaction.TransactionId requestId, String reason) {
        requirePrimaryThread();
        if (!journal.available() || requestId == null
                || !"guild-bank".equals(requestId.namespace())
                || reason == null || reason.isBlank() || reason.trim().length() > 256) return false;
        GuildBankRequestJournal.Request request = journal.findByRequestId(requestId);
        if (request == null || request.status() != GuildBankRequestJournal.Status.PROCESSING) return false;
        return journal.markManualReview(request.memberId(), request.guildId(), System.currentTimeMillis(), reason.trim());
    }

    /**
     * Reconciles a manual-review request only when the exact durable transfer
     * receipt is present. This method never retries or performs a transfer.
     */
    public boolean confirmTransferReceipt(com.platinum.core.transaction.TransactionId requestId, String reason) {
        requirePrimaryThread();
        if (!journal.available() || requestId == null
                || !"guild-bank".equals(requestId.namespace())
                || reason == null || reason.isBlank() || reason.trim().length() > 256) return false;
        GuildBankRequestJournal.Request request = journal.findByRequestId(requestId);
        if (request == null || request.status() != GuildBankRequestJournal.Status.MANUAL_REVIEW) return false;
        boolean lookupSupported = economy.supportsDurableTransferReceipts();
        boolean lookupCompleted = false;
        boolean transferReceiptFound = false;
        if (lookupSupported) {
            UUID sender = "deposit".equals(request.action())
                    ? request.memberId() : accountId(request.guildId());
            UUID recipient = "deposit".equals(request.action())
                    ? accountId(request.guildId()) : request.memberId();
            try {
                transferReceiptFound = economy.hasProcessedTransfer(sender, recipient, request.amount(),
                        BigDecimal.ZERO, null, request.requestId());
                lookupCompleted = true;
            } catch (RuntimeException lookupFailure) {
                plugin.getLogger().warning("[Guild Bank] Could not confirm exact transfer receipt for "
                        + requestId + ": " + lookupFailure.getMessage());
            }
        }
        if (!RecoveryReceiptPolicy.canConfirmGuildBankCommit(
                lookupSupported, lookupCompleted, transferReceiptFound)) return false;
        return journal.markCommittedAfterReceiptEvidence(
                request.memberId(), request.guildId(), System.currentTimeMillis(), reason.trim());
    }

    public java.util.List<GuildBankRequestJournal.Request> recoveryRequests() {
        requirePrimaryThread();
        return journal.snapshot().stream()
                .filter(request -> request.status() == GuildBankRequestJournal.Status.PROCESSING
                        || request.status() == GuildBankRequestJournal.Status.MANUAL_REVIEW)
                .toList();
    }

    public record RecoveryEvidence(GuildBankRequestJournal.Request request,
                                   boolean receiptLookupSupported,
                                   boolean receiptLookupCompleted,
                                   boolean transferReceiptFound) { }

    /** Read-only exact transfer receipt evidence; this method never retries or mutates a request. */
    public java.util.List<RecoveryEvidence> recoveryEvidence() {
        requirePrimaryThread();
        boolean supported = economy.supportsDurableTransferReceipts();
        java.util.List<RecoveryEvidence> result = new java.util.ArrayList<>();
        for (GuildBankRequestJournal.Request request : recoveryRequests()) {
            boolean found = false;
            boolean completed = false;
            if (supported) {
                try {
                    UUID sender = "deposit".equals(request.action())
                            ? request.memberId() : accountId(request.guildId());
                    UUID recipient = "deposit".equals(request.action())
                            ? accountId(request.guildId()) : request.memberId();
                    found = economy.hasProcessedTransfer(sender, recipient, request.amount(),
                            BigDecimal.ZERO, null, request.requestId());
                    completed = true;
                } catch (RuntimeException lookupFailure) {
                    plugin.getLogger().warning("[Guild Bank] Could not inspect transfer receipt for "
                            + request.requestId() + ": " + lookupFailure.getMessage());
                }
            }
            result.add(new RecoveryEvidence(request, supported, completed, found));
        }
        return java.util.List.copyOf(result);
    }

    public GuildBankRequestJournal.Request currentRequest(UUID memberId, UUID guildId) {
        requirePrimaryThread();
        return journal.find(memberId, guildId);
    }

    /** Creates one durable user intent. The same receipt is shown after reconnect until explicitly cleared. */
    public GuildBankRequestJournal.Request prepareRequest(UUID memberId, UUID guildId,
                                                          String action, BigDecimal amount) {
        requirePrimaryThread();
        if (!journal.available() || memberId == null || guildId == null
                || !guildId.equals(community.guildId(memberId))) return null;
        CommunityService.GuildInfo guild = community.guildInfo(memberId);
        if (guild == null || ("withdraw".equals(action) && !GuildRoleRules.canWithdraw(guild.role()))
                || !("deposit".equals(action) || "withdraw".equals(action))) return null;
        GuildBankRequestJournal.Request existing = journal.find(memberId, guildId);
        if (existing != null) return existing;
        if (!journal.begin(memberId, guildId, action, amount, System.currentTimeMillis())) return null;
        return journal.find(memberId, guildId);
    }

    public boolean cancelRequest(UUID memberId, UUID guildId, TransactionId requestId) {
        requirePrimaryThread();
        GuildBankRequestJournal.Request request = journal.find(memberId, guildId);
        return request != null && request.requestId().equals(requestId)
                && request.status() == GuildBankRequestJournal.Status.PREPARED
                && journal.markCancelled(memberId, guildId, System.currentTimeMillis());
    }

    /** A new transfer can only be prepared after the user explicitly clears a terminal receipt. */
    public boolean clearTerminalRequest(UUID memberId, UUID guildId) {
        requirePrimaryThread();
        return journal.clearTerminal(memberId, guildId);
    }

    public EconomyTransferResult executeRequest(UUID memberId, TransactionId requestId) {
        requirePrimaryThread();
        if (memberId == null || requestId == null) {
            return unavailable(requestId == null ? "" : requestId.toString(), BigDecimal.ZERO,
                    "A member and saved request ID are required.");
        }
        GuildBankRequestJournal.Request request = journal.findByRequestId(requestId);
        if (request == null || !request.memberId().equals(memberId)) {
            return unavailable(requestId.toString(), BigDecimal.ZERO,
                    "No matching saved Guild Bank request exists for this player.");
        }
        if (request.status() == GuildBankRequestJournal.Status.COMMITTED) return duplicate(request);
        if (request.status() == GuildBankRequestJournal.Status.MANUAL_REVIEW) {
            return unavailable(requestId.toString(), request.amount(),
                    "This transfer needs staff reconciliation; it will not be retried automatically.");
        }
        if (request.status() == GuildBankRequestJournal.Status.FAILED
                || request.status() == GuildBankRequestJournal.Status.CANCELLED) {
            return unavailable(requestId.toString(), request.amount(),
                    "This request is no longer active. Start a new transfer.");
        }

        UUID member = request.memberId();
        UUID guild = request.guildId();
        UUID bank = accountId(guild);
        UUID sender = "deposit".equals(request.action()) ? member : bank;
        UUID recipient = "deposit".equals(request.action()) ? bank : member;
        boolean durableReceipts = economy.supportsDurableTransferReceipts();

        if (request.status() == GuildBankRequestJournal.Status.PROCESSING) {
            try {
                if (economy.hasProcessedTransfer(sender, recipient, request.amount(),
                        BigDecimal.ZERO, null, request.requestId())) {
                    if (!journal.markCommitted(member, guild, System.currentTimeMillis())) {
                        plugin.getLogger().severe("[Guild Bank] Exact transfer receipt exists but journal completion could not be saved: "
                                + request.requestId());
                    }
                    return duplicate(request);
                }
            } catch (RuntimeException receiptFailure) {
                journal.markManualReview(member, guild, System.currentTimeMillis(),
                        "exact-transfer-receipt-query-failed");
                return unavailable(requestId.toString(), request.amount(),
                        "The previous transfer receipt could not be checked. Staff review is required.");
            }
            if (!durableReceipts) {
                journal.markManualReview(member, guild, System.currentTimeMillis(),
                        "provider-cannot-prove-transfer-receipt");
                return unavailable(requestId.toString(), request.amount(),
                        "The previous transfer outcome cannot be proven by this provider. Staff review is required.");
            }
        }

        if (!guild.equals(community.guildId(member))) {
            if (request.status() == GuildBankRequestJournal.Status.PREPARED) {
                journal.markFailed(member, guild, System.currentTimeMillis(), "guild-membership-changed");
            } else {
                journal.markManualReview(member, guild, System.currentTimeMillis(), "guild-membership-changed-during-transfer");
            }
            return unavailable(requestId.toString(), request.amount(),
                    "Your guild membership changed before this transfer could be safely completed.");
        }
        CommunityService.GuildInfo guildInfo = community.guildInfo(member);
        if (guildInfo == null || ("withdraw".equals(request.action())
                && !GuildRoleRules.canWithdraw(guildInfo.role()))) {
            if (request.status() == GuildBankRequestJournal.Status.PREPARED) {
                journal.markFailed(member, guild, System.currentTimeMillis(), "guild-role-no-longer-authorized");
            } else {
                journal.markManualReview(member, guild, System.currentTimeMillis(), "guild-role-changed-during-transfer");
            }
            return unavailable(requestId.toString(), request.amount(),
                    "Your current guild role does not permit this transfer.");
        }

        if (request.status() == GuildBankRequestJournal.Status.PREPARED) {
            if (!durableReceipts) {
                journal.markFailed(member, guild, System.currentTimeMillis(),
                        "provider-does-not-support-atomic-transfer-receipts");
                return unavailable(requestId.toString(), request.amount(),
                        "The active economy provider does not support safe durable Guild Bank transfers.");
            }
            if (!journal.markProcessing(member, guild, System.currentTimeMillis())) {
                return unavailable(requestId.toString(), request.amount(),
                        "The Guild Bank request could not be advanced safely.");
            }
        }

        EconomyTransferResult result = economy.transfer(sender, recipient, request.amount(),
                BigDecimal.ZERO, null, request.requestId(),
                "Guild bank " + request.action() + " " + guild);
        if (result.successful()) {
            if (!journal.markCommitted(member, guild, System.currentTimeMillis())) {
                plugin.getLogger().severe("[Guild Bank] Transfer committed but request receipt could not be saved: "
                        + requestId);
            }
            return result;
        }
        try {
            if (economy.hasProcessedTransfer(sender, recipient, request.amount(),
                    BigDecimal.ZERO, null, request.requestId())) {
                if (!journal.markCommitted(member, guild, System.currentTimeMillis())) {
                    plugin.getLogger().severe("[Guild Bank] Exact transfer receipt exists but request completion could not be saved: "
                            + requestId);
                }
                return duplicate(request);
            }
        } catch (RuntimeException receiptFailure) {
            journal.markManualReview(member, guild, System.currentTimeMillis(),
                    "exact-transfer-receipt-query-failed-after-attempt");
            return unavailable(requestId.toString(), request.amount(),
                    "The transfer result is uncertain and its receipt could not be checked. Staff review is required.");
        }
        switch (result.status()) {
            case INVALID_AMOUNT, INVALID_ACCOUNT, INSUFFICIENT_FUNDS, NO_PROVIDER ->
                    journal.markFailed(member, guild, System.currentTimeMillis(), result.status().name());
            case PROVIDER_ERROR -> {
                if (!durableReceipts) {
                    journal.markManualReview(member, guild, System.currentTimeMillis(), result.status().name());
                }
                // With durable provider receipts, keep PROCESSING and retry only with this same request ID.
            }
            case DUPLICATE_TRANSACTION ->
                    journal.markManualReview(member, guild, System.currentTimeMillis(),
                            "duplicate-id-without-matching-transfer-receipt");
            case SUCCESS -> { }
        }
        return result;
    }

    public GuildBankRequestJournal.Request reconcileCurrentRequest(UUID memberId, UUID guildId) {
        requirePrimaryThread();
        GuildBankRequestJournal.Request request = journal.find(memberId, guildId);
        if (request == null || request.status() != GuildBankRequestJournal.Status.PROCESSING) return request;
        UUID sender = "deposit".equals(request.action()) ? request.memberId() : accountId(request.guildId());
        UUID recipient = "deposit".equals(request.action()) ? accountId(request.guildId()) : request.memberId();
        try {
            if (economy.hasProcessedTransfer(sender, recipient, request.amount(),
                    BigDecimal.ZERO, null, request.requestId())) {
                if (!journal.markCommitted(memberId, guildId, System.currentTimeMillis())) {
                    plugin.getLogger().severe("[Guild Bank] Recovered transfer receipt but could not persist completion: "
                            + request.requestId());
                }
            } else if (!economy.supportsDurableTransferReceipts()) {
                journal.markManualReview(memberId, guildId, System.currentTimeMillis(),
                        "provider-cannot-prove-transfer-receipt");
            }
        } catch (RuntimeException failure) {
            journal.markManualReview(memberId, guildId, System.currentTimeMillis(),
                    "transfer-receipt-reconciliation-failed");
            plugin.getLogger().severe("[Guild Bank] Could not reconcile request " + request.requestId()
                    + ": " + failure.getMessage());
        }
        return journal.find(memberId, guildId);
    }

    public BigDecimal balance(UUID memberId) {
        UUID guildId = community.guildId(memberId);
        return guildId == null ? null : economy.balance(accountId(guildId));
    }

    public boolean canDisband(UUID guildId) {
        BigDecimal balance = economy.balance(accountId(guildId));
        return balance != null && balance.signum() == 0;
    }

    private static EconomyTransferResult duplicate(GuildBankRequestJournal.Request request) {
        return new EconomyTransferResult(EconomyTransferResult.Status.DUPLICATE_TRANSACTION,
                request.requestId().toString(), "platinum", request.amount(), BigDecimal.ZERO,
                null, null, null, "This exact Guild Bank request was already processed.");
    }

    private static EconomyTransferResult unavailable(String id, BigDecimal amount, String message) {
        return new EconomyTransferResult(EconomyTransferResult.Status.PROVIDER_ERROR,
                id == null ? "" : id, "platinum", amount == null ? BigDecimal.ZERO : amount,
                BigDecimal.ZERO, null, null, null, message);
    }

    private static void requirePrimaryThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Guild Bank requests must run on the server thread.");
        }
    }
}
