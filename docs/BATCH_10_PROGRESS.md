# PlatinumBridge — Batch 10 Completion

**Status: SOURCE IMPLEMENTATION COMPLETE — build, tests and runtime verification remain open**  
**Branch:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Latest source checkpoint:** [Progress Snapshot](PROGRESS_SNAPSHOT_2026-11-10.md)

## Delivered source scope

### Character progression and professions
- Profile-backed `CharacterBuildService` and lifecycle-owned `CharacterBuildModule`.
- Six skill-tree nodes with point earning, prerequisite checks and purchase results.
- Vanguard, Scout and Artisan specialisations; derived attribute snapshots combine base attributes, tree nodes, skill levels and specialisation bonuses.
- Explicit-confirmation respec clears only build-owned choices; manually granted abilities, XP and inventory are preserved.
- Prestige milestones are non-destructive and idempotent per maximum-level milestone.
- Character Build Nether Star UI shows tree, specialisation, derived attributes and a separate respec confirmation. Build-only snapshots restore the previous build if profile persistence fails.
- Active profession/job selection is profile-backed. The active job receives the matching-action XP bonus; changing jobs requires a separate confirmed reset. Failed profile saves restore the previous selection.
- Profession award cooldown timestamps are stored in profile counters. Linked profession and skill XP roll back together when an award fails.
- Static action-loop audit: all eleven native skills have event-backed award paths; all eleven professions have source award paths (merchant rewards only after a completed marketplace transaction).

### Profile journey, claims and leaderboards
- Existing achievements, titles and cosmetic collection ownership remain profile-backed and connected to the Nether Star journey.
- Added a live-session leaderboard service for overall Platinum XP, achievement points, combined skill levels and combined profession levels.
- Added a profile menu leaderboard page and a durable privacy opt-out. Hidden profiles are excluded; standings are based on currently loaded profiles, so this first version ranks active server sessions rather than scanning every offline profile file.
- Added `ProfileRewardTransaction`: quest/challenge claim marker, Platinum XP/level and staged achievement unlock are committed by one profile save. Duplicate claims are rejected; save/XP failures roll the claim and staged reward back so the event can be retried safely.
- Starter quest and daily/weekly/monthly challenge completion now use the shared atomic claim helper. Achievement point arithmetic is overflow-checked before any unlock state is changed.

### HUD and display
- Player/Survival sidebar rotates using a bounded configured interval and respects existing per-player visibility choices.
- Scoreboard ownership remains conservative: Platinum only attaches to an otherwise unused main scoreboard, detects external scoreboard replacement and restores the main scoreboard on shutdown when it still owns the player's board.
- Added owner-scoped boss bars with per-viewer isolation, a per-viewer cap and explicit owner removal/cleanup.
- Added owner-scoped action-bar notifications with priority arbitration and a bounded display lease.
- Added a per-player Mob Tracker Bar preference. When mob profiles are enabled, each viewer can track their nearest hostile mob with rank, level and health without changing another viewer's bar preference.
- Persisted mob rank/level nameplates are restored for already-loaded entities after startup. Note: Bukkit entity custom names are world-visible; the personal tracker bar is the per-viewer control, not a per-viewer hide switch for the entity's custom name.

### Regression tests and static audits
- Added `LeaderboardServiceTest` for metric ranking, privacy exclusion and combined skill/profession totals.
- Added `ProfileRewardTransactionTest` for successful claim, duplicate rejection, persistence rollback/retry and XP overflow.
- Added a profile-store round-trip test for profession cooldown timestamps and leaderboard privacy.
- Existing Batch 10 tests cover build points/prerequisites/specialisations/respec/derived attributes/prestige/rollback and active-job selection/bonus/clear validation.
- Re-audited the Nether Star page enum: **48 declared pages, 48 central click-dispatch cases**, with no missing page cases.
- Re-audited source action paths: 11/11 skills and 11/11 professions have source award routes.

## Verification boundary — still open

- Tests are committed but have **not been verified as executed**.
- Latest Maven Paper Build run `42774513849` and Gradle Paper plugin build run `42774513774` failed before job steps were exposed; the Maven run had no artifact. This is runner/setup failure, not a compiler or test result.
- No clean verified build, distributable JAR, checksum, Paper startup/restart acceptance, interactive menu acceptance, Java/Bedrock device acceptance or MineKeep compatibility is claimed.
- Leaderboards currently rank loaded profiles; an offline-profile index is a later scale improvement.
- The Mob Tracker Bar is viewer-specific; entity custom-name visibility itself remains global under Bukkit's standard entity API.

**Source status:** Batch 10 is complete for the source scope documented here.  
**Release status:** not ready to install. Build and runtime verification remain separate gates.

No merge, release, live configuration change, MineKeep deployment, player-data migration or legacy-plugin removal was performed.
