package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Durable proof ledger for server-validated recruitment and rescue grants.
 * Only trusted server-side handlers should call issue; players must never be
 * allowed to manufacture evidence directly.
 */
public final class CompanionAcquisitionEvidenceAuthority {
    @FunctionalInterface
    public interface ProfileSaver {
        void save(PlayerProfile profile);
    }

    private final ProfileSaver saver;

    public CompanionAcquisitionEvidenceAuthority(ProfileSaver saver) {
        this.saver = Objects.requireNonNull(saver, "saver");
    }

    /** Issues proof only after the caller has independently validated the rescue/recruitment event. */
    public boolean issue(PlayerProfile owner, CompanionAcquisitionEvidence evidence) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(evidence, "evidence");
        if (evidence.source() != CompanionAcquisitionSource.RECRUITMENT
                && evidence.source() != CompanionAcquisitionSource.RESCUE) return false;
        String key = key(evidence);
        if (owner.longStatistic(key) == 1L) return true;
        owner.setLongStatistic(key, 1L);
        try {
            saver.save(owner);
            return true;
        } catch (RuntimeException failure) {
            owner.setLongStatistic(key, 0L);
            return false;
        }
    }

    public boolean verify(PlayerProfile owner, CompanionCatalogueEntry entry,
                          CompanionAcquisitionEvidence evidence) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(evidence, "evidence");
        if (evidence.source() != CompanionAcquisitionSource.RECRUITMENT
                && evidence.source() != CompanionAcquisitionSource.RESCUE) return false;
        // Recruitment identifies its family in evidenceId; rescue identifies it
        // in referenceId because evidenceId is the opaque, server-issued encounter
        // token. Bind both formats to the requested catalogue family.
        String familyBinding = evidence.source() == CompanionAcquisitionSource.RESCUE
                ? evidence.referenceId() : evidence.evidenceId();
        if (!entry.acquisitionSources().contains(evidence.source())
                || !familyBinding.endsWith(":" + entry.catalogueId())) return false;
        return owner.longStatistic(key(evidence)) == 1L;
    }

    private static String key(CompanionAcquisitionEvidence evidence) {
        try {
            String raw = evidence.source().name() + ":" + evidence.referenceId()
                    + ":" + evidence.evidenceId();
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            return "adventure.companions.evidence." + HexFormat.of().formatHex(digest, 0, 16);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }
}
