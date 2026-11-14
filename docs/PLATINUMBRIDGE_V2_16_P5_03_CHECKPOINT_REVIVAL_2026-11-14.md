# V2-16 P5-03 — Checkpoint revival

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- After the first wave checkpoint, each participant can use one revival during that dungeon run.
- The death event records the group leader's current location as the revival anchor.
- On respawn, the service resolves a safe, already-loaded location near that anchor and redirects the respawn there.
- If no checkpoint exists, the participant has already used their revival, or no safe location can be found, the run fails without a reward.
- Revival state is cleared when the run completes, fails, expires or is cancelled.
- A reconnecting non-leader retains their participant membership; the join message tells them to return near the group.

## Limits

- Revival use and pending respawn anchors are in-memory only. Restart interrupts the run and never restores a pending revival.
- This does not restore dropped inventory or prevent normal Minecraft death drops.
- There is no separate reconnect grace timer; the run's existing session expiry remains the limit.
- A leader disconnect still cancels the run.

## Verification

Added pure tests for checkpoint-required, single-use revival policy; tests were authored but not run. No build/runtime, deployment, merge or release was performed.
