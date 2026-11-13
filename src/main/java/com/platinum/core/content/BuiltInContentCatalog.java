package com.platinum.core.content;

import com.platinum.core.sleeve.SleeveIds;

import java.util.Map;

/**
 * Registers real first-party content already present in PlatinumBridge.
 *
 * The namespaced IDs are the new cross-platform identities; legacy IDs remain
 * the values stored on existing server items.
 */
public final class BuiltInContentCatalog {

    public static final ContentId PLATINUM_SWORD = new ContentId("platinum", "platinum_sword");
    public static final ContentId GRAPPLING_HOOK = new ContentId("platinum", "grappling_hook");

    private BuiltInContentCatalog() {
    }

    public static void register(
            ContentRegistry content,
            LegacyContentIdentityRegistry legacyIdentities
    ) {
        content.register(new ContentDefinition(
                PLATINUM_SWORD, ContentKind.ITEM, ContentDefinition.CURRENT_SCHEMA_VERSION,
                Map.of(), "Platinum Sword", java.util.Set.of("item", "weapon", "melee", "sword"),
                Map.of(), Map.of()
        ));
        legacyIdentities.register(PLATINUM_SWORD, "weapon.platinum_sword");

        content.register(new ContentDefinition(
                GRAPPLING_HOOK, ContentKind.ITEM, ContentDefinition.CURRENT_SCHEMA_VERSION,
                Map.of(), "Grappling Hook", java.util.Set.of("item", "utility", "movement", "grappling_hook"),
                Map.of(), Map.of()
        ));
        legacyIdentities.register(GRAPPLING_HOOK, "utility.grappling_hook");

        // Reserve the five canonical universe content IDs without inventing
        // names, descriptions, abilities, or visual assets.
        for (ContentId sleeveId : SleeveIds.all()) {
            content.register(new ContentDefinition(sleeveId, ContentKind.SLEEVE, 1, Map.of()));
        }
    }
}
