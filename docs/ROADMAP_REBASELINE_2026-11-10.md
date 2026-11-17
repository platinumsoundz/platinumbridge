# PlatinumBridge — Roadmap Rebaseline

**Original rebaseline:** 2026-11-10  
**Updated:** 2026-11-12  
**Working branch:** `work/batch-14-and-source-backlog-2026-11-12`  
**Source base:** `feature/standalone-core` at `df4eee82d1bb5cf4db149472f22bf03a6f138f88`  
**Status:** This remains the current 28-batch planning authority. The Owner reopened Batch 14 and has paused all build/runtime work while the supported Batch 14 and remaining Batch 18/19 source backlog are completed. The earlier successful build/test at `457b0f4` is historical baseline evidence only; no current-head build/test is claimed.

This document is the current planning authority for work after the existing source batches. It supersedes the remaining-batch sequencing in the older phased roadmap and stale progress statements in historical handovers. Historical batch records remain useful for what was originally intended and delivered; use this document for what happens next.

## Product direction

PlatinumBridge remains one standalone Paper plugin with internally separated modules and shared services. The Nether Star is the main player control centre; staff/developer tools remain separately permission-gated.

- PlatinumSurvival is the first complete product. Finish and accept it before expanding The 5 Sleeves.
- Keep one authoritative player profile, progression, economy/transaction, item identity, objective/quest, encounter, configuration, diagnostics and HUD/UI foundation. Avoid parallel systems that solve the same problem.
- Legacy plugins and Platinum-native systems coexist during migration. Adapters connect them; ownership is decided per feature. Never auto-disable or hijack an existing plugin. Unknown ownership is treated as global/legacy until reviewed.
- Keep specialist infrastructure (permissions, rollback/block history, world editing, proxy/protocol translation and hosting) where it is safer. Integrate rather than claim unproven replacements.
- Java is the first acceptance target. Bedrock support is delivered through capability-aware presentation and the existing Geyser/Floodgate route; do not assume Java menus or assets automatically work on Bedrock.
- The 5 Sleeves remains isolated as its own profile/content package and stays disabled on ordinary PlatinumSurvival.
- Batch 14 — companions, mounts, traversal and vehicles — was reopened by the Owner on 2026-11-12. Its supported first source slice is now source-complete; advanced abilities, remote recovery and additional vehicle types are explicitly deferred in `BATCH_14_COMPLETION.md`.
- Design toward 100–300 concurrent players, but treat this as a measured capacity target, not a promise about the current host.
- No merge, release, MineKeep deployment, live configuration change, player-data migration, legacy-plugin removal or paid service activation without explicit approval.

## Current baseline

| Area | Current evidence |
|---|---|
| Source batches 0–13 | Source scope complete for documented boundaries |
| Batch 14 | Supported companion/mount/starter-vehicle source slice complete; advanced extensions deferred; verification paused |
| Batch 15 | Initial quest, exploration, dungeon and activity engine/content scope source-complete |
| Batch 16 | Social, property, moderation, mailbox, guild bank and teleport-request integration source-complete |
| Batch 17 | Paper/JAR verification gate; paused by Owner instruction |
| Batch 18 | Menu/permission source audit; runtime journey acceptance paused |
| Batch 19 | Persistence/economy source audit; crash/restart acceptance paused |
| Gradle clean build | Passed on the current branch after pulling commit `457b0f4` |
| Automated tests | Full Gradle test task passed in the same user-run `clean build` |
| JAR packaging task | Gradle `jar` task passed; artifact has not yet been independently inspected or checksummed |
| Static menu audit | 52 declared menu pages; all 52 have a click-dispatch case in `PlatinumMenu` |
| Permission descriptor | Admin and developer default to OP; moderator and granular moderator nodes default false; VIP is not granted admin/developer capability |
| Paper runtime | Not yet verified on a disposable Paper server |
| Java/Bedrock acceptance | Not yet verified on actual clients |
| MineKeep compatibility | Not yet verified; no live server change made |
| Performance / recovery drills | Not yet verified |

The user-provided Gradle result is the evidence for build/test success at the historical `457b0f4` baseline. The repository-side checks above are static inspections, not runtime proof. The full test suite contained 82 test classes at that baseline. The Owner has since explicitly paused further builds; later source commits are unverified.

## Revised phases and remaining batches

### Phase 1 — Stabilise and accept PlatinumSurvival (Batches 17–19)

**Goal:** turn the current successful source/build baseline into a safe, understandable, testable private candidate.

| Batch | Focus | Scope and exit conditions |
|---|---|---|
| **17 — Paper runtime and lifecycle acceptance** | First disposable test candidate | After the Owner reopens verification, run the clean build/tests, inspect the JAR contents/descriptor/dependencies, boot disposable Paper and verify enable/disable/restart, logs, module readiness, commands, menu opening and profile save/reload. Record exact server/Java versions. No MineKeep deployment. |
| **18 — Player/staff journey and UI acceptance** | Make existing systems feel like one product | Walk all 52 menu pages and every visible action; test back/close, pagination, item protection, permission changes, moderator hierarchy, VIP boundaries, guild roles/bank, mail, teleport requests, properties, quests, marketplace, survival and staff diagnostics. Fix defects discovered; do not add unrelated feature scope. |
| **19 — Persistence, economy and legacy coexistence drills** | Prove the high-risk paths | Disposable restart/crash/backup/restore tests for profiles, economy journals, marketplace settlement/mailbox, guild treasury, event/encounter state and moderation records. Verify duplicate/retry/rollback cases. Confirm per-feature legacy ownership and adapter behaviour without removing legacy plugins. |

**Phase exit:** private candidate has a traceable JAR/checksum, disposable Paper boot evidence, a passed acceptance checklist, recovery evidence and a rollback plan. This is not public release approval.

