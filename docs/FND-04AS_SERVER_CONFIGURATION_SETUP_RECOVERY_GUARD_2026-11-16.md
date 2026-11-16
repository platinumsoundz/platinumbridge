# FND-04AS — Server-wide configuration and setup recovery LIVE-only guard — 2026-11-16

## Boundary found

`ConfigurationEngine.loadConfigurations()` called `saveDefaultConfig()` unconditionally, which can create the shared `config.yml`. The engine also exposes read/preview/reload/save operations over that same server-wide file. Separately, startup setup recovery inspected the LIVE `setup-transaction.journal`, `config.yml` digest and backup directory, and `ServerSetupTransactionExecutor` constructed LIVE approval, backup, audit and journal stores and writes the shared configuration.

Those paths are not session-scoped. A future Test Mode must not create, inspect, approve, apply, reload, overwrite or reconcile the LIVE setup transaction as if it were test data.

## Source safeguards

- `ConfigurationEngine` now captures the same immutable `TestModeStorageScope` supplied by `Platinum` and verifies that it matches `DiagnosticService`.
- LIVE startup preserves `saveDefaultConfig()` behaviour. TEST startup requires an existing regular non-symlink `config.yml`, validates it in memory, and never creates or repairs the shared file.
- Configuration file preview/impact inspection is unavailable in TEST. Runtime reload, protected setup reload and configuration save are refused in TEST.
- `Platinum` passes its captured scope into `ConfigurationEngine`.
- Startup setup journal/config digest/backup inspection now skips under TEST scope and emits a clear warning. It does not read LIVE recovery records or backups.
- `ServerSetupTransactionExecutor` captures `ModuleRegistry.storageScope()` and rejects TEST before constructing LIVE approval, backup, audit or journal stores. `apply()` repeats the scope check before any transaction work.

## Tests

Added pure scope-policy tests for the protected setup transaction executor and configuration mutation policy. These tests are authored but have not been run.

## Remaining limits

This does not make `config.yml` a TEST-owned configuration file. TEST would still consume the existing shared configuration as read-only startup input, and this is not proof that every module or direct plugin caller treats it safely. `SERVER_CONFIGURATION_AND_SETUP_APPROVALS` remains UNVERIFIED in `TestModeIsolationRegistry`; setup approval/apply/reconcile remain unavailable. The global `ModuleRegistry` TEST barrier remains unconditional.

No configuration file, setup approval, backup, audit record, transaction journal, player/world data or live server was changed. No build, tests, CI, JAR, deployment, merge or release was performed.

## Follow-up — FND-04AT direct writer audit

The follow-up search found direct writers in AdminModule and SpawnVillageService in addition to ConfigurationEngine. AdminModule now leaves its developer-setting service unavailable under TEST; SpawnVillage spawn/region config write methods refuse TEST directly. PlatinumMenu and PlatinumCommand remain guarded by their existing TEST exclusions. This is a targeted source search only; public plugin-instance/getConfig access remains unverified.

## Follow-up — FND-04AU inherited Bukkit config API

`Platinum` now returns a detached config snapshot under TEST and blocks inherited save/reload/default config copy and root config resource replacement. This protects ordinary JavaPlugin entry points but does not sandbox filesystem/reflection access. The direct external plugin caller and server-configuration boundaries remain UNVERIFIED.