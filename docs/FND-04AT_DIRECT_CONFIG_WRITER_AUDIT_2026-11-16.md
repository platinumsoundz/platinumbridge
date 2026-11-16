# FND-04AT — Direct server configuration writer inventory — 2026-11-16

## Additional direct writers found

A source-wide search for `saveConfig`, `reloadConfig`, `getConfig().set` and `AtomicConfigStore.save` identified direct configuration mutation paths outside `ConfigurationEngine`:

- `AdminModule` registers developer settings that directly update and save `config.yml`. It now refuses to initialise its developer settings service in TEST scope and logs that the shared LIVE configuration is protected.
- `SpawnVillageService.setServerSpawn()` and `saveRegionSelection()` directly persist server-wide spawn/region configuration. Both now return a clear refusal before mutating the in-memory configuration when their captured `ModuleContext` is TEST-scoped. `SpawnVillageModule` already refuses TEST startup because world edits, blueprints, entities and rollback state are not isolated.
- `PlatinumMenu` contains additional direct config writes, but the menu is skipped under TEST scope. `PlatinumCommand` has direct config writes, but command execution is restricted to the exact setup wizard/catalogue allow-list and its inventory listener is not registered under TEST.

## Limits

This is a targeted source search, not proof that all direct configuration writes or reflection-based callers have been found. `Platinum` still exposes `getConfig()` through its public plugin instance; the direct plugin-instance/public-getter boundary remains UNVERIFIED. External plugins can potentially hold the plugin instance and call public Bukkit APIs, so disabling Bukkit service-provider registration alone is not sufficient.

`SERVER_CONFIGURATION_AND_SETUP_APPROVALS` remains UNVERIFIED. The shared `config.yml` is not a test-owned copy; it is only protected from the source mutation paths reviewed here. The `ModuleRegistry` TEST barrier remains unconditional.

No live configuration, world, player data or server state was changed. Tests/build/runtime verification were not run.