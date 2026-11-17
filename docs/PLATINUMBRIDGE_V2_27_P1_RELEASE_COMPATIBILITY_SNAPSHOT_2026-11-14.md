# V2-27 P1 — Declared platform and release compatibility snapshot

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source metadata audit complete; release verification remains blocked.

## Source-declared targets

| Surface | Current repository declaration |
|---|---|
| Java toolchain | Java 25 |
| Java compiler release | 25 |
| Paper compile/test API | `26.1.2.build.74-stable` |
| Plugin API version | `26.1` |
| Mock server test runtime | MockBukkit `v26.1.2:4.115.0` |
| Plugin metadata version | `0.1.0-test` |
| JAR archive base name | `platinum-core-v1` |

These are build and metadata declarations only. They do not establish runtime compatibility with every Paper 26.1.x build or another Minecraft release.

## Compatibility status

- **Paper:** source targets the declared Paper 26.1.2 API. A clean Java 25 compile, startup, shutdown, persistence and gameplay acceptance have not been run for the current branch head.
- **Java:** Java 25 is declared in the Gradle toolchain and compiler release. Runtime execution on the target host remains unverified.
- **Bedrock:** no Bedrock-specific adapter or client acceptance evidence is established by this source snapshot. Do not claim Bedrock compatibility from Paper API compilation.
- **Proxy/network:** optional multi-server/proxy support remains a separate V2-24 workstream; no external proxy dependency is introduced by this batch.
- **Licensing/editions:** no Lite/Pro entitlement, payment, licensing or client-side feature lock is introduced. Any commercial edition decision requires separate Owner approval.

## Required release gates

1. Clean Java 25 Gradle build and complete JUnit suite on the exact branch head.
2. Inspect the produced JAR contents, plugin metadata, dependencies and checksum.
3. Start and stop on a disposable Paper 26.1.2 server with a clean data folder.
4. Exercise startup/restart recovery, profile/economy/property/event/community persistence, permissions and disabled-feature behaviour.
5. Run a second disposable-world upgrade/migration acceptance using a copy of existing data.
6. Complete the explicit Java/Bedrock compatibility matrix only for clients and adapters actually tested.
7. Review release notes, rollback plan and configuration migration notes.
8. Obtain explicit Owner approval before any merge, release, install or live-server action.

## Current decision

Release remains **NOT READY**. Source-only work may continue, but no JAR, build, test, CI, runtime, deployment, merge or release action was performed or authorised in this batch.
