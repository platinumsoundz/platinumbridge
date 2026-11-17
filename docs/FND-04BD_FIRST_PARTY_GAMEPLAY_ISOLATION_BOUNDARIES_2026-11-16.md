# FND-04BD — Expand Test Mode isolation boundaries for first-party gameplay modules — 2026-11-16

## Why the registry was expanded

The module gates now cover several additional player-facing systems, but the isolation registry previously described some of their risks only through broad profile, inventory, world and scheduled-task categories. Explicit subsystem entries make it harder for a later assessment to overlook a particular player or world mutation path.

## New fail-closed entries

- `PLAYER_INTERFACE_SCOREBOARDS_AND_PREFERENCES` — HUD, scoreboard, nameplate and player UI preferences.
- `ITEM_FACTORIES_IDENTITIES_AND_PERSISTENT_METADATA` — item factories, custom identities, PDC, ownership and delivery.
- `COMBAT_ENCOUNTERS_AND_DAMAGE_STATE` — combat listeners, encounter directors, damage and boss/world effects.
- `PLAYER_ABILITIES_MOVEMENT_AND_COOLDOWNS` — abilities, traversal, movement state and cooldowns.
- `MOB_AI_PROFILES_AND_ENTITY_METADATA` — mob AI tasks, profile metadata, health/nameplates and entity PDC.
- `PLAYER_HEALTH_FOOD_AND_ATTRIBUTES` — vanilla health, food, attributes and player-data restoration.
- `WORLD_TIME_WEATHER_AND_SLEEP` — shared world time, weather and sleep transitions.
- `VEHICLES_AND_ENTITY_OWNERSHIP` — vehicle entities, ownership, profile and world state.
- `STARTER_KIT_JOIN_DELIVERY_AND_RECEIPTS` — join-time item delivery, inventories and receipt/recovery behavior.
- `PLACEHOLDER_PLAYER_DATA_EXPOSURE` — player-derived values exposed through native placeholders.
- `PLUGIN_DATA_MIGRATION_AND_SHUTDOWN_WRITERS` — legacy data migration and plugin shutdown persistence.

Every new entry starts `UNVERIFIED`, appears in the activation blocker list, and requires explicit evidence or an explicit Test Mode disable decision. No status was promoted.

Extended `TestModeIsolationRegistryTest` to assert the new entries are present in the initial blocker list. Test is authored but not run.