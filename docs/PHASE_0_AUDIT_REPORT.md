# PlatinumBridge Phase 0 Audit Report

**Status:** In progress — not an implementation approval  
**Working branch:** `docs/fresh-server-gradle-foundation`  
**Scope:** Read-only review of the existing project plus documentation and CI groundwork  
**Production status:** No MineKeep deployment, live-server change, plugin removal, data migration, or merge to `master` has been performed.

## Executive summary

The repository contains a substantial existing Paper plugin and supporting material, but it is not yet safe to begin broad refactoring or feature replacement. The most important blockers are an unverified build/runtime target, inconsistent build descriptors, an overly broad local-JAR compile classpath, likely source/package and lifecycle defects, and unclear provenance/licensing for bundled third-party artefacts.

A Gradle CI workflow has been added on this development branch. Its first observed run failed. GitHub returned the run as failed, but the job-log endpoint returned a 404 (BlobNotFound) and the step-summary endpoint returned no steps. **The failure cause is therefore unknown**; it must not be represented as a confirmed Java compilation error until usable logs or a reproducible local/cloud run establish that.

## 1. Repository and source inventory

Previously observed repository inventory:

- 783 tree entries.
- 59 Java source files.
- 68 entries under `src/`.
- No `src/test` test suite was present in the inspected baseline.
- Top-level build/project material includes Gradle wrapper and build files, `pom.xml`, `libs/`, `server/`, `.github/`, `.idea/`, `build/`, and `docs/`.

### Existing source responsibilities identified

- Main plugin bootstrap: `com.platinum.Platinum`.
- Bridge/adapters: `BridgeManager` and integration classes, including AuraSkills and PlaceholderAPI-related integrations.
- Gameplay mechanics: `MechanicsManager` and handlers for movement/combat actions.
- Rewards: `RewardsManager` and reward-provider contract.
- Events: `EventsRegister`, menu and reward listeners.
- Data cache: static in-memory maps in `DataCache`.

This is a responsibility-level inventory, not yet a complete class-by-class feature-parity map. Each source class still needs to be mapped to its commands, permissions, events, configuration keys, external API usage and user-visible behaviour.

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

The new Gradle Paper build workflow ran and failed (observed run 7, run ID `42607120175`). The workflow job was returned as failed, but GitHub's log download returned 404/BlobNotFound and its step list was empty. The exact failure point is **not established**.

The CI workflow currently tests Java 21 and runs:

```bash
./gradlew --no-daemon clean test build
```

Java 21 is only the current configured baseline. It is not yet an approved compatibility target. A previous MineKeep log mentioned Paper 26.1.2 and Java 25; that historical clue must be checked against the actual intended host/runtime before choosing a release matrix.

### Required next evidence

1. Obtain a readable CI log or reproduce the workflow on a fresh commit.
2. Capture the exact Gradle wrapper, dependency resolution, compile, test and packaging outcomes.
3. Confirm the intended MineKeep Paper version and Java runtime.
4. Decide whether Maven has a genuine secondary use. Keep the POM untouched until its consumers and dependency parity are understood.
5. Do not claim a working JAR until the workflow produces and validates one.

## 3. Source-level risks to verify and repair

The prior source inspection identified the following likely defects. They are risk findings, not yet individually reproduced by a passing/failing test:

| Area | Finding | Risk / required verification |
|---|---|---|
| Bootstrap imports | `Platinum.java` imports package paths that do not appear to match the actual `EventsRegister` and `BridgeCommand` source packages. | Possible compile failure; verify package declarations and imports together. |
| Bootstrap order | `BridgeManager` is initialised before `RewardsManager`, while `AuraSkillsBridge.init()` registers itself through `getRewardsManager()`. | Possible null access swallowed by adapter error handling; initialise dependencies in a deterministic order. |
| Mechanics lifecycle | Bootstrap creates a `MechanicsManager`, while event registration constructs another instance. | Duplicate listeners/handlers or split state; one owned instance and explicit lifecycle required. |
| Command registration | Calls to `getCommand(...)` may return null if plugin metadata and command names diverge. | Startup exception or missing commands; validate all declared commands before registration. |
| Enable failure | Broad exception handling may leave partially initialised services/listeners active. | Require reverse-order rollback and clear disabled state. |
| Bridge lifecycle | Adapter initialisation may partially register resources before failure; shutdown/reload does not clearly guarantee complete cleanup. | Registration leaks, duplicate expansions/listeners on reload; add lifecycle ownership and tests. |
| Rewards | Reward calculation appears to mutate context and call providers without a persistent idempotency ledger. | Duplicate rewards on retries/restarts; define transaction IDs, eligibility and persistence before expanding. |
| Data cache | Static maps appear in-memory only, without persistence or eviction. | Lost data on restart and memory growth; establish ownership and persistence boundaries. |
| Mechanics | Step counter access may be nullable and shutdown appears empty. | Null failures and leaked tasks/listeners; verify all handlers and cleanup paths. |

