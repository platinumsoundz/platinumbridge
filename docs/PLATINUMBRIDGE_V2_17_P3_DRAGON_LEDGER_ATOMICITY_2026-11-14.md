# V2-17 P3 — Dragon stewardship persistence hardening

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Objective

Close a persistence-safety gap in the opt-in Ender Dragon stewardship ledger before expanding its use into more vanilla endgame activities.

## Delivered

- Dragon stewardship snapshots are now serialized to UTF-8 and written through a `.tmp` file using `FileChannel`.
- The temporary snapshot is forced to storage before promotion.
- The temporary file is size-checked and revalidated before replacement.
- Promotion now requires `ATOMIC_MOVE`; there is no non-atomic replacement fallback.
- Unsupported atomic replacement or other write failures disable further stewardship tracking and preserve the last committed primary file.
- Temporary cleanup is guarded so an unsafe/symlinked path is not followed or deleted.
- Added a regression test for a symlinked temporary snapshot, asserting that its external target is untouched and no primary ledger is created.

## Vanilla and reward boundaries

- The feature remains opt-in and non-rewarding.
- Dragon drops, egg, XP, crystals, gateways, terrain and resummoning remain vanilla-owned.
- No Wither/raid/structure tracking or player-facing repeat contracts are introduced by this hardening slice.

## Remaining V2-17 work

- Define first-kill and repeat reward policy, contribution thresholds and anti-farming rules before implementing reward grants.
- Add repeatable Dragon Hunt contracts and public event scheduling through existing quest/event services.
- Extend boss stewardship to Wither and structure journeys only after a shared store/service design avoids duplicated ledgers.
- Add Trial Chamber, Ancient City, Monument, Bastion, Fortress, Stronghold and End City discovery/expedition adapters with version-aware APIs.
- Add archive/retention policy for bounded entity receipts.
- Run Java 25 / Paper 26.1.2 tests and disposable-world acceptance later.

## Tests and verification

- Added a symlinked temporary-path regression test; authored but not run.
- No Gradle build, compilation, test execution, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
