# CORE-12 — Release Evidence and Runtime Compatibility Matrix

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Release status:** **NOT READY — source/documentation closeout only.**

## Declared build and runtime target

| Area | Current source declaration | Evidence status |
|---|---|---|
| Server API | Paper API `26.1.2.build.74-stable` as Gradle `compileOnly` and test dependency | Declared compile target; not built in this source pass |
| Plugin API floor | `plugin.yml` declares `api-version: "26.1"` | Descriptor reviewed; no Paper boot |
| Java | Gradle toolchain 25 and compiler `--release 25` | Declared Java target; no compile or runtime check |
| Test server API | MockBukkit `4.115.0` for `v26.1.2` | Test dependency only; tests not run |
| Plugin identity | `platinum-core` | Descriptor identity; migration not executed |
| Plugin version | `0.1.0-test` | Development version; not a release |
| JAR filename base | `platinum-core-v1` | Build configuration only; no JAR produced |

The source currently targets the Paper 26.1.2 API generation and Java 25. This is not a claim that the current MineKeep host, another Paper build or any fork has passed runtime acceptance.

## Server implementation compatibility

| Server implementation | Status | Reason |
|---|---|---|
| Paper 26.1.2 / Java 25 | **Declared target; runtime unverified** | Matches Gradle API/toolchain declarations. Requires a disposable-server enable/disable and feature acceptance pass. |
| Other Paper 26.1 builds | **Unverified** | No lower/upper supported build range has been certified. |
| Spigot | **Unsupported / not declared** | Paper API is a compile dependency; no Spigot compatibility promise. |
| Purpur and other Paper forks | **Unverified** | No fork-specific startup, event, scheduler or persistence acceptance. |
| Folia | **Unsupported / not declared** | Source contains synchronous primary-thread Bukkit services and ordinary Bukkit scheduler ownership; no region-threaded scheduler contract exists. |
| Older server API generations | **Unsupported / not declared** | Descriptor and compile target use API generation 26.1. |

## Client/platform capability matrix

| Client route | Current source capability | Release status |
|---|---|---|
| Java client | Normal Paper player/inventory/event paths are implemented | **Unverified** — no current client acceptance |
| Bedrock via Geyser/Floodgate | Internal identity-provider interface/service exists; no external service-discovery contract or built-in Geyser/Floodgate adapter is registered by the standalone platform module | **UNKNOWN / unverified** |
| Platform identity | `ClientPlatformService` returns `UNKNOWN` when no provider is installed, and isolates provider failures | Safe fallback exists; no external provider registration/acceptance |
| Java/Bedrock content references | Canonical content definitions can store separate Java and Bedrock asset references | Metadata only; pack delivery, mapping and rendering are unverified |
| Bedrock UI/input parity | No claim of identical inventory UI, input, resource-pack or control behaviour | **Unverified** |

The plugin descriptor does not declare Geyser or Floodgate as hard dependencies. A Java server behind a proxy must not infer Bedrock identity from names or prefixes. Until a compatible provider is integrated and tested through an approved extension route, platform-specific features must use the safe `UNKNOWN` path.

## Required release evidence

| Gate | Required evidence | Current state |
|---|---|---|
| Source branch | Clean reviewed head on `feature/standalone-core`; no unapproved merge | Current working line; source unverified |
| Compilation | Owner-authorised clean Gradle compile against declared Paper API and Java 25 | **Not run** |
| Tests | Owner-authorised full test suite, including newly authored CORE-05–11 tests | **Not run** |
| Package | JAR created, inspected for descriptor/resources/API and checksummed | **Not produced** |
| Fresh Paper startup | Disposable Paper 26.1.2 server; clean enable, command registration, module status, clean disable | **Not run** |
| Data folder migration | Disposable copy proving legacy folder preservation and new `platinum-core` identity behaviour | **Not run** |
| Persistence/recovery | Restart, backup restore, corruption and interrupted-transaction drills for the CORE-05 matrix | **Not run** |
| Permissions | Real permission-group checks for player, VIP, moderator, admin and developer | **Not run** |
| Setup transaction | Disposable config backup/apply/verify/rollback and restart-recovery drills | **Not run** |
| Java acceptance | Player workflows and UI on a Java client | **Not run** |
| Bedrock acceptance | Geyser/Floodgate identity provider, resource packs, menus and controls | **Not run** |
| Performance | Main-thread, entity, chunk and disk-I/O measurements under representative load | **Not run** |
| Live server | Owner approval for any deployment/config/data operation | **Not authorised** |

## Source-only change policy

Until the owner explicitly changes the current instruction:
- Do not run Gradle, tests, compilation, CI or packaging.
- Do not connect to, install on, configure or otherwise change MineKeep or any live server.
- Do not migrate player/world data, permissions or plugin folders.
- Do not merge, deploy, release or create another working branch.
- Keep `feature/standalone-core` as the source target and `master` as the preserved legacy/reference branch.

## CORE-12 exit status

**The compatibility target and release evidence checklist are documented. Release readiness is not achieved.** The only declared target is Paper API 26.1.2 / Java 25; all runtime, client, build, package, persistence and acceptance gates remain unverified. This core is complete at source/documentation level only.
