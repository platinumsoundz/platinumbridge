package com.platinum.core.adventure;

import com.platinum.core.profile.PlayerProfile;

/** Source-specific proof check; implementations must query authoritative server-owned state. */
@FunctionalInterface
public interface CompanionAcquisitionVerifier {
    boolean verify(PlayerProfile owner, CompanionCatalogueEntry entry,
                   CompanionAcquisitionEvidence evidence);
}
