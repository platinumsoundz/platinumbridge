# PlatinumBridge V2-16 P6-02 — Weekly Target Practice Challenge — 2026-11-14

**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added the weekly **Bullseye** challenge: twenty target-block hits using player-fired arrows for 110 Platinum XP.
- Added the bounded `target_hit` objective to the shared QuestService objective allow-list.
- The event adapter counts only a player-fired Arrow that actually hits a block whose material is `TARGET`. Other projectiles, skeleton arrows, misses and non-target blocks do not count.
- Challenge progress and rewards reuse the existing profile-backed weekly challenge path and Activity Board list; no separate counter or reward system was added.

## Boundaries

- This is a target-block activity challenge, not a dedicated physical target-range arena, leaderboard or tournament.
- It does not create blocks, alter terrain or require a particular world.
- It is not a replacement for the Marksman challenge, which counts positive-damage arrow hits against hostile monsters.

## Verification

Source only. No build, test execution, CI confirmation or Paper runtime check was performed. No merge, release, deployment or live-server change was made.
