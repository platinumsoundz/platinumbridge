# V2-12 P4-02 — Stable profession identity and migration

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Replaced sorted-list index as the current active-job identity with a deterministic positive SHA-256-derived code stored in `professions.active-job-id`.
- Active profession identity now survives catalogue reordering and additions.
- Preserved the previous `professions.active-job` field as a one-time migration input.
- Legacy index migration uses the exact historical default profession order, not the new runtime ordering, then clears the old index.
- Active-job clearing resets both legacy and stable fields.
- Constructor rejects duplicate profession IDs and stable-code collisions.
- Added source tests for stable identity across catalogue changes and historical index migration; not run.

## Compatibility

- Existing profession XP/level counters, active-job UI and 25% active-job XP bonus remain unchanged.
- Existing server configurations continue using the same 13 default professions.
- The migration does not reset profession XP or money balances.

## Remaining

- Configurable profession definitions, per-profession XP curves, advanced gathering/resource regeneration, contracts and work orders remain.
- No build, tests, CI, runtime, deployment, merge or release operation was performed.
