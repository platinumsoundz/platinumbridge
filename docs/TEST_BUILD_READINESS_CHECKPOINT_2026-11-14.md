# PlatinumBridge Test Build Readiness Checkpoint

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Saved and prepared; test build not yet verified.  
**Current scope:** Private survival-RPG test candidate only.

## Owner direction

- Prioritise survival and RPG gameplay.
- Minigame and dungeon expansion is on hold; retain existing source and roadmap records.
- The V1 sidebar displays visual thirst and stamina bars only for those custom survival resources. Minecraft's native HUD owns health and hunger.
- Prepare a private test candidate. Do not merge to `master`, publish a release, install to MineKeep, or change any live server without separate approval.

## Latest source checkpoint

The branch contains the visual thirst/stamina HUD source update, focused unit tests, native-health configuration change, survival-RPG priority plan, updated HUD specification and refreshed generated project indexes.

Latest known source changes in this checkpoint:
- `HudModule.java`: ten-segment thirst/stamina bar rendering, clamped values, healthy/warning/critical colours, critical warning marker, and removal of duplicate sidebar health rows.
- `config.yml`: custom below-name health objective disabled by default.
- `HudModuleTest.java`: tests authored for bar segment calculation, clamping, critical warning and colour thresholds.
- `docs/SURVIVAL_RPG_PLAYABLE_PRIORITY_2026-11-14.md`: survival-RPG playtest scope and minigame/dungeon pause.
- `docs/UNIFIED_HUD_AND_NAMEPLATE_SPEC.md`: updated visual HUD and native health/hunger direction.
- `docs/generated/PROJECT_INDEX.md` and `PROJECT_INDEX.json`: refreshed from the current branch inventory.

These are source and documentation changes only. The tests have not been executed and gameplay has not been verified.

## Build system findings

1. **Gradle is the intended authoritative build path.** The repository wrapper is Gradle 9.6.1; `build.gradle` targets Java 25 and Paper API `26.1.2.build.74-stable`.
2. **Gradle archive name:** `platinum-core-v1-0.1.0-test.jar`. The dedicated Gradle CI workflow expects this name and checks for `plugin.yml` and `com/platinum/Platinum.class`.
3. **Maven is a competing secondary path.** `pom.xml` declares the same broad Paper/Java target but is a separate descriptor; its workflow emits `PlatinumBridge-0.1.0-test.jar`. Keep Maven secondary until its dependency and packaging parity are proven. Do not delete the POM without owner approval.
4. **Weekly workflow packaging check was inconsistent and is now corrected in source.** It now searches for `platinum-core-v1-*.jar`, matching the Gradle archive name. The workflow has not yet completed successfully after this correction.
5. **Maven workflow is now manual-only.** It is retained for an explicitly requested secondary comparison, but no longer generates a second JAR on every push. Gradle remains the candidate build path.
6. **Plugin identity needs a deliberate decision before installation.** `plugin.yml` declares `name: platinum-core`; older operational notes refer to a `Platinum` data folder, and the planned distributable name has historically been `PlatinumBridge.jar`. Do not casually rename plugin identity or migrate an existing data folder. Confirm intended folder/identity and test upgrade behaviour in a disposable server.
7. The current source descriptors declare Java 25 / Paper API 26.1.2, but actual host compatibility is not proven by those declarations.

## CI evidence and limitation

Recent GitHub Actions runs on this branch report failures for the project-index workflow and Maven build. A recent Gradle build run also reported failure on an earlier source commit. The connector returned job summaries with `steps: null`; fetching the job logs returned a missing-log response. Therefore the exact failure stage and compiler/test error are not established from the available evidence.

The project-index Markdown and JSON files have been regenerated and independently compared against the current repository generator output; both files match byte-for-byte. The latest index workflow still reported failure with no usable job-step/log evidence, so the failure appears not to be a stale committed index; its actual cause remains unknown.

## Test-build preparation sequence

### Gate 1 — pipeline consistency
- Keep Gradle as the single candidate build path.
- Correct the weekly JAR filename glob to match Gradle's archive name.
- Decide whether the Maven workflow should be disabled/removed from active CI or retained as an explicitly secondary compatibility check; do not silently maintain two release artifacts.
- Confirm the plugin identity and expected data-folder name without changing them yet.
- Ensure the project-index generator check passes on the current branch.

### Gate 2 — build and unit verification
Run only on `feature/standalone-core`:
```bash
./gradlew --no-daemon --stacktrace clean test build
```
Then verify the JAR contains:
- `plugin.yml`
- `com/platinum/Platinum.class`

Record the exact commit SHA, Java version, Gradle version, Paper API target, test totals, JAR filename, size and SHA-256. A failed baseline must be recorded honestly; do not skip or weaken tests to force a green build.

### Gate 3 — isolated Paper acceptance
Only after Gate 2 passes, prepare a disposable Paper test server with separate worlds, configs and plugin data. Test first boot, reload/restart, player profile save/load, survival values, visual HUD, progression, menu access, core commands, and safe shutdown. Test the HUD on Java and Bedrock clients where available. Do not use production player data or connect production services.

### Gate 4 — owner review
Provide the candidate JAR and test report for review. Installing it on MineKeep, merging to `master`, creating a release, or making live changes requires separate explicit approval.

## Current blockers

- CI failure stage not yet diagnosed because job steps/logs are unavailable.
- Weekly Gradle artifact filename check has been corrected in source but awaits a successful workflow run.
- Maven comparison workflow is now manual-only; its earlier automatic failures remain unexplained.
- Plugin/data-folder identity needs confirmation before installation.
- No successful clean build, passing test suite, Paper runtime test or Bedrock HUD check is recorded for this checkpoint.
- No Termalin-managed build host is currently connected; do not assume a remote shell is available.

## Safety boundary

This checkpoint is preparation only. No build was executed, no JAR was produced, no server was changed, and no merge/release/deployment was performed.
