# V2-17 P4 — Optional Wither stewardship and read-only status

**Date:** 2026-11-14  
**Repository:** platinumsoundz/PlatinumBridge  
**Branch:** feature/standalone-core  
**Status:** source implemented; focused tests authored; verification pending.

## Delivered

- Added an optional Wither endgame feature using the public committed boss-defeat event.
- Wither stewardship is independently controlled by core.endgame.wither.enabled and defaults to false.
- QuestModule registers the Wither listener only when its feature is enabled and tracks it through ModuleContext cleanup.
- Wither records are stored separately from Dragon records using the shared world-scoped BossStewardshipLedger, with per-entity duplicate receipts.
- Added admin-panel-gated, read-only /platinum wither status [world-uuid]. Player use defaults to the current world; console must provide a world UUID.
- The command reports recorded defeats, first-defeat timestamp/entity and contributor count. It does not create rewards, retry operations or alter world state.
- Added Wither stewardship tests for world-scoped first/repeat persistence and independent Dragon/Wither entity receipts.
- Generalised shared-ledger diagnostic messages and server-thread errors to use the actual boss label, so Wither failures no longer misleadingly report Dragon storage errors.

## Vanilla-preservation boundary

The feature observes only committed Platinum boss-defeat events. It does not alter Wither skull drops, Nether Star drops, beacon crafting, boss health, terrain or vanilla reward behaviour. It issues no Platinum rewards. Disabled-by-default remains the safe default.

## Files and integration

- src/main/java/com/platinum/core/quest/WitherEndgameService.java
- src/main/java/com/platinum/core/quest/WitherStewardshipLedger.java
- src/main/java/com/platinum/core/quest/BossStewardshipLedger.java
- src/main/java/com/platinum/core/quest/QuestModule.java
- src/main/java/com/platinum/command/PlatinumCommand.java
- src/main/resources/config.yml
- src/main/resources/plugin.yml
- src/test/java/com/platinum/core/quest/WitherStewardshipLedgerTest.java

## Verification boundary

The Wither stewardship test source is authored but has not been executed. No Gradle build, compilation, CI pass, JAR packaging, Paper runtime, Java/Bedrock acceptance, MineKeep action, deployment, merge or release was performed.

## Remaining V2-17 work

Dragon and Wither stewardship are observational foundations only. Repeatable contracts, vanilla structure journeys, raid/End-city progression, reward policy and full player-facing activity loops remain open. Any reward system must reuse the existing economy/profile reward authorities, remain opt-in, and preserve vanilla drops and mechanics unless a separate explicit design is approved.
