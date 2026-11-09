# PlatinumBridge Phase 0 Audit Report

**Status:** In progress — not an implementation approval  
**Working branch:** `docs/fresh-server-gradle-foundation`  
**Scope:** Read-only source/build/dependency review plus documentation and CI groundwork  
**Production status:** No MineKeep deployment, live-server change, plugin removal, data migration, or merge to `master` has been performed.

## Executive summary

The existing Paper plugin has a real starting foundation: a plugin bootstrap, managers, movement/combat handlers, menu, placeholder expansions, reward interfaces and a set of third-party integration adapters. It is not yet a reliable modular platform. Several adapters are placeholders or only partially integrated, initialisation order prevents some reward providers from registering, duplicate mechanics managers are created, and multiple gameplay paths have incomplete persistence or safety handling.

The Gradle build target remains unverified. The existing Maven descriptor is incomplete and inconsistent with Gradle. The broad local-JAR compile classpath obscures actual dependencies, and the 53 tracked files under `libs/` have not had their origin/licence/runtime status verified.

A Gradle CI workflow has been added on this development branch. The observed workflow runs failed. The GitHub job-log endpoint returned 404 (BlobNotFound), the step list was empty, and no build artifact was available. **The cause remains unknown**; it must not be represented as a confirmed Java compilation error.

## 1. Repository and source inventory

The reviewed default-branch source baseline contains:
- 43 Java files under `src/main/java/`.
- 53 tracked files under `libs/`.
- A tracked `build/` directory containing 76 entries, including compiled class files.
- A tracked `server/` directory with runtime/server material.
- Gradle wrapper/build files, `pom.xml`, `.github/`, `.idea/`, and `src/main/resources/`.
- No `src/test/` source tree in the inspected baseline.

The committed `build/classes/java/main/` tree contains compiled class files for the plugin packages. This proves that compiled outputs were committed at some point; it does **not** prove that the current source revision builds cleanly or that those class files match the current source. Build outputs should be treated as generated artefacts during the repository-hygiene review, not as proof of a reproducible build.

The complete initial Java source/dependency list and per-file local-JAR inventory are recorded in [Dependency and Source Register](DEPENDENCY_AND_SOURCE_REGISTER.md). The source-level adapter capability, API usage and lifecycle assessment is now recorded in [Integration Capability Matrix](INTEGRATION_CAPABILITY_MATRIX.md). Existing mechanics and their proposed native module destinations are mapped in [Gameplay Feature and Module Map](GAMEPLAY_FEATURE_AND_MODULE_MAP.md).

## 2. Build and runtime baseline

### Observed configuration

- Gradle wrapper: 9.6.1.
- Gradle declares Paper API `1.20.1-R0.1-SNAPSHOT`.
- Gradle configures Java toolchain and compiler release 21.
- Gradle includes every JAR in `libs/*.jar` as `compileOnly`.
- The existing `pom.xml` is a dependency/repository fragment rather than a complete Maven project descriptor. It has no outer `<project>` document, coordinates or complete build configuration.
- The POM dependency set does not match the Gradle dependency model.
- `gradle.properties` contains Forge-era properties/identifiers that need to be classified as obsolete, still-used, or harmless legacy data.
- `src/main/resources/META-INF/mods.toml` is Forge metadata and is not normal Paper plugin metadata. Preserve it until its provenance and any intended use are understood.

### CI observation

The new Gradle Paper build workflow has failed repeatedly on PR-triggered runs. The latest inspected Gradle run was `42609111677` for commit `b035ad6949ca17de1d53d9c14d85b9efeedaa5cd`. GitHub reports the job as failed, but the job has no readable step list and the job-log download again returned 404/BlobNotFound. The failure point is **not established**. The preceding Gradle run `42609101072` for commit `a921e4c8ea51a33bde4b21fe2791c1628a3104e2` failed in the same way.

The diagnostic workflow now records Java and Gradle versions and runs:

```bash
./gradlew --no-daemon --stacktrace --info clean test build
```

