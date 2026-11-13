# V2-16 P5-01 — Dungeon run lifecycle timestamp safety

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Dungeon run join and leave operations reject timestamps earlier than the run's last update or at/after expiry.
- Joining a run now updates its lifecycle timestamp.
- Start requires a timestamp at least as recent as the last lobby update.
- Failure cannot turn an already-expired run into a rewardable FAILED state; expiry remains INTERRUPTED.
- Expiry refuses to move a run's update timestamp backwards.
- Added focused source tests for backwards timestamps and expiry-vs-failure precedence; not run.

## Safety

- No world generation, block edits, forced chunk loads or automatic run resume were added.
- Active runs remain interrupted on expiry/restart; only store-backed encounter rules determine encounter recovery.
- No reward formula or party size changed.
- No tests/builds/runtime/deployment/merge/release were run.