# V2-23 P3 — Managed-root and source-state preflight hardening

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source policy and focused tests authored; verification pending.

## Delivered

- Export, reset and delete now require the inspected world source to be inside the approved managed root and readable, not only import.
- Import retains the same managed-root/readability boundary.
- Export now rejects a non-zero online-player count as well as a loaded world.
- Inconsistent snapshots (a world reported loaded while also reported missing) fail closed.
- Added regression coverage for out-of-root and unreadable world sources, export occupancy and inconsistent snapshots.

## Safety boundary

- The change only tightens pure preflight decisions. It does not inspect or mutate filesystem paths itself.
- It does not add world creation, unloading, reset, deletion, import, export, backup or restore execution.
- Reset/delete remain blocked unless every existing safety condition is satisfied and Owner confirmation is required by the preview model. The separate destructive-policy approval gate remains open.

## Verification

Tests authored but not run. No build, compilation, CI, JAR, Paper runtime, world operation, MineKeep/live-server, deployment, merge or release verification was performed.
