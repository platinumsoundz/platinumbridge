package com.platinum.core.quest;

import com.platinum.core.profile.PlayerProfile;
import com.platinum.core.profile.ProgressionService;
import com.platinum.core.transaction.TransactionId;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Atomic profile-level claim helper for quest/challenge XP and unlocks.
 * The claim marker, XP/level and staged unlock are committed by one profile
 * save; on any failure the in-memory profile is restored for a safe retry.
 */
public final class ProfileRewardTransaction {
    public record Result<T>(boolean committed, T stagedValue) { }

    private ProfileRewardTransaction() { }

    public static <T> Result<T> commit(PlayerProfile profile, TransactionId transactionId, long rewardXp,
                                       ProgressionService progression, Supplier<T> stage,
                                       Consumer<T> rollback, BooleanSupplier persist) {
        Objects.requireNonNull(transactionId, "transactionId");
        return commit(profile, transactionId.profileClaimKey(), rewardXp, progression, stage, rollback, persist);
    }

    public static <T> Result<T> commit(PlayerProfile profile, String claimKey, long rewardXp,
                                       ProgressionService progression, Supplier<T> stage,
                                       Consumer<T> rollback, BooleanSupplier persist) {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(claimKey, "claimKey");
        if (claimKey.length() > 160 || !claimKey.matches("[a-z0-9]+(?:[._-][a-z0-9]+)*")) {
            throw new IllegalArgumentException("Claim key must be a bounded, lowercase profile key.");
        }
        Objects.requireNonNull(progression, "progression");
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(rollback, "rollback");
        Objects.requireNonNull(persist, "persist");
        if (rewardXp < 0L) throw new IllegalArgumentException("Reward XP cannot be negative.");
        if (profile.longStatistic(claimKey) != 0L) return new Result<>(false, null);

        long previousClaim = profile.longStatistic(claimKey);
        long previousExperience = profile.experience();
        int previousLevel = profile.level();
        T staged = null;
        try {
            profile.setLongStatistic(claimKey, 1L);
            progression.addExperience(profile, rewardXp);
            staged = stage.get();
            if (!persist.getAsBoolean()) throw new IllegalStateException("Profile reward save was not committed.");
            return new Result<>(true, staged);
        } catch (RuntimeException failure) {
            try {
                rollback.accept(staged);
            } catch (RuntimeException ignored) {
                // Restore the core claim and XP even if an optional unlock rollback fails.
            }
            profile.setLongStatistic(claimKey, previousClaim);
            profile.setExperience(previousExperience);
            profile.setLevel(previousLevel);
            return new Result<>(false, null);
        }
    }
}
