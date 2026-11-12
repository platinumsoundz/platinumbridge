# P0 Marketplace Recovery Preservation — 2026-11-12

Marketplace ledger startup already validated its primary and backup and restored the last-known-good copy when the primary was malformed. The recovery path previously replaced the damaged primary without preserving that file.

The recovery path now archives an existing regular primary as `marketplace.yml.corrupt-<UUID>` before restoring the validated backup. The backup itself is not changed by this recovery step. A regression test creates a real listing, corrupts the primary, starts a new ledger instance, confirms the active listing is recovered, and verifies the damaged bytes remain in the archive.

**Verification:** source and test committed; test not executed. No build or runtime verification claimed.