### Phase 2 — Cross-platform and migration readiness (Batches 20–21)

| Batch | Focus | Scope and exit conditions |
|---|---|---|
| **20 — Java/Bedrock parity** | Real client compatibility | Verify Java menus and gameplay first; then Bedrock forms/input, item/resource-pack mapping, fonts/icons, interaction limits and fallback behaviour through the existing proxy stack. Document unsupported capabilities instead of pretending parity. |
| **21 — Legacy parity and adapter completion** | Safe gradual replacement | Build a per-feature ownership/parity matrix against the installed legacy stack. Complete only the adapters needed for agreed features; test coexistence, data boundaries, permission mapping and rollback. Keep specialist security/rollback plugins unless replacement is proven and separately approved. |

**Phase exit:** the ordinary survival feature set has a verified compatibility matrix and a migration plan that preserves existing worlds, player data and rollback options.

### Phase 3 — The 5 Sleeves (Batches 22–25)

| Batch | Focus | Scope and exit conditions |
|---|---|---|
| **22 — Sleeves profile and content isolation** | Separate game identity | Define profile/world/content boundaries, feature gates, permissions, resource IDs and save ownership. Ordinary PlatinumSurvival must not load Sleeves gameplay accidentally. |
| **23 — Sleeve identity, modules and progression** | Core Sleeves gameplay systems | Implement the approved sleeve identity/module model, unlocks, item identity, abilities and progression using shared core services where appropriate. Keep balance, exploit controls and safe persistence. |
| **24 — Story, NPCs, quests and exploration** | Authored world content | Build validated dialogue/quest graphs, discovery, missions, dungeons and encounter content with bounded content definitions and authoring tools. |
| **25 — Multiplayer, encounters and content acceptance** | Complete playable profile | Team/party flow, shared encounters, event progression, player-versus-player boundaries, rewards, reconnect/restart behaviour and Java/Bedrock acceptance for the Sleeves profile. |

**Phase exit:** The 5 Sleeves runs as a distinct, testable profile without contaminating ordinary survival data or defaults.

### Phase 4 — Scale, operations and release (Batches 26–28)

| Batch | Focus | Scope and exit conditions |
|---|---|---|
| **26 — Performance and capacity** | Measure before scaling | Profile tick time, memory, disk I/O, entity/task/scan budgets and hot paths; load-test realistic player counts; optimise measured bottlenecks. The 100–300 player ambition remains a target until demonstrated on suitable hardware. |
| **27 — Operations, security and recovery** | Operate safely | Permission/security review, audit retention, backup automation, restore rehearsals, observability, config validation, incident procedures, update/rollback process and data-retention rules. Include an in-plugin PlatinumBridge Server Control Centre for permission-gated, read-only health/status views and explicitly bounded plugin-owned maintenance actions. It must not pretend to provide Linux/container shell access, arbitrary host file access, host service installation or unrestricted remote command execution. Any optional outbound SmartHub/Termalin-style connection requires a separate host/network feasibility and security review; no such connector is assumed available on MineKeep. |
| **28 — Staged migration and release decision** | Controlled rollout | Staged private cohort, feature-by-feature ownership transfer, player-data migration rehearsal, compatibility sign-off, rollback rehearsal, release notes and explicit Owner go/no-go. No automatic legacy removal. |

**Phase exit:** release is considered only after all evidence gates and Owner approval. Passing source/build tests alone never makes the plugin production-ready.

### Server Control Centre boundary

The Control Centre is a future Batch 27 operations feature, not a way to escape MineKeep's container restrictions. It may expose Paper/plugin facts and safely manage PlatinumBridge-owned settings/data through documented APIs. It must be read-only by default, require explicit staff capabilities for every action, audit changes, use bounded allowlists, and preserve rollback. A Minecraft plugin cannot grant itself the host operating-system permissions that MineKeep has not provided; uploading a JAR or config file does not install a Linux service or turn the Minecraft console into a shell.

## Cross-batch acceptance rules

Every batch must include, where relevant:

1. Player and staff workflow, not just a class, command or menu icon.
2. Permission checks at both entry and action time; least privilege and explicit VIP/staff separation.
3. Config validation, independent feature gates and safe defaults.
4. Persistence, idempotency, bounded storage, backup/recovery and failure rollback.
5. Java/Bedrock capability assessment and accessible feedback.
6. Performance limits, diagnostics and clean module shutdown.
7. Focused automated tests plus a documented manual acceptance procedure.
8. Updated feature map, decision record, batch progress and checkpoint snapshot.

## Known warnings and limitations

- The successful build still reported Bukkit/Paper deprecation/removal warnings. These are non-fatal and did not fail compilation or tests. They must not be hidden by removing compiler warning flags. A proper cleanup requires the complete compiler warning locations and targeted API replacements; do not mass-rewrite Adventure, scoreboard, entity-ground or enum APIs without checking behaviour.
- A warning cleanup pass is included in Batch 17's compatibility review. Exact file/line findings should be captured from the next local build log before edits.
- A clean Gradle build does not prove plugin startup, menu click behaviour, persistence under restart, Bedrock parity or MineKeep compatibility.
- The repeatedly failing hosted Actions workflow remains excluded as a development dependency; use the successful local Gradle build/test evidence and controlled disposable runtime checks instead.

## Immediate next action

Do not start Batch 22 or a new feature batch yet. The Owner has paused Batch 17 build/JAR/Paper verification. Continue source-only work until Batch 14's supported scope and the remaining Batch 18/19 source gaps are fixed or explicitly dispositioned. Then ask the Owner to reopen Batch 17 verification; complete Batches 17–21 before beginning the Batch 22 The 5 Sleeves expansion.
