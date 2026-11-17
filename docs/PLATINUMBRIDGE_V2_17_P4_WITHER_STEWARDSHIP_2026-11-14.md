# V2-17 P4 — Wither stewardship adapter

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Objective

Extend the committed boss-defeat event into a second vanilla endgame activity without introducing a competing encounter, drop or reward system.

## Delivered

- Extracted a shared `BossStewardshipLedger` while preserving the existing Dragon facade and its original `dragon/stewardship.yml` data path.
- Added a separate Wither ledger at `wither/stewardship.yml`; entity receipts and world records cannot collide with Dragon records.
- Added an optional `WitherEndgameService` that consumes only the committed `PlatinumBossDefeatedEvent` for `wither`.
- Registered the listener through the existing ModuleContext ownership lifecycle; diagnostics use boss-specific labels and independent Dragon/Wither storage.
- Added `core.endgame.wither.enabled`, disabled by default.
- Added the admin-panel-gated, read-only `/platinum wither status [world-uuid]` inspection command and audit event.
- Reused the shared bounded, validated, forced-write, atomic-only persistence implementation.
- Added tests for first/repeat Wither defeats, persistence across reopen and independent Dragon/Wither entity receipts.

## Vanilla and reward boundaries

- Wither skull drops, Nether Star, beacon crafting, boss spawning and world behaviour remain vanilla-owned.
- The adapter records stewardship only; it does not issue Platinum XP, currency, loot, trophies or contracts.
- The feature is disabled by default and does not affect existing servers unless explicitly enabled.

## Remaining V2-17 work

- Player-facing repeatable Dragon/Wither contracts and public event scheduling.
- Owner-approved first-kill/repeat reward policy, contribution thresholds and anti-farming rules before any rewards are added.
- Structure discovery/expedition adapters for raids, Trial Chambers, Ancient Cities, Monuments, Bastions, Fortresses, Strongholds and End Cities.
- Bounded retention/archival policy for entity receipts and version-aware Paper acceptance.

## Tests and verification

- Added Wither stewardship ledger tests; authored but not run.
- No Gradle build, compilation, test execution, CI, JAR, Paper runtime, Java/Bedrock acceptance, MineKeep/live-server, deployment, merge or release operation was performed.