It also attempts to upload `build-ci.log`, JARs and test reports even on failure. The next useful evidence must come from a run where those artifacts/logs are actually available, or from a reproducible isolated build.

Java 21 is only the current configured baseline. It is not yet an approved compatibility target. A previous MineKeep log mentioned Paper 26.1.2 and Java 25; that historical clue must be checked against the actual intended host/runtime before choosing a release matrix.

### Important correction to the earlier draft audit

The Java package declarations and import statements are consistent with one another. Some files are stored in directories whose names do not mirror their declared package (for example `EventsRegister.java` is under `event/` but declares `com.platinum.events`; `BridgeCommand.java` is under `commands/` but declares `com.platinum.command`). Java compilation follows the declared package, not the source folder name alone. These are organisation inconsistencies, **not evidence by themselves of a compile error**. The initial warning that these imports were likely broken has been withdrawn.

### Required next evidence

1. Obtain readable CI diagnostics or reproduce the baseline in a disposable environment.
2. Capture dependency resolution, compile, test and packaging outcomes.
3. Confirm the intended MineKeep Paper version and Java runtime.
4. Decide whether Maven has a genuine secondary use. Keep the POM untouched until its consumers and dependency parity are understood.
5. Do not claim a working JAR until the workflow produces and validates one.

## 3. Confirmed source-level findings from inspected code

These are direct observations from the source, not unverified assumptions:

| Area | Finding | Impact |
|---|---|---|
| Bootstrap order | `Platinum.onEnable()` calls `BridgeManager.init()` before constructing `RewardsManager`. Several adapters call `plugin.getRewardsManager().registerProvider(this)` during init. | Those provider registrations can throw a null-pointer exception. BridgeManager catches the exception, but listeners registered earlier in the adapter init may remain active while the adapter is not added to the active list. |
| Mechanics lifecycle | Bootstrap creates/initialises a MechanicsManager; `EventsRegister.registerAll()` constructs and initialises another. | Duplicate mechanic listeners and separate handler state; placeholder expansion receives only the bootstrap instance. |
| Economy service lookup | `EconomyShopGUIBridge.init()` dereferences Vault's Economy service registration without checking whether the registration exists. | Can fail during plugin startup when Vault/economy is absent or not registered. |
| Adapter lifecycle | `BridgeManager` adds an adapter to `activeBridges` only after `init()` returns. | If init partially registers listeners then throws, shutdown cannot call that adapter's disable method. |
| Incomplete adapters | `DecentHologramsBridge` and `VaultBridge` source files exist but are not constructed by BridgeManager. DecentHologramsBridge also does not implement ServerBridge. | Their functionality is not active through the inspected bootstrap. |
| Reward triggers | RewardListener dispatches `SKILL_LEVEL_UP`. Several providers only accept other trigger names, including maritime, survival and skill-tree milestones; no corresponding dispatch was found in inspected source. | Those provider reward paths appear unreachable through current event wiring. |
| Reward persistence | RewardsManager calculates a value and calls providers directly; there is no persistent ledger, transaction ID or idempotency guard. | Duplicate/lost rewards can occur under retries, repeated events or restart/recovery scenarios. |
| Command wiring | plugin.yml declares `/platinum`, `/menu`, `/bridgereload` and `/open_sellgui`. Bootstrap binds executors only for bridgereload and open_sellgui. | The first two declared commands have no executor in the inspected bootstrap. |
| Menu item | PlatinumMenu places a Nether Star into inventory slot 8 on join/respawn. | It can replace an existing player item. The click action runs `shop_menu`, while BridgeCommand runs `sellgui all`; these paths need a single intended behaviour. |
| Placeholder handler | StepPlaceholderExpansion is registered using the StepCounterHandler reference. MechanicsManager only creates that handler if the config flag is enabled. | If disabled, the expansion can hold a null handler and fail when the steps placeholder is requested. |
| Data lifecycle | DataCache uses static in-memory UUID maps. StepCounterHandler and mechanic cooldown maps are also in-memory. | Data resets on restart; entries are not consistently evicted on player quit; no persistent profile boundary exists. |
| Mechanics arbitration | AirDashHandler, FloorSlideHandler and CombatRollHandler all listen to PlayerToggleSneakEvent and may apply velocity changes for overlapping states. | Movement effects can conflict; a shared action/state arbitration layer and tests are needed. |
| Plugin identifier | CelestCombat bridge checks `CelestCombatPro`; plugin.yml lists `CelestCombat-Pro`. | Presence check may never match the actual plugin name; verify embedded plugin metadata and live server evidence before changing. |
| Optional API model | plugin.yml declares AuraSkills and PlaceholderAPI as hard dependencies, while some bridge code checks for them conditionally. | Current metadata prevents a genuinely optional startup model; direct API references also need safe classloading boundaries before optionalising. |

