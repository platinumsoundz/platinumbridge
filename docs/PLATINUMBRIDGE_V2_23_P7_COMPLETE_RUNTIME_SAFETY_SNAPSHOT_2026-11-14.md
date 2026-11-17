# V2-23 P7 — Runtime safety snapshot hardening

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source integration updated; verification pending.

## Delivered

- The Paper snapshot provider now includes active Event Director events and active Encounter Director records in its lifecycle blocker count.
- When the target world is not loaded, the provider cannot safely determine whether a world-scoped event is active, so it uses a fail-closed sentinel rather than treating the global event list as world-specific.
- Active encounters currently expose no world identity in their public snapshot. Their global active count is therefore conservatively included for a loaded target; this can block an unrelated world operation but cannot silently overlook an encounter.
- The managed-world resolver and lifecycle policy now preserve case-sensitive world names. On case-sensitive filesystems, `Resource` must resolve to the `Resource` directory, not silently to `resource`.
- Updated path tests cover the exact case-preserving directory.

## Still deliberately blocked

- A complete world-scoped unresolved-transaction index is not available; lifecycle preview uses a positive sentinel.
- No verified backup provider exists.
- Import has no dedicated source-world resolver and remains blocked.
- No world create/import/export/reset/delete executor exists.

## Verification

Tests are authored but not run. No build, compilation, JUnit, CI, JAR, Paper runtime, world operation, MineKeep/live server, deployment, merge or release operation was performed.
