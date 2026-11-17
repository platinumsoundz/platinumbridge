# V2-08 P2-02 — Canonical character stat provider

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added `CharacterStatProvider`, a read-only typed projection of the existing CharacterBuildService derived-stat calculation.
- Defined explicit units for health, stamina, mining speed, gathering yield, damage and defence.
- Exposed base values, final values and bonuses in immutable snapshots.
- Disabled Character Builds produces no active bonus values; consumers can retain native defaults.
- Exposed the provider through `CharacterBuildModule` and migrated the Character Build menu's derived-stat display to the shared provider.
- No Bukkit attribute, current-health, stamina, damage, mining, gathering or drop behaviour is changed.
- Added focused source tests; not run.

## Delivered catalogue correction

- Centralised the canonical default skill catalogue in `SkillProgressionService`.
- Added a LeaderboardService overload accepting active server skill/profession catalogue IDs.
- The live leaderboard menu now passes the registered catalogues, avoiding stale hard-coded totals.
- The default profession list now includes all 13 registered default professions, including Woodcutter.
- Added source tests for the complete default list and custom configured catalogues; not run.

## Remaining gates

- Gameplay consumers must be integrated individually in V2-09, V2-11 and V2-12 with their own caps, vanilla compatibility, region protection, anti-farming and recovery rules.
- Class/multiclass policy, repeatable prestige, XP overflow and configurable build-tree authoring remain unresolved design work.
- No build, compilation, test, CI, JAR, Paper runtime, client, server, deployment, merge or release operation was performed.
