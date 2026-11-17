# V2-23 P8 — Export safety for claims and active encounters

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Read-only policy hardening complete; verification pending.

## Delivered

- World export preflight now blocks when the source world contains active property claims.
- World export preflight now blocks when the source world has active Event Director events or Encounter Director records.
- Added focused policy tests for both blockers.
- Existing checks for managed/readable source, unloaded state, no online players and unresolved transaction evidence remain in force.

## Reason

Property claims and encounter/event state are stored outside the world folder. Exporting only the world directory could otherwise create an incomplete archive that appears valid but omits important PlatinumBridge state.

## Boundary

This is a read-only safety gate. No export, import, backup, restore or world mutation is implemented. The current Paper snapshot provider still fails closed when world-scoped transaction/event evidence is incomplete.

## Verification

Tests are authored but not run. No build, compilation, CI, JAR, Paper runtime, world operation, MineKeep/live server, deployment, merge or release operation was performed.