No application source code has been changed as part of this audit.

## 4. Dependencies, JARs and licensing

- The exact tree contains 53 tracked files under `libs/`.
- The inventory includes third-party plugin JARs, multiple ViaVersion variants, existing Platinum JARs and a YAML file.
- Git blob SHAs and byte sizes have been recorded in [Dependency and Source Register](DEPENDENCY_AND_SOURCE_REGISTER.md). A Git blob SHA is not a substitute for a binary SHA-256 checksum or licence attestation.
- A JAR being present in the repository does not prove it is installed on the live server, required by source code, or licensed for redistribution.
- The broad Gradle `fileTree` makes all local JARs compile-visible, masking which APIs are actually needed.
- The Maven descriptor lists a different collection of dependencies and versions, so it is not a reliable second build path today.

For each local/external dependency, the remaining register fields are: upstream source, verified version, licence, redistribution/shading conditions, compile-time use, runtime presence requirement, adapter owner, and replacement/migration status.

**Do not bundle, shade, copy or redistribute an artefact whose origin and licence are not verified.** Do not delete or reorganise `libs/` as part of this audit.

## 5. Plugin descriptor and configuration

The inspected `plugin.yml` identifies the plugin as `Platinum`, main class `com.platinum.Platinum`, API version `1.20`, and declares commands including `platinum`, `menu`, `bridgereload` and `open_sellgui`. It declares AuraSkills and PlaceholderAPI as hard dependencies and several other plugins as soft dependencies.

The existing config includes scoreboard, nametag, bossbar and mechanics settings. Some of the UI sections are configuration-only in the inspected code; no corresponding central HUD coordinator or renderer is present in the inspected Java source. Some mechanics settings are read with code defaults even though they are absent from config.yml (crossbow-gun and step-counter); the config/handler default relationship needs to be documented and normalised.

Required checks:

- Compare every descriptor dependency with actual source/API usage and intended optionality.
- Confirm command and permission declarations match registrations and code checks.
- Audit all config keys against code reads/writes and reload behaviour.
- Resolve the intended plugin identity and output JAR naming without breaking existing installation/data expectations.
- Identify configuration keys that are unused, only partially implemented or misleadingly named.
- Do not delete or rewrite config values until existing behaviour and compatibility are mapped.

## 6. Tracked server data and repository hygiene

The inspected baseline contains **182 tracked files totalling 208,819,316 bytes** (about 199 MiB) under `server/`: 117 JARs (including Paper/runtime libraries), 25 `.mca` world/entity/POI region files, 10 `.dat` files and 3 `.dat_old` files. It includes `world/`, `world_nether/` and `world_the_end/`, server configuration, logs and player/server metadata. Only `server/plugins/bStats/config.yml` is tracked under `server/plugins/`; there are no plugin JARs in that folder. This directory therefore does not establish the live MineKeep plugin inventory. See [Tracked Server Tree Audit](SERVER_TREE_AUDIT.md). The checked-in `server/logs/latest.log` shows a brief Paper git-Paper-196 / Minecraft 1.20.1 startup and shutdown, with no third-party plugin startup lines. That is the local repository snapshot, not current MineKeep production evidence; the historical MineKeep log previously discussed reported a different Paper/Java generation.

