# PlatinumBridge v1.2 consolidation status

**Working branch:** `feature/standalone-core`  
**Status:** Source consolidation complete; awaiting a fresh local Gradle build and Paper runtime acceptance. The v1.2 JAR has not yet been built or installed.

## Consolidated into the working branch

- Preserved the current standalone core and the latest player-first command routing:
  - `/platinum`, `/platinum menu`, and `/menu` open the player menu.
  - `/platinum admin` remains capability-gated; staff-panel pages and player-inspection screens recheck permissions when opened and on every menu click, so stale open menus cannot preserve access after a permission change.
- Added a read-only plugin inventory. It catalogues all Bukkit plugins visible to the server, including version, enabled state, main class, hard/soft dependencies, load-before metadata, commands, declared permissions, and registered services where Bukkit exposes them.
- Added a protected `/platinum plugins` staff command to inspect that inventory.
- Added world profile and feature ownership foundations, exposed through `ModuleContext` so future modules can resolve the active world/player profile and query explicit ownership:
  - `legacy` and `platinum` profiles are defined.
  - Unassigned worlds fall back to `legacy`; world assignments use stable namespaced world keys rather than display names.
  - No world is automatically assigned to Platinum.
  - Feature ownership is empty by default; no provider is inferred.
- Added read-only legacy adapter contracts and a ViaVersion metadata observation adapter.
- Added focused tests for plugin inventory data, adapter isolation, world profile resolution, and feature ownership.
- Kept the duplicate `core.modules` mapping fixed, the trade module disabled pending escrow recovery acceptance, the vehicle module disabled while that roadmap work is on hold, and the module configuration/registration order aligned with dependencies.
- Added permission regression tests: ordinary players have no staff capabilities by default; VIP-only permission checks do not satisfy admin, developer, or moderator capabilities; moderator capabilities do not imply administrator or developer access. The repository currently contains 92 Java test classes.
- Audited the player command routes: players can open their own skills, progression, survival, economy balance/history, marketplace and community flows; viewing or changing another player's data remains staff-gated. Moderator actions use separate capabilities. Admin and developer tools remain separate from VIP.

## Explicit safety boundaries

Plugin discovery is not proof of API compatibility. A detected plugin is not automatically safe to replace. The inventory does not disable plugins, alter service registrations, or transfer ownership. Ownership guards are currently policy foundations, not yet wired to shut off active gameplay modules; the default legacy fallback therefore does not change current module behaviour. The `/platinum plugins` command is restricted to staff with `admin.panel`.

Automatic handover remains a future guarded capability. It may only occur after Platinum has a verified replacement for the specific feature, migration and dependency checks pass, and rollback is available. Unknown plugins remain untouched.

Existing worlds remain legacy-owned by default. A server operator must explicitly assign a world profile and feature provider after staging acceptance.

## Reviewed but not blindly ported

- Explorer/World Atlas is a separate feature set with persistence, rewards, waypoints, scanning limits, protection policy and command wiring. It has not been imported as a half-wired module; it remains a separate integration task.
- The compile-fix branch's alternate ShopSaleLedger changes use a different persisted line format. They require an explicit compatibility migration before adoption.
- The alternate SpawnVillageService adds spawn-selection/config mutation behaviour and needs dedicated staging acceptance before adoption.
- Older MobProfileModule and SurvivalModule variants are behind the current feature branch and were not used to overwrite newer implementations.
- Batch 14 companions and vehicles remains on hold.

## Verification boundary

- Source changes are committed to `feature/standalone-core`.
- The GitHub Actions workflow that repeatedly fails before useful test execution remains excluded from the acceptance process.
- No fresh v1.2 Gradle build or Paper runtime test has yet been performed after these changes.
- Source-level API modernization has been applied across the command and staff menu, UI, survival, mob-profile, mob behaviour, movement, adventure, vehicle, community, quest, trade, shop, spawn, forge, dungeon and item-factory paths. This includes Paper `AsyncChatEvent`, Adventure titles/action bars, Component item metadata, registry-backed biome keys, server-side movement collision checks and profile bans. The deprecated string titles, title-reset/action-bar calls, inventory titles, item metadata, custom-name, biome-key, ChatColor, player/mob ground-state and legacy name-ban calls found in those paths have been replaced. A fresh build is still required to identify any remaining warnings; `-Xlint:deprecation` must remain enabled.
- No JAR has been produced, copied, installed, or deployed as v1.2.

## Remaining gates

1. Run one fresh Termux `clean build` so Gradle compiles the latest committed source and executes the 92 test classes. The repeatedly failing GitHub Actions workflow remains excluded.
2. If the fresh compiler output identifies remaining source warnings or errors, fix those before accepting the artifact; keep `-Xlint:deprecation` enabled.
3. Confirm the resulting JAR exists and has a fresh timestamp, then copy it as `PlatinumBridge-v1.2.jar` into Android Documents. Keep v1 and v1.1 untouched.
4. Perform Paper runtime acceptance on staging before any live MineKeep installation.

No MineKeep installation, plugin shutdown, live configuration change, data migration, merge or release is authorised by this consolidation work.

## Fresh-build failure follow-up (2026-11-10)

The first Termux build of the consolidated source exposed compile-time issues that were not covered by the source-only consolidation audit. The following corrections were committed directly to `feature/standalone-core`:

- Removed the two incomplete, unregistered Atlas implementation classes (`AtlasLandmarkListener` and `AtlasScanScheduler`). Atlas/Explorer remains deferred and is not enabled by this build.
- Replaced unsupported `Biome#getKeyOrThrow()` calls with the supported biome key API and removed enum-name use from water safety classification.
- Added the missing Adventure legacy serializer constant in mob profiles.
- Corrected typed Paper profile-ban lookups so temporary-ban rollback and unban use the supported API.
- Updated plugin inventory discovery to use `Plugin#getPluginMeta()` instead of deprecated plugin descriptions.
- Updated item display-name access and the staff inventory title to Adventure components.

These are source corrections only. A fresh Termux `clean build` is still required; do not treat v1.2 as build-verified or install it until that succeeds.

A subsequent Paper API compile check identified one remaining cold-biome lookup and an overly explicit generic type for Paper's `ProfileBanList`. Both were corrected: biome registry keys now use `Biome#getKey()`, and the profile-ban list uses the API's inferred `ProfileBanList` type. A fresh Termux build is still required.
