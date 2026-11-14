# V2-16 P5-04 — Participant reconnect grace

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- A non-leader participant who disconnects during an active run receives 120 seconds to reconnect.
- Rejoining inside the grace period retains the participant slot and the participant can return to the group.
- At the exact 120-second boundary, the grace period has expired.
- If the participant reconnects after expiry, they are removed immediately. If they remain offline, the one-second run tick removes them when the grace expires.
- Removal is persisted before the remaining participants continue; the removed player is no longer eligible for the run completion reward.
- The leader disconnect continues to cancel the run; leader handoff is not part of this slice.
- Invalid or backwards timestamps fail closed in the pure policy.

## Limits

- The grace timer is in-memory and intentionally does not survive server restart. Restart interrupts active runs instead of resuming them.
- This is a reconnect allowance, not a pause; the run's overall 15-minute session expiry still applies.
- Objective/checkpoint persistence and durable revival state remain outstanding.

## Verification

Added unit tests for the 120-second boundary and invalid timestamps. Tests were authored but not run; no build or Paper runtime verification is claimed. No deployment, merge or release was performed.
