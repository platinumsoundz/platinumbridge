# Verification Addendum\n\n> **Verification update — 2026-11-10:** The current branch baseline `457b0f4` has now passed the user's clean Gradle build and full automated test task. This supersedes the older statements below that tests/build had not been executed. Paper runtime, JAR inspection/checksum and gameplay acceptance remain open; see [Checkpoint Snapshot](CHECKPOINT_SNAPSHOT_2026-11-10.md).\n\n---\n\n# Batch 15 — Quests, Exploration, Dungeons and Activity Content

**Status:** SOURCE COMPLETE — scoped first-party activity engine and wave-challenge delivery. Build, test and runtime verification remain open.  
**Branch:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Latest source checkpoint:** `519591fb22500acb9b2d2b9368bab1e97f7ac6f8`  
**Next source batch:** Batch 16. Batch 14 remains ON HOLD.

## Delivered

### Shared objectives, quests and contracts
- Extended the profile-backed quest catalogue to cover gathering, hostile kills, fishing, mining, crafting, biome discovery, villager interaction, sleeping through a night, archaeology-site investigation, buried-treasure discovery, mailbox delivery, world-event contribution and dungeon completion.
- Objective identifiers are allowlisted and progress increments/targets are bounded against negative values and overflow.
- Added a discovery chain: biome exploration → archaeology → buried treasure → dungeon completion. The Activity Board displays locked prerequisites and acceptance is enforced server-side.
- Saved biome, archaeology-site, buried-treasure and unique event-participation counts are carried forward when the matching quest is accepted, so earlier discoveries/participation are not lost.
- Added daily, weekly and monthly personal contracts for gathering, hunting, fishing, mining, exploration, crafting, events, archaeology, treasure discovery and mailbox delivery.
- Mail delivery advances the courier objective only after the mailbox message is durably saved. World-event participation advances once per unique event/player after a successful Event Director contribution; it is not incremented for every action inside one event.

### NPC dialogue and story foundations
- Added a validated branching dialogue graph with bounded node/choice counts, safe identifiers, prerequisite flags and fail-closed handling for invalid targets.
- Villager interaction opens a short branching Village Guide conversation through chat choices. Ordinary chat continues normally unless the player enters a numbered choice or cancels.
- This is the starter dialogue and reusable graph engine; a full authored multi-chapter narrative pack is content expansion, not claimed as delivered.

### Archaeology and treasure discovery
- Suspicious sand/gravel investigation is recorded once per player per world/block, with a bounded discovery count.
- Vanilla buried-treasure chests are detected through their namespaced loot-table identity and recorded once per player per chest.
- No blocks, chests, loot tables or terrain are changed by discovery tracking. Vanilla treasure maps remain the map-finding route; no custom map item or custom treasure structure generator is claimed.

### Cooperative Crypt and Arena wave challenges
- Added three-wave Forgotten Crypt and Arena Trial encounters using the shared Encounter Director.
- Nearby online members of the leader's existing party in the same world are included automatically, capped at five participants.
- Wave sizes are bounded (3, 4 and 5 mobs); global activity limits cap active runs at eight and tracked dungeon mobs at 48.
- Sessions expire after 15 minutes. Leader disconnect cancels; participant death fails the run; participant disconnect removes that member; orphaned mobs are cleaned on startup and when their chunks load.
- Tagged dungeon mobs target and take damage only from participants. Skeleton projectiles are covered. Daylight combustion is prevented so it cannot silently invalidate a run.
- Spawn selection only uses already-loaded chunks and rejects hazardous footing, player claims, configured combat safe zones and the protected spawn-village region. The feature does not generate chunks, edit blocks or create a separate world.
- Successful completion awards 50 Platinum XP per online participant through the idempotent profile reward transaction and advances the accepted Dungeon Delver objective.
- Active run state is intentionally in-memory and is not resumed after restart. A restart interrupts runs and cleans tagged mobs; no reward is paid for an interrupted run.

### Unified Activity Board
- Expanded the Nether Star Activity Board to show 13 quest cards, 10 rotating contract cards, active job/profession level, quest counts, active challenge count, active dungeon sessions, world-event contribution guidance and guild-goal linkage.
- Added player-facing Forgotten Crypt and Arena Trial entry cards.
- Dungeon and arena gameplay switches are independently gated and default off pending disposable Paper staging acceptance.
- The Quest module explicitly depends on the protected spawn-village module before it can register the dungeon adapter; if spawn-protection lookup fails, dungeon placement fails closed.
- The quest master switch is enforced by both external activity adapters and native event-driven objective listeners.

## Focused test source added

- Objective allowlist, bounded progress and overflow rules.
- Quest discovery-chain prerequisite rules.
- Branching dialogue graph choices, flags, duplicate nodes and dangling targets.
- Dungeon party capacity, leader control, wave progression, completion, timeout, interruption and invalid IDs.
- Dungeon/arena config validation and parent/child feature-toggle policy.

**Tests are committed but have not been executed.** The repeatedly failing hosted Actions workflow was not rerun.

## Deliberate scope boundaries

- Dungeon/arena sessions use a temporary encounter area around the party on existing loaded ground; there is no separate copied/generated dungeon world or authored room generator.
- Fishing/mining/other competitions are delivered as personal rotating contracts; ranked tournament leaderboards are a later expansion.
- The Guide graph is a starter branching conversation; full authored story chapters and larger NPC content packs remain later content work.
- Treasure discovery uses vanilla buried-treasure loot-table identity and existing vanilla maps; custom map items and custom structure generation are not included.
- These boundaries avoid world-generation, block-edit, chunk-loading and content-pack risk while delivering the shared activity and encounter foundations.

## Verification boundary

- No successful clean Gradle build, executed test suite, verified JAR/checksum or Paper/MineKeep runtime acceptance is claimed.
- Java/Bedrock acceptance, load/performance checks, restart/backup drills and disposable Paper integration tests remain open.
- No merge, release, deployment, MineKeep change, live configuration change, player-data migration or legacy-plugin removal was performed.
