# V2-23 P5 — Composed read-only world lifecycle preview

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source composition and focused tests authored; runtime adapter and verification pending.

## Delivered

- Added `WorldLifecyclePreviewService` to compose the existing managed-root path resolver (P4) with lifecycle safety rules (P2).
- The service resolves a safe child path before asking the runtime adapter for a state snapshot.
- Unsafe paths never reach the snapshot provider.
- Filesystem target existence is authoritative over a potentially stale runtime snapshot.
- Snapshot-provider exceptions or missing snapshots fail closed.
- The result keeps path validation and lifecycle blockers visible separately and exposes a combined owner-review eligibility check.
- Destructive RESET and DELETE previews remain owner-confirmation-only.
- Added tests for permitted preview composition, unsafe path short-circuit, missing destructive target and unavailable snapshot.

## Scope boundary

This is still a read-only composition layer. It does not load/unload worlds, create/import/export/copy directories, create backups, reset/delete worlds, or register commands. The Paper runtime adapter must supply trustworthy live counts for online players, claims, events and unresolved transactions. A verified backup must be independently evidenced by that adapter. Destructive execution remains excluded until a separate Owner policy approval and disposable-server acceptance.

## Verification

Tests are authored but not run. No build, compilation, CI, JAR, Paper runtime, world operation, MineKeep/live-server, deployment, merge or release operation was performed.
