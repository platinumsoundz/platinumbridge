# V2-16 P6-01 — Archery and fishing challenge activities

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Added a weekly Fishing Trial challenge for ten fish, reusing the existing server-authoritative fishing event and profile challenge reward path.
- Added a weekly Marksman challenge for fifteen arrow hits on hostile monsters.
- Added the allowlisted `archery_hit` activity objective.
- Added a weekly Night Watch survival challenge using the existing sleep-through-night objective.
- Archery progress is recorded only for a non-cancelled, positive-damage hit by a player-fired Arrow against a Monster; other projectiles, player targets and cancelled/zero-damage hits do not count.
- Expanded Activity Board challenge slots so all current rotating challenge definitions are visible, including the new survival challenge.

## Boundaries

- This adds challenge progress, not a timed fishing tournament, race or competitive leaderboard.
- No parkour route, race checkpoint, tournament bracket, archery target range, treasure puzzle or survival arena has been created.
- Existing fish-catching progress remains shared with the monthly Angler challenge and the starter fishing quest.

## Verification

No tests/builds/runtime were run. The objective allowlist test was updated but not run. No deployment, merge or release was performed.
