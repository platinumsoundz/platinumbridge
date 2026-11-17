# PlatinumBridge — Checkpoint Snapshot

**Date:** 2026-11-10  
**Branch:** `feature/standalone-core`  
**Checkpoint commit:** `457b0f4e92a26a366ed5f310a6590d8a10585e2d`  
**Roadmap:** [Roadmap Rebaseline](ROADMAP_REBASELINE_2026-11-10.md)  
**Release status:** Not release-ready; disposable Paper runtime and feature acceptance are still outstanding.

## What is confirmed

- The user pulled the current branch through commit `457b0f4` and ran `bash gradlew clean build`.
- The user-provided output reported `BUILD SUCCESSFUL`.
- Production compilation, resource processing, JAR packaging, test compilation, the full Gradle test task, `check` and `build` passed.
- The full test task passed; the repository contains 82 Java test classes at this checkpoint.
- Non-fatal Bukkit/Paper deprecation/removal warnings remain. They do not invalidate the successful build, but should be cleaned up in a targeted compatibility pass.
- No JAR was installed on MineKeep. No live server, world, player data, production config, legacy plugin or deployment was changed.

## Static checks performed against the branch

| Check | Result |
|---|---|
| Branch head | `457b0f4e92a26a366ed5f310a6590d8a10585e2d` |
| Plugin descriptor | Present; name `Platinum`, main class `com.platinum.Platinum`, API version `26.1` |
| Permission defaults | `platinum.admin` and `platinum.developer` default to OP; moderator and granular moderator permissions default false |
| VIP boundary | Descriptor does not grant VIP admin/developer permissions; VIP must remain cosmetics/rewards only |
| Menu dispatch | 51 declared `MenuPage` values; 51/51 have a click-dispatch case in `PlatinumMenu` |
| JUnit test bootstrap | MockBukkit extension service registration and JUnit extension autodetection property are present |
| Teleport-request config | Enabled in the default config; runtime behaviour still needs acceptance |
| Source inventory | 273 main Java files and 82 test classes in the repository tree |

These are static repository checks. They do not prove that each page opens correctly, each action is usable, or that the plugin starts successfully on Paper.

## Feature status

- Batches 0–13: source scope complete for the recorded boundaries.
- Batch 14: companions, mounts, traversal and vehicles remain ON HOLD.
- Batch 15: initial quest, exploration, dungeon and activity engine/content scope source-complete.
- Batch 16: social, guild, mailbox, moderation, property and teleport-request integration source-complete.
- Build and automated test baseline: passed on the current branch.
- JAR inspection/checksum: outstanding.
- Disposable Paper boot/enable/disable/restart: outstanding.
- Interactive Java and Bedrock acceptance: outstanding.
- MineKeep compatibility, performance/load, recovery drills and staged migration: outstanding.

## Outstanding warning cleanup

The last successful build showed non-fatal deprecation/removal warnings from Paper/Bukkit APIs (including legacy colour, entity-ground, scoreboard and enum API usage). The complete file/line warning list was not retained in the checkpoint notes. Do not suppress `-Xlint:deprecation` or make blind replacements. Capture the full compiler output on the next build, group warnings by API family, replace calls with supported equivalents, then rerun `clean build`.

## Safety and operating decisions preserved

- Work only on `feature/standalone-core`.
- GitHub remains the source of truth; no local clone is required for routine planning/docs.
- No merge, release, deployment, MineKeep changes, live configuration changes, player-data migration or legacy-plugin removal without explicit approval.
- Legacy and Platinum-native worlds/systems coexist; adapters connect them and ownership remains per-feature.
- Unknown ownership remains global/legacy until reviewed; no auto-disable or hijacking.
- Keep specialist security/rollback plugins until a replacement is proven.
- VIP is not admin.
- Batch 14 remains on hold.
- Ordinary PlatinumSurvival remains the priority before The 5 Sleeves.
- No unexpected charges or paid infrastructure assumptions.

## Next sequence

1. Batch 17: inspect the built JAR and run disposable Paper lifecycle checks; capture all compiler warnings.
2. Batch 18: walk every player/staff menu and existing feature workflow, then fix acceptance defects.
3. Batch 19: persistence, economy, marketplace, guild, backup/restore and legacy coexistence drills.
4. Batch 20–21: Java/Bedrock parity and staged legacy adapter readiness.
5. Batch 22–25: isolated The 5 Sleeves profile.
6. Batch 26–28: performance, operations/recovery and staged release decision.

This snapshot is a source/build checkpoint, not a production release or runtime sign-off.
