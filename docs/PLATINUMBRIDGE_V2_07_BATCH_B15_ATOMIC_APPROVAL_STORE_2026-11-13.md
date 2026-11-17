# V2-07B15 — Atomic local setup approval store

**Date:** 2026-11-13  
**Status:** Storage component and source tests committed; runtime wiring deferred.

## Change

- Added `ServerSetupApprovalStore` for loading and saving the immutable approval set.
- Uses a versioned binary format with a fixed header, bounded record count and bounded file size.
- Reconstructs each approval through the validating record constructor and rejects duplicate entries.
- Rejects malformed headers, unsupported versions, truncated records, invalid records, trailing data and symbolic-link targets.
- Saves through a temporary file in the same directory, flushes and syncs the file, then requires an atomic replacement. If atomic replacement is unavailable, saving fails rather than silently falling back to a non-atomic overwrite.
- A missing store loads as an empty approval set.
- Added source tests for empty/missing, round-trip, malformed, trailing-data and symbolic-link cases.

## Safety boundaries

This component is not yet wired into plugin startup or an approval command. It does not authenticate owners, issue approvals, prune expired entries, apply settings, or provide rollback. The file is not encrypted and assumes the plugin data directory is controlled by the server operator. Backups, recovery policy, audit integration and runtime lifecycle wiring remain open.

## Verification

Source files and tests were committed. No Gradle build/test, CI, Paper runtime, Java/Bedrock client test or MineKeep acceptance was run. No merge, release or deployment occurred.
