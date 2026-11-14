# V2-16 P7-01 — Marked race activity integration

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Reused the existing operator-marked minecart race course in `VehicleModule`; no new race world or terrain edits are introduced.
- Successful race completion now advances the profile-backed `complete_race` activity.
- Added a weekly Racer challenge requiring three completed marked races.
- Added `complete_race` to the quest objective allowlist and its focused allowlist test.
- Expanded Activity Board challenge slots to show the new rotating challenge.

## Existing course contract

- Operators place configured start, checkpoint and finish marker blocks.
- The player must drive an owned Platinum minecart and pass start, checkpoint, then finish in order.
- Best time and completed race count are profile-backed.
- Race progress is session-scoped; quitting clears an unfinished race.
- The existing marker course is not a tournament bracket or public multiplayer race event.

## Still open in P7

- Tournament registration/brackets and scheduled race events.
- On-foot parkour routes and leaderboards.
- Multi-player synchronized race starts, anti-cheat timing and durable event results.
- Dedicated race/parkour instance isolation.

## Verification

The objective allowlist test was updated but not run. No build or Paper runtime verification is claimed. No deployment, merge or release was performed.
