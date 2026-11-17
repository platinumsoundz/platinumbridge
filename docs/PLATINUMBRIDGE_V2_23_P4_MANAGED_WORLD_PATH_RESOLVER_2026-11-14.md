# V2-23 P4 — Read-only managed world path resolver

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source helper and focused tests authored; verification pending.

## Delivered

- Added `ManagedWorldPathRules`, a read-only resolver for one world directory directly beneath the configured managed root.
- World names are normalized and restricted to a safe 1–64 character path segment.
- The managed root must already exist as a readable directory.
- Symbolic links and non-directory components in the managed-root path are rejected.
- Existing world targets must be readable directories; symbolic-link targets and regular files are rejected.
- Missing child targets are reported as non-existing without creating them.
- Added tests for valid/missing/existing targets, traversal names, missing or invalid roots, symlinks and non-directory targets.

## Safety boundary

- The resolver does not create directories, copy/import/export worlds, unload worlds, make backups or perform destructive operations.
- It is a reusable path-validation primitive only; the lifecycle preview adapter and bounded executor remain separate work.
- Reset/delete policy and Owner approval remain required before any destructive executor is considered.

## Verification

Tests authored but not run. No build, compilation, CI, JAR, Paper runtime, world operation, MineKeep/live-server, deployment, merge or release verification was performed.
