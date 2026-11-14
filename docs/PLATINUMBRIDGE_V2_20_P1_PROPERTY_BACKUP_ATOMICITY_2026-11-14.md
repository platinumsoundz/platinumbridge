# V2-20 P1 — Atomic property backup rotation

**Date:** 2026-11-14  
**Branch:** `feature/standalone-core`  
**Status:** Source implementation and tests authored; verification pending.

## Finding

Property claims and home data already used strict YAML loading, a bounded primary/backup store, a forced temporary primary snapshot and atomic primary replacement. However, rotating a valid primary into the backup used a direct file copy over the existing backup. A process stop during that copy could leave the backup incomplete at the same time a later failure damaged the primary.

## Delivered

- Added a separate `properties.yml.bak.tmp` snapshot path with symlink/path validation.
- Backup rotation now copies the valid primary through a file channel, forces the temporary bytes, validates the temporary YAML and only then atomically replaces the backup.
- If atomic backup replacement is unavailable, the save fails before replacing the primary; it does not fall back to a non-atomic backup overwrite.
- Recovered-from-backup behaviour is unchanged: the damaged primary is archived and the known-good backup is retained.
- Added a regression test for a symlinked backup temporary path, preserving the outside target and valid primary.

## Safety

- No claim ownership, trust list, home location, public-visit flag, furniture, or world state is modified by this batch.
- Existing 16 MiB bounds and primary/backup recovery semantics remain in place.
- Runtime crash-window and filesystem-specific atomic-move acceptance remain unverified.

## Verification boundary

Tests were authored but not run. No build, compile, JUnit, CI, JAR, Paper runtime, client, MineKeep/live server, deployment, merge or release operation was performed.
