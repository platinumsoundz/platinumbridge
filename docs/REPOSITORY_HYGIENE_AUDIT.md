# Repository Hygiene Audit

**Audit date:** 2026-11-09  
**Branch:** `feature/standalone-core`  
**Scope:** tracked Git tree, generated/local files, server snapshot, binary library folder and build metadata  
**Disposition:** safe generated/local files removed; server/world data and third-party binaries retained pending owner review

## Executive summary

The repository contains the actual PlatinumBridge source and documentation, but also includes a historical server snapshot and a large collection of third-party plugin JARs. The current Gradle build does not declare dependencies on the JARs in `libs/`; the current core build declares Paper API and JUnit only.

A limited cleanup has been completed on the active feature branch. It removes generated/local state that can be recreated and adds ignore rules to prevent new local server snapshots or downloaded reference JARs from being added accidentally.

No world data, player data, server configuration, third-party binary or source file was deleted or moved.

## Repository inventory at audit time

GitHub reported the repository at approximately 276 MB. The recursive tracked tree contained 976 entries before cleanup.

| Area | Tracked files | Approx. bytes | Assessment |
|---|---:|---:|---|
| `server/` | 182 | 208,819,316 | Historical Paper server snapshot; includes three world folders and server runtime files |
| `libs/` | 54 | 118,856,643 | 52 third-party JARs plus other files; provenance/licences not yet verified |
| `build/` | 76 | 490,234 | Generated classes, stale JAR, reports and Gradle intermediates; removed from branch |
| `.gradle/` | 15 | 592,418 | Local Gradle cache/build metadata; removed from branch |
| `.idea/` | 15 | 22,688 | IDE project/run configuration; removed from branch |
| `src/` | 145 | 679,461 | Authoritative source and tests; retained |
| `docs/` | 46 | 536,373 | Project documentation; retained |

The byte totals are Git tree blob sizes, not a guarantee of the repository's compressed storage size. Removing files in a normal commit cleans the current working tree but does not rewrite historical Git objects, so it does not immediately reclaim all historical repository storage.

## Completed safe cleanup

Commit: `c04c9ede8e1f72bc2490138203c4928d502aae03`

Removed 106 tracked files from the active branch:

- 15 files under `.idea/`
- 15 files under `.gradle/`
- 76 files under `build/`

The removed build output included an old `build/libs/platinum-1.0-SNAPSHOT.jar`, compiled classes and generated reports. It is not a verified current PlatinumBridge artifact and must not be installed or treated as evidence of a successful current build.

The existing `.gitignore` already excluded Gradle caches, build output and IDE files; these rules do not remove already tracked files. The files have now been removed from the branch tree.

Commit: `08327827bad8070d09abcdcf07f093dc068bc6ba`

Added root ignore rules for `/server/` and `/libs/`. These rules prevent new local server snapshots and downloaded reference JARs from being added. Existing tracked files remain tracked and visible; the ignore rules do not delete or untrack them.

## Retained server snapshot — do not delete without a separate decision

The tracked `server/` folder contains:

- Paper server/runtime JARs and cached Mojang/Paper artifacts.
- Server libraries.
- `world/`, `world_nether/` and `world_the_end/` with region/entity data.
- Server and Paper configuration files, logs and a bStats configuration.

The three world folders contain region and entity data and may hold player-created structures or other world state. No `playerdata/`, `advancements/` or `stats/` paths were present in the tracked tree at audit time, but this does not prove that the worlds contain no user-created or otherwise valuable data.

A targeted review of `server/server.properties` and Paper proxy configuration found the RCON password and Velocity proxy secret fields empty at audit time. This was a narrow check, not a complete secret scan of every file or historical commit.

**Recommendation:** preserve the entire snapshot for now. If the Owner wants it out of this source repository, first create and verify a separate backup/archive, then agree a migration plan. Do not rewrite Git history as a routine cleanup.

## Retained binary libraries — provenance and licence review required

The tracked `libs/` folder contains 52 JAR files, approximately 119 MB. It includes multiple versions of some plugins (for example ViaVersion) and historical gameplay/integration plugins such as AuraSkills, EliteMobs, EssentialsX, WorldEdit, WorldGuard, Vault, PlaceholderAPI, ProtocolLib and others.

The current `build.gradle` declares Paper API as compile-only and JUnit for tests; it does not declare these `libs/` JARs as dependencies. They are therefore not established as dependencies of the current standalone JAR build.

The filenames suggest a mixture of historical references, old plugin snapshots and possible integration test materials. Filename inspection is not sufficient to establish origin, licence, redistribution rights or whether any file is still needed for research.

**Recommendation:** keep the binaries in place until each has an owner/purpose, exact version, source URL, licence and decision (retain as reference, replace with documentation, or archive elsewhere). Do not shade or bundle them into PlatinumBridge.

## Build metadata

- Gradle is the authoritative build path used by the current CI workflow and Gradle wrapper.
- `pom.xml` duplicates the current Paper API / JUnit dependency intent and Java 25 compiler target. It appears to be a parallel Maven build descriptor, but it has not yet been proven unused by every contributor or automation path.
- Keep `pom.xml` until a repository-wide reference check and Owner decision confirm whether it can be retired.
- The Gradle wrapper distribution is configured as Gradle 9.6.1.

## CI and release evidence

The runner diagnostic workflow failed before its first step:

- Run: [Runner allocation diagnostic](https://github.com/platinumsoundz/platinumbridge/actions/runs/42698398428)
- Job returned zero steps and no downloadable log blob.
- The Project Navigation Index workflow also failed before steps on the latest observed run: [Project navigation index](https://github.com/platinumsoundz/platinumbridge/actions/runs/42698753899).

This supports a hosted-runner allocation/orchestration problem. It does not establish a Gradle compile failure or a Python index-script failure.

No current JAR is build-verified. Do not use the removed historical JAR as a substitute.

## Remaining cleanup decisions

1. Decide whether the `server/` snapshot should remain in this repository or be archived separately after a verified backup.
2. Complete a per-JAR provenance/licence/usage audit for `libs/`.
3. Confirm whether `pom.xml` is intentionally retained or legacy-only.
4. Decide whether reclaiming Git history storage justifies a fresh repository or history rewrite. This is a separate, high-risk migration and is not recommended until all assets are backed up and the project is stable.
5. Once CI is reliable, add branch protection and required checks; branch protection remains disabled on the active branch at this audit.

## Safety boundary

This audit and cleanup were performed only on `feature/standalone-core`. No merge, release, live MineKeep server change, world edit, data migration, third-party plugin removal or production configuration change was performed.
