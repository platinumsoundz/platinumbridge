package com.platinum.core.adventure;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Initial companion family catalogue. Prices remain unset until server balance is approved. */
public final class CompanionCatalogue {
    private static final List<CompanionCatalogueEntry> ENTRIES = List.of(
            new CompanionCatalogueEntry("wolf", "Wolf Companion", "WOLF",
                    CompanionCatalogueEntry.Family.PROTECTOR,
                    java.util.Set.of(CompanionAcquisitionSource.RECRUITMENT,
                            CompanionAcquisitionSource.RESCUE, CompanionAcquisitionSource.MARKETPLACE,
                            CompanionAcquisitionSource.QUEST, CompanionAcquisitionSource.EVENT), -1L),
            new CompanionCatalogueEntry("cat", "Cat Companion", "CAT",
                    CompanionCatalogueEntry.Family.PET,
                    java.util.Set.of(CompanionAcquisitionSource.RESCUE,
                            CompanionAcquisitionSource.MARKETPLACE, CompanionAcquisitionSource.ACHIEVEMENT,
                            CompanionAcquisitionSource.EXPLORATION), -1L),
            new CompanionCatalogueEntry("horse", "Horse Companion", "HORSE",
                    CompanionCatalogueEntry.Family.MOUNT,
                    java.util.Set.of(CompanionAcquisitionSource.RECRUITMENT,
                            CompanionAcquisitionSource.RESCUE, CompanionAcquisitionSource.MARKETPLACE,
                            CompanionAcquisitionSource.QUEST, CompanionAcquisitionSource.EVENT), -1L),
            new CompanionCatalogueEntry("parrot", "Parrot Companion", "PARROT",
                    CompanionCatalogueEntry.Family.SCOUT,
                    java.util.Set.of(CompanionAcquisitionSource.RESCUE,
                            CompanionAcquisitionSource.MARKETPLACE, CompanionAcquisitionSource.ACHIEVEMENT,
                            CompanionAcquisitionSource.EXPLORATION, CompanionAcquisitionSource.EVENT), -1L)
    );

    private static final Map<String, CompanionCatalogueEntry> BY_ID = ENTRIES.stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(
                    CompanionCatalogueEntry::catalogueId, entry -> entry));

    private CompanionCatalogue() { }

    public static List<CompanionCatalogueEntry> entries() { return ENTRIES; }

    public static Optional<CompanionCatalogueEntry> find(String catalogueId) {
        return Optional.ofNullable(BY_ID.get(catalogueId));
    }
}