No source code has been changed as part of this report.

## 4. Dependencies, JARs and licensing

- `libs/` contains 54 entries, including third-party plugin JARs, multiple ViaVersion variants, existing Platinum artefacts and configuration material.
- A JAR being present in the repository does not prove it is installed on the live server, required by source code, or licensed for redistribution.
- The broad Gradle `fileTree` makes all local JARs compile-visible, masking which APIs are actually needed.
- The Maven descriptor lists a different collection of dependencies and repositories, so it is not a reliable second build path today.

### Required dependency register fields

For every local or external dependency, record: exact filename/artifact, version, upstream source, checksum, licence, redistribution/shading conditions, compile-time use, runtime presence requirement, adapter owner, and replacement/migration status.

**Do not bundle, shade, copy or redistribute an artefact whose origin and licence are not verified.** Do not delete or reorganise `libs/` as part of this audit.

## 5. Plugin descriptor and configuration

The inspected `plugin.yml` identifies the plugin as `Platinum`, main class `com.platinum.Platinum`, API version `1.20`, and declares commands including `platinum`, `menu`, `bridgereload` and `open_sellgui`. It declares AuraSkills and PlaceholderAPI as hard dependencies and several other plugins as soft dependencies.

Required checks:

- Compare every descriptor dependency with actual source/API usage and intended optionality.
- Confirm command and permission declarations match registrations and code checks.
- Audit all config keys against code reads/writes and reload behaviour.
- Resolve the intended plugin identity and output JAR naming without breaking existing installation/data expectations.
- Review malformed-looking placeholder text and duplicate comments in `config.yml` only after mapping current behaviour.

## 6. Tracked server data and repository hygiene

The inspected baseline includes a tracked `server/` directory with hundreds of entries, including a Paper server JAR, runtime files, plugin folders, logs, worlds/regions/entities and cache. This creates repository size, privacy, backup, licensing and accidental-production-data risks.

No server files have been changed. Before any cleanup, inventory the exact tracked paths, identify whether any are required project fixtures, inspect for secrets and personal/player data, and propose a reversible archival/removal plan for Owner approval. Do not copy production worlds or player data into a test server.

## 7. UI/HUD and integration audit still outstanding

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

For each channel, identify current owner(s), contributing plugins, current config, collision behaviour, migration priority, and rollback method. Do not disable existing plugins to test this.

## 8. Phase 0 completion checklist

- [x] Initial repository/build inventory captured.
- [x] Existing build descriptors compared at a high level.
- [x] Initial source lifecycle and package risks recorded.
- [x] Tracked server folder and local JAR inventory risk recorded.
- [x] Gradle CI workflow added on development branch.
- [x] First CI failure observed and recorded without guessing its cause.
- [ ] Obtain readable CI failure details and reproduce baseline.
- [ ] Complete class-by-class source/command/permission/config inventory.
- [ ] Complete dependency provenance/licence register.
- [ ] Complete config and player-data ownership/migration map.
- [ ] Complete installed-plugin and integration feature-parity matrix.
- [ ] Complete HUD/UI channel ownership matrix.
- [ ] Confirm intended Paper/Java target with evidence.
- [ ] Publish final Phase 0 architecture report and proposed first implementation batch.

## 9. Recommended next sequence

1. Make CI failure diagnostics reliable and rerun the baseline without changing application source.
2. Complete the dependency and source usage inventory; replace broad local-JAR assumptions only in a separately reviewed implementation batch.
3. Finish integration and HUD ownership matrices.
4. Present the completed Phase 0 report, exact blockers, and a small Batch 1 proposal to the Owner.
5. Begin code changes only after explicit approval.

## 10. Safety and approval gates

This report does not authorise merging any branch, changing `master`, changing the live MineKeep server, deploying a JAR, removing third-party plugins, deleting tracked server content, changing player data, or redistributing third-party artefacts. Those remain separate approval decisions.
