# Repository Hygiene Audit

**Audit date:** 2026-11-09  
**Branch:** `feature/standalone-core`  
**Disposition:** safe generated/local files removed; retained data and binaries catalogued without destructive changes

## Executive summary

The active branch contains PlatinumBridge source/documentation, a historical server snapshot and reference plugin JARs. Current Gradle metadata declares Paper API and JUnit only; it does not declare the `libs/` JARs as dependencies.

No world data, server configuration, third-party binary or source file was deleted or moved.

## Current tracked inventory

The recursive Git tree inspected on the active branch contained 834 entries at the time of inspection.

| Area | Current tracked files | Assessment |
|---|---:|---|
| `server/` | 182 | Historical Paper server snapshot; three world folders and runtime files |
| `libs/` | 54 | 52 JARs plus two non-JAR files; provenance/licences/runtime use unverified |
| `src/` Java | 146 | 115 main Java files and 31 test Java files |
| `docs/` Markdown | 48 | Project documentation, including generated index |
| `.github/workflows/` | 4 | Gradle build, project index, weekly verification and diagnostic workflows |

These are path counts, not compressed-storage measurements. GitHub reported the repository at approximately 276 MB. The earlier pre-cleanup inventory contained 976 entries; subsequent commits added documentation/workflow files, so current count is not a simple subtraction.

## Completed safe cleanup

Commit `c04c9ede8e1f72bc2490138203c4928d502aae03` removed 106 tracked generated/local files:
- 15 files under `.idea/`
- 15 files under `.gradle/`
- 76 files under `build/`

The removed build output included an old `platinum-1.0-SNAPSHOT.jar`, compiled classes and reports. It is not a verified current artifact and must not be installed.

Commit `08327827bad8070d09abcdcf07f093dc068bc6ba` added ignore rules for `/server/` and `/libs/`. Existing tracked files remain tracked.

## Preserved server snapshot

The tracked `server/` folder contains Paper runtime files, cached artifacts, server configuration and `world/`, `world_nether/` and `world_the_end/` with region/entity data. No `playerdata/`, `advancements/` or `stats/` paths appeared in the earlier tree inspection; this does not prove the worlds contain no valuable player-created content.

**Disposition:** preserve it. Before removing it from source control, create and verify a separate backup/archive and agree a migration plan. Do not rewrite Git history as routine cleanup.

## Reference binaries under libs/

The current directory contains 54 files: 52 JARs, `README.md` and `platinum_main.yml`. It includes historical plugin versions and older Platinum builds.

The active `build.gradle` declares Paper API `26.1.2.build.74` as `compileOnly`, Paper API for tests, JUnit Jupiter 5.11.4 for tests, and Java 25. It does not include a `fileTree(libs)` dependency and does not package these JARs.

Their presence in Git does not establish that they are required by PlatinumBridge, installed on MineKeep, or legally redistributable. The filename inventory is in `docs/DEPENDENCY_AND_SOURCE_REGISTER.md`. Upstream URLs, embedded versions, licences, checksums and live-server use remain unverified. No local `LICENSE`, `LICENCE`, `NOTICE`, `COPYING` or third-party attribution file was found in the tracked-tree review; absence of local notices is not proof that upstream projects lack licences.

**Disposition:** retain as reference material. Do not shade, bundle, redistribute, install or delete until each item has a verified source, licence, purpose and Owner-approved disposition.

## Build metadata

- Gradle wrapper/build is the authoritative path used by the checked workflows.
- `pom.xml` duplicates Paper API/JUnit and Java 25 settings. The checked workflows invoke Gradle, not Maven. The POM is retained as legacy compatibility metadata; Maven packaging is unverified.
- Do not delete the POM until the Owner confirms no external contributor or automation depends on it.

## Automation and verification

The repository contains:
- `.github/workflows/gradle-paper-build.yml` — Gradle clean/test/build, JAR content checks and checksum generation.
- `.github/workflows/project-index.yml` — committed index check and generated review artifact.
- `.github/workflows/automated-roadmap-build.yml` — weekly/manual full verification.
- `.github/workflows/runner-diagnostics.yml` — minimal environment diagnostic.

Workflow files were inspected as source. No successful workflow execution is claimed. A current build artifact, checksum, clean Paper boot and player acceptance test remain unverified; these are separate evidence items, not development blockers.

## Final disposition

Batch 0 repository hygiene decisions are complete for this development pass:
1. Re-creatable IDE/cache/build output removed.
2. World/server snapshot preserved.
3. Third-party binaries preserved and explicitly excluded from the current Gradle dependency set.
4. Gradle selected as canonical build path; POM retained as legacy compatibility metadata.
5. No Git history rewrite, destructive data migration, live-server change, merge or release performed.
