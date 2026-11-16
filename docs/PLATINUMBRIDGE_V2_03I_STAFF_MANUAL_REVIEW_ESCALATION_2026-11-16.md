# V2-03I — Explicit staff manual-review escalation

**Date:** 2026-11-16  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

Added explicit staff actions under `/platinum recovery`:

- `forge-review <forge:transaction-id> <reason>`
- `guildbank-review <guild-bank:request-id> <reason>`

Both actions require the named `admin.recovery.reconcile` capability, retain the existing `platinum.admin` permission mapping and validate the exact transaction namespace and a non-empty reason of at most 256 characters.

The service methods re-check the durable record and current status before transitioning it to `MANUAL_REVIEW`. The command records an audit event with the acting staff identity, store, transaction ID and reason.

## Safety boundary

These actions only escalate an unresolved record to human review. They do **not** refund currency, repeat a transfer, retry an upgrade, grant or remove items, mutate inventory, clear records or mark a transaction as successfully compensated.

Forge manual-review records remain unresolved and continue blocking paid Forge upgrades. Guild Bank manual-review records remain visible in the recovery queue and cannot be cleared or replaced through the ordinary request path.

The read-only `/platinum recovery` inspection remains read-only. Actual compensation/replay actions remain unavailable until store-specific inventory/provider fault injection and staff evidence acceptance are complete.

## Verification

Existing journal tests cover durable manual-review transitions and restart persistence. New symlink-based write-failure injection tests verify both Forge and Guild Bank fail closed, preserve the protected target file and roll the in-memory status back when persistence becomes unsafe. New command/service wiring and capability tests were authored but not run. No Gradle build, provider operation, economy mutation, Paper runtime, MineKeep, deployment, merge or release was performed.
