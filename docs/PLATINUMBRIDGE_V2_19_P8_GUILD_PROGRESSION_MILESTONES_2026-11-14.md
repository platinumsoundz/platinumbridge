# V2-19 P8 — Guild progression milestones

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; focused tests authored but not run; runtime acceptance outstanding.

## Objective

Complete the existing guild XP and level foundation with clear member-facing feedback when shared guild progression crosses a level threshold, without introducing a second progression system.

## Existing foundation retained

- Guild XP and levels remain stored in the canonical CommunityStore guild record.
- Guild levels remain bounded to 1–10 with cumulative XP thresholds.
- Existing daily/weekly guild challenges remain the shared XP source already in place.
- Existing direct Guild XP awards continue to use the same progression helper.
- No new XP currency, level table, guild profile, or duplicate challenge system was introduced.

## Delivered

- Added a pure `GuildProgression.levelsGained(previousXp, currentXp)` helper.
- Added focused tests for no level change, one level, multiple levels and XP decrease.
- Added a shared level-up announcement after a successful direct Guild XP save.
- Added the same announcement after a successful guild challenge completion reward save.
- Announcements are sent only to online members of the guild and only after persistence succeeds.
- Failed saves do not announce a level-up.

## Verification

- Source files committed individually to `feature/standalone-core`.
- Files fetched back from GitHub and checked for the expected changes.
- Tests authored but **not run**.
- No Gradle build, compilation, CI, JAR, Paper runtime, Java/Bedrock acceptance, live-server, deployment, merge or release operation was performed.

## Changed files

- `src/main/java/com/platinum/core/community/GuildProgression.java`
- `src/test/java/com/platinum/core/community/GuildProgressionTest.java`
- `src/main/java/com/platinum/core/community/CommunityService.java`
