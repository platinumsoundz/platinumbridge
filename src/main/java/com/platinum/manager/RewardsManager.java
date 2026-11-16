package com.platinum.manager;

import com.platinum.Platinum;
import com.platinum.api.RewardProvider;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Coordinates reward calculations and provider execution.
 *
 * Callers that may retry an event should use the overload accepting a stable
 * transaction ID (for example, "quest:daily_intro:" + player UUID).
 */
public class RewardsManager {

    public record ProviderSnapshot(String id, String implementation, boolean registered,
                                   long invocations, long eligible, long successes, long failures,
                                   String lastOutcome, String lastError) { }

    private static final class ProviderDiagnostics {
        private long invocations;
        private long eligible;
        private long successes;
        private long failures;
        private String lastOutcome = "NOT_CALLED";
        private String lastError = "";
    }

    public enum DistributionResult {
        COMPLETED,
        ALREADY_PROCESSED,
        LEDGER_UNAVAILABLE,
        NO_ELIGIBLE_PROVIDERS,
        FAILED
    }

    private final Platinum plugin;
    private final List<RewardProvider> providers = new ArrayList<>();
    private final Map<RewardProvider, ProviderDiagnostics> providerDiagnostics = new IdentityHashMap<>();
    private final RewardTransactionLedger ledger;

    public RewardsManager(Platinum plugin) {
        this(plugin, Objects.requireNonNull(plugin, "plugin").storageScope());
    }

