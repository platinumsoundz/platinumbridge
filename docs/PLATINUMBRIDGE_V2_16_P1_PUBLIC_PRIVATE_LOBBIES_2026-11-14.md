# V2-16 P1 — Public and private dungeon lobby rules

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Coordinator source implemented; later P2 adds the player-facing flow.

## Delivered

- Added `PUBLIC` and `PRIVATE` access modes to dungeon run snapshots.
- Preserved the original `create(...)` signature as a PUBLIC-compatible overload.
- Public lobby joins remain open subject to the existing capacity and lifecycle checks.
- Private lobby joins require a leader-issued invitation.
- Only the lobby leader can invite; self-invites, duplicate invites, invalid players, full lobbies and invitations after start are rejected.
- A private invitation is consumed after a successful join.
- Added a query for outstanding private invitations so the player-facing Activity Board can display them.

## Boundaries

- P1 was coordinator-level policy only; the player-facing Activity Board workflow is delivered in P2.
- Invitations are session-scoped and are not persisted across restart.
- This does not create isolated worlds or dungeon rooms.

## Verification

Focused coordinator tests were authored but not run. No build, Paper runtime, deployment, merge or release was performed.