This creates repository size, privacy, backup, licensing and accidental-production-data risks. World files, usercache, ops/whitelist metadata, logs and console history may contain sensitive operational or player information. No server files have been changed. Before any cleanup, inspect exact contents for secrets and personal/player data, identify whether any files are required project fixtures, and propose a reversible archival/removal plan for Owner approval. Do not copy production worlds or player data into a test server.

## 7. UI/HUD and integration audit still outstanding

The initial source-level player-data and UI/HUD ownership maps are now recorded in [Player Data and UI Audit](PLAYER_DATA_AND_UI_AUDIT.md). The adapter/API and lifecycle map is recorded in [Integration Capability Matrix](INTEGRATION_CAPABILITY_MATRIX.md). The remaining work in this section is live-server/plugin parity and validation of the proposed channel owners; the source-level map does not prove what is installed on MineKeep.

The planned coordinator must be the single owner of managed display channels, rather than allowing modules and third-party plugins to overwrite one another. The full matrix still needs evidence for:

- Sidebar/scoreboard.
- Action bar.
- Boss bar.
- Titles/subtitles.
- Tab list and nametags.
- Chat formatting and notifications.
- Holograms/world displays.
- Menus and inventory screens.
- Java/Bedrock output differences.

The existing config describes scoreboard, nametag and bossbar output, but the inspected Java source does not yet implement a shared renderer/coordinator for these channels. Several external plugins in `libs/` could also own UI output, but their actual live installation status remains unverified.

For each channel, identify current owner(s), contributing plugins, current config, collision behaviour, migration priority, and rollback method. Do not disable existing plugins to test this.

## 8. Phase 0 completion checklist

- [x] Initial repository/build inventory captured.
- [x] Existing build descriptors compared at a high level.
- [x] Java source file inventory and principal responsibilities mapped.
- [x] Initial integration implementation matrix recorded, including partial/placeholder adapters.
- [x] Config key to current handler map recorded.
- [x] Command declaration, executor and permission map recorded.
- [x] Confirmed bootstrap, reward, command, data and mechanics risks recorded.
- [x] Local JAR filenames, byte sizes and Git blob SHAs inventoried.
- [x] Tracked server tree size, world/runtime composition and checked-in log version recorded.
- [x] Bootstrap/lifecycle target diagram recorded.
- [x] Gradle CI workflow added and duplicate push/PR runs reduced on development branch.
- [ ] Obtain usable CI failure details and reproduce baseline.
- [ ] Verify local JAR upstream provenance, binary checksums, licences and redistribution conditions.
- [x] Complete initial source-level player-data ownership and migration/rollback map (persistence authority and live parity remain open; see [Player Data and UI Audit](PLAYER_DATA_AND_UI_AUDIT.md)).
- [ ] Verify actual installed-plugin inventory and complete feature-parity matrix from current MineKeep evidence.
- [x] Complete initial source-level HUD/UI channel ownership matrix (live plugin ownership and feature parity remain open; see [Player Data and UI Audit](PLAYER_DATA_AND_UI_AUDIT.md)).
- [ ] Confirm intended Paper/Java target with current MineKeep evidence.
- [ ] Publish final Phase 0 architecture report and proposed first implementation batch.

## 9. Recommended next sequence

1. Obtain a usable CI log or run the build in an isolated workspace; diagnose without changing application source.
2. Verify dependency provenance/licences and identify the minimal explicit compile-time dependency set.
3. Complete command/permission/config/player-data inventory and verify plugin identifiers.
4. Complete installed-plugin feature parity and HUD/UI ownership matrices.
5. Present the final Phase 0 report, exact blockers, and a small Batch 1 proposal to the Owner.
6. Begin code changes only after explicit approval.

## 10. Safety and approval gates

This report does not authorise merging any branch, changing `master`, changing the live MineKeep server, deploying a JAR, removing third-party plugins, deleting tracked server content, changing player data, or redistributing third-party artefacts. Those remain separate approval decisions.
