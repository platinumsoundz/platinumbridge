# V2-22 P1 — Event Director atomic backup rotation

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and tests authored; verification pending.

## Finding

The Event Director store already forced its primary temporary snapshot and kept a backup, but copied the valid primary directly over the backup. It also fell back to a non-atomic primary replacement when the filesystem did not support atomic moves.

## Delivered

- Added a distinct `director.yml.bak.tmp` path with symlink and parent-path checks.
- Backup rotation now copies the validated primary to the temporary backup, forces it, validates the complete event snapshot, and atomically promotes it.
- If backup rotation fails, the save aborts before replacing the current primary.
- Primary event snapshots are validated before promotion.
- If atomic primary replacement is unavailable, the store fails closed instead of using a non-atomic fallback.
- Existing recovery semantics remain: a valid backup can restore a missing/corrupt primary; a corrupt primary is never rotated over the known-good backup.
- Added a regression test for a symlinked backup temporary path.

## Safety

- Event schedules, contributions, participation cooldowns, reward claims and world state were not changed by this batch.
- No event adapter, entity spawn, block edit, chunk load or reward behaviour was added.
- The store remains bounded to 4 MiB and 32 events.
- Filesystem crash-window acceptance remains open.

## Verification boundary

Tests were authored but not run. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
