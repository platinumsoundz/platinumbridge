# Trade Escrow durable persistence hardening

**Date:** 2026-11-15  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; tests authored, not executed.

## Changes

- Replaced raw file writes and copies with `SafeFileIO` bounded no-follow operations.
- Added a separate backup-temporary path; backups are copied, forced, parsed and validated before atomic promotion.
- Temporary primary snapshots are forced, parsed and semantically validated before atomic replacement.
- Removed the non-atomic fallback. Unsupported atomic replacement now fails closed.
- Backup restoration validates the copied temporary file before promoting it.
- Strict UTF-8 decoding prevents malformed bytes from being silently accepted.
- Added semantic checks for session and offer identities, participant membership, state values, source slots, recipients and item snapshots.
- Added tests for semantically invalid primary recovery from a valid backup and malformed UTF-8 preservation.

## Safety boundary

No trade feature gate was enabled or changed. No build, test, JAR, CI, Paper server, MineKeep/live-server, deployment, merge or release action was performed.

## Remaining work

- Audit player-inventory source removal and save timing across disconnect/crash windows.
- Add full MockBukkit/service tests for competing confirmations, disconnect during commit, delivery receipt conflicts and full-inventory retry.
- Complete property/community transaction failure-injection coverage.
- Complete marketplace/shop settlement and mailbox fault-injection coverage.
- Execute verification only after the source-only restriction is explicitly lifted.