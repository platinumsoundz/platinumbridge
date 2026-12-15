package com.platinum.core.sleeve;

import java.util.Map;
import java.util.Set;

/**
 * Registers inert placeholders so the equipment and item pipeline can be
 * tested before canon-approved Sleeve details are entered.
 */
public final class SleevePrototypeCatalog {

    private SleevePrototypeCatalog() {
    }

    public static void register(SleeveRegistry registry) {
        int number = 1;
        for (var id : SleeveIds.all()) {
            String suffix = String.format("%02d", number++);
            registry.register(new SleeveDefinition(
                    id,
                    "Uncatalogued Sleeve " + suffix,
                    "Prototype placeholder. Canon-approved identity, appearance and powers are pending.",
                    Map.of(),
                    Set.of(),
                    false
            ));
        }
    }
}
