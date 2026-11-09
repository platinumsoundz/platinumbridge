# Build and Fresh Server Environment Plan

**Status:** preparation in progress; no production changes authorised.  
**Active implementation branch:** `feature/standalone-core` (this document retains historical planning notes; no live deployment is authorised)

## 1. Decisions

- PlatinumBridge remains a Minecraft **Paper plugin**, delivered as one `PlatinumBridge.jar`.
- Use **Gradle as the intended authoritative build system**. The repository already has `build.gradle`, `settings.gradle`, `gradle.properties`, and a Gradle wrapper configured for Gradle 9.6.1.
- Treat `pom.xml` as a legacy/secondary descriptor until the dependency audit is complete. Do not maintain two competing release paths. Do not delete the POM until its dependencies and any external use have been checked and the Owner approves its removal.
- Keep the original plugin source and existing features available during the rebuild. Refactoring is incremental; no wholesale replacement or feature deletion.
- Build and test in GitHub/cloud workflows where practical. The Owner does not need to clone the repository onto a local PC.

## 2. What is known — and what is not

The current Gradle file declares Paper API `26.1.2.build.74` and Java toolchain/release 25. The wrapper points to Gradle 9.6.1. Confirm the full current dependency list directly in `build.gradle` before release.

This is a repository configuration, **not a verified compatibility statement**. The correct Paper/Minecraft and Java target must be chosen after:
1. inspecting the actual APIs used by the source;
2. identifying the runtime version supported by the intended fresh host;
3. checking each integration API against its actual version and licence;
4. obtaining a clean build and test result.

The supplied historical MineKeep log mentioned Paper 26.1.2 and Java 25. That is a clue to verify, not a confirmed target for the new server.

The existing Maven descriptor declares a different dependency set from Gradle. Neither descriptor has yet been proven to produce a reproducible, working release artifact. Gradle is the preferred path because it is already the wrapper-backed project build; Maven is not required merely because a POM exists.

## 3. Gradle build standard to establish

The intended release pipeline should:

1. Check out the selected commit.
2. Set up the verified Java toolchain.
3. Run the Gradle wrapper (not a machine-installed Gradle version).
4. Validate plugin metadata and configuration resources.
5. Compile the plugin.
6. Run unit tests and static checks.
7. Run integration/compatibility tests where the test harness supports them.
8. Produce one versioned plugin JAR.
9. Publish the JAR and test reports as workflow artifacts, not to the live server.
10. Record commit SHA, Java version, Gradle version, Paper API target, artifact checksum and test outcome.

The first CI implementation should expose existing compilation problems rather than hiding or bypassing them. A failed baseline is useful evidence and must not be described as a successful release.

## 4. Dependency policy

- Paper API is a compile-time dependency and is supplied by the server at runtime.
- Optional plugin APIs must not become accidental hard runtime requirements.
- Each integration must declare whether it is core-required, optional, or a temporary migration adapter.
- Do not bundle third-party plugin JARs into PlatinumBridge merely because they are present in `libs/`.
- Do not copy, redistribute or shade an artefact until its source, version, licence and redistribution conditions are verified.
- Replace the broad `fileTree(dir: 'libs', include: ['*.jar'])` dependency with explicit, documented dependencies once the source/API and licence audit identifies what is genuinely needed.
- Keep runtime plugin installation separate from compile-time API dependencies.

## 5. Fresh Paper server — later integration environment

A fresh server is preferred over cloning the existing MineKeep server. It should be created only when the first integrated build is meaningful enough to test. No existing MineKeep worlds, player data, configs or plugins need to be copied wholesale.

Proposed environment:

- A separate Paper server instance with its own directory, port, server identity and test worlds.
- A verified Java runtime and matching Paper build.
- PlatinumBridge installed as the only new platform under test.
- Only explicitly required supporting plugins, added one at a time for compatibility testing.
- Fresh disposable test accounts/data; never production player data.
- Separate configuration, logs, backups and plugin data.
- No connection to production economy, databases, credentials or external services unless separately approved and safely isolated.

The test server should be reproducible from a short setup guide. Its purpose is integration testing, gameplay verification, restart/recovery tests, compatibility checks and rollback rehearsal. It is not a second live server.

## 6. Proposed delivery gates

| Gate | Work | Exit evidence |
|---|---|---|
| A | Complete Phase 0 source/build/dependency audit | Build/runtime report and dependency register |
| B | Owner reviews target runtime and build plan | Explicit approval of the chosen Java/Paper matrix |
| C | Establish Gradle CI on a development branch | Workflow runs and reports the actual baseline result |
| D | Repair foundation and add tests in approved batches | Reproducible passing build and test evidence |
| E | Prepare fresh Paper test server | Setup checklist, isolation and backup/restore check |
| F | Install the candidate JAR on the test server | Integration test report and release candidate |
| G | Production consideration | Separate explicit Owner approval; no automatic deployment |

## 7. Safety boundaries

This plan does not authorise:
- changing or deploying to the existing MineKeep server;
- copying production worlds or player data into the test environment;
- deleting `pom.xml`, `libs/`, `server/` or any existing source;
- removing or disabling any existing plugin;
- merging this branch into `master` or the planning branch;
- publishing or redistributing third-party JARs.

All implementation changes remain on a development branch until reviewed. Production migration is a separate, explicitly approved stage.


## 8. Updated first-test platform decision — 2026-11-09

The first test platform is **Paper**, not Purpur. This is a sequencing decision: the source and CI are currently configured for Paper API `26.1.2.build.74` / Java 25, so stabilising that declared target is the shortest path to a reproducible test artifact. The configured version is not yet confirmed as the exact MineKeep runtime.

Purpur is Paper-derived and may be evaluated later against the same test suite. It is not required for Bedrock cross-play and does not replace the proxy-managed Geyser/Floodgate route. Do not switch MineKeep's software as part of this first test.

The primary device test is Minecraft Bedrock on the Samsung Galaxy S23+. Follow [S23 Bedrock Test Plan](S23_BEDROCK_TEST_PLAN.md) and [Private Test Server Checklist](PRIVATE_TEST_SERVER_CHECKLIST.md). First validate the server-authoritative systems using vanilla-compatible representations; custom Bedrock resource packs/mappings are a separate integration gate.

The previous sections describing Paper 1.20.1 / Java 21 and the old Gradle dependency assumptions are historical planning context and are superseded by the current `build.gradle` for the active branch. Actual MineKeep runtime compatibility remains unverified and must be checked before JAR installation.