    public RewardsManager(Platinum plugin,
                          com.platinum.core.setup.TestModeStorageScope storageScope) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(storageScope, "storageScope");
        if (storageScope.isTest()) {
            throw new IllegalStateException("Reward providers and their external side effects are not isolated for Test Mode.");
        }
        this.ledger = new RewardTransactionLedger(plugin);
    }

    public double calculateReward(Player player) {
        double baseReward = 10.0;
        double multiplier = 1.0;

        // The step counter is optional; missing mechanics must not break rewards.
        if (plugin.getMechanicsManager() != null
                && plugin.getMechanicsManager().getStepCounterHandler() != null) {
            double steps = plugin.getMechanicsManager().getStepCounterHandler().getSteps(player);
            if (steps > 5000) multiplier += 0.5;
            if (steps > 10000) multiplier += 1.0;
        }

        return baseReward * multiplier;
    }

    public List<ProviderSnapshot> providerSnapshots() {
        List<ProviderSnapshot> snapshot = new ArrayList<>();
        for (RewardProvider provider : List.copyOf(providers)) {
            ProviderDiagnostics stats = providerDiagnostics.computeIfAbsent(provider,
                    ignored -> new ProviderDiagnostics());
            snapshot.add(new ProviderSnapshot(provider.providerId(), provider.getClass().getName(), true,
                    stats.invocations, stats.eligible, stats.successes, stats.failures,
                    stats.lastOutcome, stats.lastError));
        }
        return List.copyOf(snapshot);
    }

    public void registerProvider(RewardProvider provider) {
        Objects.requireNonNull(provider, "provider");
        if (!providers.contains(provider)) {
            providers.add(provider);
            providerDiagnostics.put(provider, new ProviderDiagnostics());
        }
    }

    /**
     * Removes a provider when its bridge is stopped or reloaded. This prevents
     * stale integrations from remaining in the reward pipeline.
     */
    public void unregisterProvider(RewardProvider provider) {
        if (provider == null) {
            return;
        }
        providers.remove(provider);
        providerDiagnostics.remove(provider);
    }

    /**
     * Compatibility entry point for older callers. Since it creates a fresh
     * transaction ID, callers that can retry must migrate to the stable-ID
     * overload to receive duplicate protection.
     */
    public void distributeRewards(Player player, String triggerType, Map<String, Object> context) {
        distributeRewards(player, triggerType, "legacy:" + UUID.randomUUID(), context);
    }

    /**
     * Distributes a reward at most once per stable transaction ID.
     *
     * The ledger writes STARTED before invoking providers. A failure is marked
     * FAILED and is not automatically replayed because external providers may
     * have completed a side effect before throwing.
     */
    public DistributionResult distributeRewards(Player player, String triggerType,
                                                  String transactionId,
                                                  Map<String, Object> context) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(triggerType, "triggerType");
        Objects.requireNonNull(context, "context");

        RewardTransactionLedger.BeginResult begin;
        try {
            begin = ledger.begin(transactionId);
        } catch (IllegalArgumentException invalidId) {
            plugin.getLogger().warning("Rejected invalid reward transaction ID: " + invalidId.getMessage());
            return DistributionResult.FAILED;
        }

        if (begin == RewardTransactionLedger.BeginResult.UNAVAILABLE) {
            return DistributionResult.LEDGER_UNAVAILABLE;
        }
        if (begin == RewardTransactionLedger.BeginResult.ALREADY_EXISTS) {
            audit(player, triggerType, transactionId, "DUPLICATE", "Reward transaction already exists.");
            return DistributionResult.ALREADY_PROCESSED;
        }

        int eligible = 0;
        int succeeded = 0;
        try {
            double rewardValue = calculateReward(player);
            if (!Double.isFinite(rewardValue) || rewardValue < 0.0) {
                throw new IllegalStateException("Calculated reward is invalid.");
            }

            Map<String, Object> rewardContext = new LinkedHashMap<>(context);
            rewardContext.put("calculated_value", rewardValue);
            rewardContext.put("reward_transaction_id", transactionId);

            List<String> providerFailures = new ArrayList<>();
            for (RewardProvider provider : List.copyOf(providers)) {
                ProviderDiagnostics stats = providerDiagnostics.computeIfAbsent(provider,
                        ignored -> new ProviderDiagnostics());
                stats.invocations++;
                String providerId = safeProviderId(provider);
                try {
                    if (!provider.shouldReward(player, triggerType)) {
                        stats.lastOutcome = "SKIPPED";
                        stats.lastError = "";
                        continue;
                    }
                    eligible++;
                    stats.eligible++;
                    provider.grantRewards(player, rewardContext);
                    succeeded++;
                    stats.successes++;
                    stats.lastOutcome = "SUCCESS";
                    stats.lastError = "";
                } catch (Exception providerFailure) {
                    stats.failures++;
                    stats.lastOutcome = "FAILED";
                    stats.lastError = safeMessage(providerFailure);
                    providerFailures.add(providerId + ": " + safeMessage(providerFailure));
                    // Providers are independent. Record this failure, then give
                    // the remaining providers their chance to process the reward.
                }
            }

            if (!providerFailures.isEmpty()) {
                boolean markedFailed = ledger.fail(transactionId);
                String failureSummary = String.join(" | ", providerFailures);
                plugin.getLogger().severe("Reward transaction " + transactionId + " had "
                        + providerFailures.size() + " provider failure(s); "
                        + succeeded + " provider(s) completed. " + failureSummary);
                audit(player, triggerType, transactionId, "PARTIAL_FAILURE",
                        "Completed providers: " + succeeded + "; eligible providers: " + eligible
                                + "; ledger marked failed: " + markedFailed + "; " + failureSummary);
                return DistributionResult.FAILED;
            }

            if (!ledger.complete(transactionId)) {
                audit(player, triggerType, transactionId, "LEDGER_ERROR",
                        "Providers completed but transaction completion could not be persisted.");
                return DistributionResult.FAILED;
            }

            audit(player, triggerType, transactionId, "COMPLETED",
                    "Eligible providers: " + eligible + "; completed providers: " + succeeded + ".");
            return eligible == 0 ? DistributionResult.NO_ELIGIBLE_PROVIDERS
                    : DistributionResult.COMPLETED;
        } catch (Exception failure) {
            ledger.fail(transactionId);
            String failureMessage = safeMessage(failure);
            plugin.getLogger().severe("Reward transaction " + transactionId + " failed after "
                    + succeeded + " provider(s): " + failureMessage);
            audit(player, triggerType, transactionId, "FAILED",
                    "Completed providers before failure: " + succeeded + "; " + failureMessage);
            return DistributionResult.FAILED;
        }
    }

    public RewardTransactionLedger ledger() {
        return ledger;
    }

    private static String safeMessage(Throwable failure) {
        String message = failure == null ? "Unknown error" : failure.getMessage();
        if (message == null || message.isBlank()) message = failure == null
                ? "Unknown error" : failure.getClass().getSimpleName();
        message = message.replaceAll("(?i)(password|passwd|token|secret|api[_-]?key|authorization)(\\s*[:=]\\s*)([^\\s,;]+)",
                "$1$2[REDACTED]");
        return message.length() > 240 ? message.substring(0, 240) : message;
    }

    private static String safeProviderId(RewardProvider provider) {
        try {
            String id = provider.providerId();
            if (id == null || id.isBlank()) return provider.getClass().getName();
            return id.length() > 100 ? id.substring(0, 100) : id;
        } catch (RuntimeException failure) {
            return provider.getClass().getName() + " (providerId unavailable)";
        }
    }

    private void audit(Player player, String triggerType, String transactionId,
                       String outcome, String details) {
        try {
            if (plugin.getAuditModule() != null) {
                plugin.getAuditModule().audit().record(
                        "system", null, "reward.distribution",
                        player.getUniqueId() + ":" + triggerType + ":" + transactionId,
                        outcome, details);
            }
        } catch (RuntimeException auditUnavailable) {
            plugin.getLogger().warning("Could not enqueue reward audit record: "
                    + auditUnavailable.getMessage());
        }
    }
}
