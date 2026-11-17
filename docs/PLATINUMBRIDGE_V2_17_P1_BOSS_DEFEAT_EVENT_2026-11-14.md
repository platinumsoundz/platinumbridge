# V2-17 P1 — Immutable boss-defeat event and contribution snapshot

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Starting source commit:** `b43bfa75319cc0f2d5ad98dbcaa5e90a4c3b000e`  
**Status:** Source and contract tests authored; verification pending.

## Objective

Create a stable Bukkit extension boundary for vanilla boss and future endgame loops without duplicating the existing Encounter Director or reward pipeline.

## Delivered

- Added `PlatinumBossDefeatedEvent` with a normalized boss type, entity UUID, world UUID and immutable contribution snapshot.
- Event constructor rejects malformed boss identifiers, null identities, more than 128 contributors, and non-finite/non-positive contribution values.
- `BossPhaseListener` emits the event only after the shared Encounter Director successfully commits the encounter as COMPLETED.
- Existing boss contribution XP and configured bonus loot paths remain unchanged.
- Added contract tests for immutable snapshots, identity fields, handler list, invalid IDs and invalid contributions.
- Updated the public API event reference.

## Safety and boundaries

- This event is a committed encounter notification, not proof that optional contribution XP or bonus loot was delivered.
- It does not create a second encounter ledger, reward transaction or event bus.
- It does not grant dragon eggs, duplicate unique vanilla drops, change dragon respawn mechanics or reset End terrain.
- The existing Encounter Director continues to own boss contribution state and restart interruption.

## Remaining V2-17 work

- Add world-scoped first-dragon-kill stewardship without duplicating the vanilla dragon egg.
- Add repeat dragon contracts/events with contribution thresholds and restart-safe reward claims.
- Extend to Wither, raids, Trial Chambers, Ancient Cities, monuments, fortresses/bastions and End City expeditions using shared services.
- Add version-aware structure/boss adapters only where Paper APIs can safely identify the event.
- Complete Java 25 / Paper 26.1.2 compile, tests and disposable-world acceptance later; tests were not run in this batch.

## Verification boundary

Source/documentation only. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
