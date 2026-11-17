# FND-04AW — First-party module Test Mode activation gates — 2026-11-16

## Corrected module-state reporting

Several earlier Test Mode guards logged a warning and returned from `enable()` without calling `ModuleContext.markBlocked()`. `ModuleRegistry` therefore could classify those modules as successfully ENABLED even though their service was never constructed. These guards now call `markBlocked()` before returning, so the registry records `BLOCKED`, rolls back any tracked resources, and publishes the correct readiness state.

Corrected existing gates in Shop, Forge, Economy, Properties, Community, Adventure, Population, Spawn Village, Profiles and Admin. Existing Trade, Marketplace, Quests and Survival guards already used the blocked-state contract.

## Added fail-closed module gates

Added explicit TEST-scope `markBlocked()` guards before service construction, listener registration, task scheduling or world/player mutation in:

- UI coordinator and HUD/scoreboard/nameplate features
- Item identity/factory and equipment mastery
- Combat/encounter engine, sleeves and ability engine
- Character builds, skill progression and professions
- Mob profiles and mob behaviour
- Movement abilities and aerial traversal
- Vehicles
- Player vitality
- Starter-kit delivery
- Majority sleep/world-time controls
- Explorer gameplay/rewards
- Native placeholders that expose player-derived data

These modules remain unavailable in Test Mode until their player, inventory, item, entity, world, reward, persistence and client-facing effects are properly scoped. The Platform module remains available as a read-only platform-detection service. Content definitions and audit persistence use the captured session scope.

## Activation status and verification

This batch makes future TEST module readiness more truthful and fail-closed; it does not remove the global `ModuleRegistry` TEST rejection. It does not mark any isolation registry entry ISOLATED or DISABLED_IN_TEST automatically. All module guards remain source safeguards pending tests and runtime verification.

Tests/build were not run. No module was started in TEST scope, and no live player, inventory, world, config or server data was changed.

## Focused lifecycle regression test

Added `ModuleRegistryDependencyTest.intentionallyBlockedModuleIsReportedBlockedAndItsResourcesAreRolledBack`. It exercises `ModuleContext.markBlocked()`, confirms the registry publishes `BLOCKED` rather than `ENABLED`, and verifies partial-startup resources are closed exactly once. Test is authored but not run.

## FND-04AZ — module diagnostic context consistency

The module context now guarantees its diagnostic collector shares the exact immutable storage scope, creating a scoped fallback when none is supplied and rejecting mismatches. This closes a future path where module event-registration failures could have been written to the LIVE diagnostic report from a TEST context. Content and audit services now keep their fallback log details scoped as well. Focused tests are authored but not run.