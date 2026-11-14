# V2-17 P2 — World-scoped Ender Dragon stewardship

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and tests authored; verification pending.

## Delivered

- Added an opt-in `core.endgame.dragon.enabled` feature, defaulting to `false`.
- Added `DragonEndgameService`, which consumes the committed `PlatinumBossDefeatedEvent` and records only Ender Dragon defeats.
- Added `DragonStewardshipLedger`, a bounded, world-UUID-scoped YAML ledger.
- Added admin-panel-gated, read-only `/platinum dragon status [world-uuid]` inspection with audit logging.
- Each world records its first defeat timestamp, first dragon entity UUID, first contribution snapshot, total defeats and last defeat timestamp.
- Every processed dragon entity UUID is retained as an idempotency receipt. A repeated event for the same entity is ignored, including after restart.
- Storage is bounded to 256 worlds, 8,192 processed dragon entities, 128 first-defeat contributors and a 2 MiB file. Unsafe paths, corrupt data, inconsistent receipt counts or failed writes do not grant rewards.
- Added tests for first/repeat records, per-world isolation, restart duplicate protection, invalid contribution/timestamp inputs and corrupt-file fail-closed behaviour.

## Vanilla preservation

- No dragon egg, head, XP, Dragon's Breath or other vanilla drop is created, removed or duplicated.
- No crystal respawn logic, End gateway generation, terrain reset, structure edits or chunk loads are performed.
- The feature records stewardship only. It currently grants no Platinum XP, currency, items, trophies or achievements.
- Feature default is off; server owners must opt in after reviewing the data file and acceptance scope.

## Remaining

- Add explicit player-facing Dragon Hunt contracts and repeat-event scheduling.
- Define contribution thresholds and first-kill/repeat reward policy before adding any reward.
- Add archive/retention tooling for the bounded ledger.
- Extend the same pattern to Wither, raids, Trial Chambers, Ancient Cities, monuments, Nether fortresses/bastions and End City expeditions.
- Run Java 25 / Paper 26.1.2 build/tests and disposable-world acceptance later; tests were authored but not run.

## Verification boundary

Source/documentation only. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
