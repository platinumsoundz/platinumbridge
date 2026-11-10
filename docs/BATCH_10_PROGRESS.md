# PlatinumBridge — Batch 10 Source Progress

**Status:** core character-build and active-job source slice delivered; full Batch 10 exit criteria remain open  
**Branch:** `feature/standalone-core`  
**Date:** 2026-11-10  
**Saved checkpoint:** [Progress Snapshot](PROGRESS_SNAPSHOT_2026-11-10.md)

## Delivered in this source slice

- Added `CharacterBuildService` and lifecycle-owned `CharacterBuildModule`.
- Added profile-backed skill-tree nodes with point earning, prerequisite checks, purchase results and isolated statistic keys.
- Added one-time Vanguard, Scout and Artisan specialisation selection.
- Added derived attribute snapshots combining base attributes, selected tree nodes, skill levels and specialisation bonuses.
- Added explicit-confirmation respec that clears only this service's build choices; it does not remove manually granted ability unlocks or reset player XP/inventory.
- Added non-destructive prestige milestone recording at the configured overall maximum level.
- Registered the new module after Profiles and Skills, with module dependencies enforcing startup order.
- Added typed validation for `core.progression.build.levels-per-point`.
- Added an active profession/job selection stored in the player profile. The selected job receives a 25% XP bonus (minimum +1 XP) for matching profession actions; other profession progress remains intact.
- Exposed active-job selection and a separately confirmed active-job reset in the Nether Star Professions page. Both operations save through the profile service and restore the prior selection if persistence fails; profession XP is retained.
- Added the player-facing Character Build page to the Nether Star profile: six skill-tree nodes, prerequisite/point status, three specialisations, derived attribute summary and a separate respec confirmation screen.
- Build choices are explicitly saved through the profile service. If persistence fails, a build-only snapshot restores the previous nodes/specialisation without overwriting unrelated profile statistics.
- Added a regression test for build snapshot restoration and preservation of unrelated manual unlocks.
- Hardened profession anti-farm cooldowns by storing the last successful award timestamp in the player profile, not only an in-memory map; the linked skill and profession counters roll back together if a reward transaction fails.
- Made prestige awards idempotent per maximum-level milestone so repeated checks cannot grant multiple prestige levels at the same milestone.
- Added the rotating two-panel HUD sidebar (Player and Survival), driven by the configured rotation interval while retaining existing visibility switches and external-scoreboard protection.
- Mob profile startup now schedules a bounded pass over already-loaded entities so persisted mob rank/level nameplates are restored after restart, alongside the existing nearby health refresh.
- Daily/weekly/monthly challenge rewards and starter quest rewards now credit canonical Platinum profile XP in the same profile save as the completed claim. A failed save rolls back completion/progress and XP/level together, avoiding a split claim-versus-reward transaction. First-quest and first-challenge achievement points/cosmetics are staged into that same save and rolled back together as well.
- Added focused tests for build points, prerequisites, specialisation lock-in, confirmed respec, derived attributes, prestige non-destruction/idempotency, build snapshot rollback and active-job selection/bonus/clear validation.

## Batch 10 work still open

The batch is **not marked complete** yet. The following exit requirements need source implementation and integration:

1. Complete interactive acceptance of the Nether Star build interface, including persistence-failure and menu-permission cases.
2. Finish auditing all eleven skill/profession action loops and test persistent cooldown behavior across restart, plus consistent player feedback.
3. Connect remaining achievements, titles, collections/bestiary, statistics and privacy controls into one complete profile journey; add focused tests for quest/challenge reward persistence and retry behavior.
4. Finish HUD coordinator integration: owner-specific boss/event-bar sources, per-player mob display preferences, external scoreboard coexistence and cleanup, plus interactive validation of rotating panels and mob-nameplate restoration.
5. Add shared leaderboards and ensure daily/weekly/monthly objective claims use idempotent profile-backed rewards.
6. Add focused regression tests for the above integrations and run the full build/test/JAR/runtime acceptance gates.

## Verification boundary

The focused tests are committed but have not been executed in a verified Gradle run. A previous static source review confirmed 46 declared menu pages had central click-dispatch cases before the latest profession confirmation page was added. Recount and re-audit the current page enum/dispatch coverage; this is not a substitute for compilation or interactive testing. No clean build, verified JAR/checksum, Paper boot, interactive Java/Bedrock acceptance or MineKeep compatibility is claimed. Runner setup failures do not block further source work, but they are not build evidence.

No merge, release, live configuration change, MineKeep deployment, player-data migration or legacy-plugin removal was performed.
