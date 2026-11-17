package com.platinum.core.adventure;

import com.platinum.core.content.ContentInstance;
import com.platinum.core.profile.PlayerProfile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Idempotent, evidence-gated companion ownership grant.
 * The evidence verifier must be supplied by a trusted server-side source adapter.
 */
public final class CompanionAcquisitionService {
    @FunctionalInterface
    public interface ProfileSaver {
        void save(PlayerProfile profile);
    }

    public enum Result {
        GRANTED, ALREADY_GRANTED, INVALID_EVIDENCE, UNSUPPORTED_SOURCE,
        ALREADY_OWNED, OWNERSHIP_LIMIT, SAVE_FAILED
    }

    private static final int MAX_OWNED = CompanionRosterRules.MAX_OWNED;

    private final CompanionAcquisitionVerifier verifier;
    private final ProfileSaver saver;

    public CompanionAcquisitionService(CompanionAcquisitionVerifier verifier, ProfileSaver saver) {
        this.verifier = Objects.requireNonNull(verifier, "verifier");
        this.saver = Objects.requireNonNull(saver, "saver");
    }

    public Result grant(PlayerProfile owner, CompanionCatalogueEntry entry,
                        CompanionAcquisitionEvidence evidence) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(evidence, "evidence");
        if (evidence.source() == CompanionAcquisitionSource.MARKETPLACE) {
            return Result.UNSUPPORTED_SOURCE;
        }

        String claimKey = claimKey(evidence);
        if (owner.longStatistic(claimKey) > 0L) return Result.ALREADY_GRANTED;

        int owned = (int) owner.contentInstances().values().stream()
                .filter(CompanionRoster::isCompanion).count();
        if (CompanionRoster.findByCatalogueId(owner, entry.catalogueId()).isPresent()) {
            return Result.ALREADY_OWNED;
        }
        if (owned >= MAX_OWNED) return Result.OWNERSHIP_LIMIT;

        boolean verified;
        try {
            verified = verifier.verify(owner, entry, evidence);
        } catch (RuntimeException failure) {
            return Result.INVALID_EVIDENCE;
        }
        if (!verified) return Result.INVALID_EVIDENCE;

        ContentInstance granted;
        try {
            granted = CompanionRoster.registerOwned(owner, entry, evidence.source());
        } catch (IllegalStateException rejected) {
            return Result.UNSUPPORTED_SOURCE;
        }

        owner.setLongStatistic(claimKey, 1L);
        try {
            saver.save(owner);
            return Result.GRANTED;
        } catch (RuntimeException failure) {
            owner.removeContentInstance(granted.instanceId());
            owner.setLongStatistic(claimKey, 0L);
            return Result.SAVE_FAILED;
        }
    }

    private static String claimKey(CompanionAcquisitionEvidence evidence) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                    (evidence.source().name() + ":" + evidence.referenceId())
                            .getBytes(StandardCharsets.UTF_8));
            return "adventure.companions.claim." + HexFormat.of().formatHex(digest, 0, 16);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }
}
