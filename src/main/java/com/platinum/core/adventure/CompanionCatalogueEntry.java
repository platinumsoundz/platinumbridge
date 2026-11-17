package com.platinum.core.adventure;

import java.util.Objects;
import java.util.Set;

/** Server-defined companion family entry; marketplace prices are deliberately unset by default. */
public record CompanionCatalogueEntry(
        String catalogueId,
        String displayName,
        String entityType,
        Family family,
        Set<CompanionAcquisitionSource> acquisitionSources,
        long marketplacePrice
) {
    public enum Family { PROTECTOR, PET, MOUNT, SCOUT }

    public CompanionCatalogueEntry {
        if (catalogueId == null || !catalogueId.matches("[a-z0-9][a-z0-9._/-]{0,63}")
                || catalogueId.contains("..") || catalogueId.endsWith("/")) {
            throw new IllegalArgumentException("Invalid companion catalogue ID.");
        }
        if (displayName == null || displayName.isBlank() || displayName.length() > 48
                || displayName.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid companion display name.");
        }
        if (entityType == null || !entityType.matches("[A-Z0-9_]{1,48}")) {
            throw new IllegalArgumentException("Invalid companion entity type.");
        }
        Objects.requireNonNull(family, "family");
        acquisitionSources = Set.copyOf(Objects.requireNonNull(acquisitionSources, "acquisitionSources"));
        if (acquisitionSources.isEmpty()) throw new IllegalArgumentException("At least one acquisition source is required.");
        if (marketplacePrice < -1L) throw new IllegalArgumentException("Marketplace price must be -1 (unset) or non-negative.");
        if (marketplacePrice >= 0L && !acquisitionSources.contains(CompanionAcquisitionSource.MARKETPLACE)) {
            throw new IllegalArgumentException("A marketplace price requires marketplace acquisition to be enabled.");
        }
    }

    public CompanionCatalogueEntry withMarketplacePrice(long price) {
        return new CompanionCatalogueEntry(catalogueId, displayName, entityType, family,
                acquisitionSources, price);
    }

    public boolean marketplaceEnabled() {
        return acquisitionSources.contains(CompanionAcquisitionSource.MARKETPLACE)
                && marketplacePrice >= 1L;
    }
}
