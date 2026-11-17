# V2-03I — Explicit staff manual-review escalation

**Date:** 2026-11-16  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

Added explicit staff actions under `/platinum recovery`:

- `forge-review <forge:transaction-id> <reason>`
- `guildbank-review <guild-bank:request-id> <reason>`
- `forge-refund-confirm <forge:transaction-id> <reason>`
- `guildbank-commit-confirm <guild-bank:request-id> <reason>`

All actions require the named `admin.recovery.reconcile` capability, retain the existing `platinum.admin` permission mapping and validate the exact transaction namespace and a non-empty reason of at most 256 characters.

The review actions re-check the durable record and move eligible in-flight entries to `MANUAL_REVIEW`. The confirmation actions can close a manual-review record only when the service can verify the exact durable provider receipt: Forge requires both the original debit and its deterministic refund receipt; Guild Bank requires the exact transfer receipt for the request ID, parties and amount. The journal exposes these receipt-gated transitions only to its owning service package. The command records an audit event with the acting staff identity, store, transaction ID, resulting status and reason.

## Safety boundary

These actions only update durable journal state after explicit staff intent and evidence checks. They do **not** issue a refund, repeat a transfer, retry an upgrade, grant or remove items, mutate inventory or silently clear a record. A refund/transfer status is accepted only when the matching provider receipt already exists.

Forge manual-review records remain unresolved and continue blocking paid Forge upgrades. Guild Bank manual-review records remain visible in the recovery queue and cannot be cleared or replaced through the ordinary request path.

The read-only `/platinum recovery` inspection remains read-only. No new compensation or replay operation is exposed: the receipt-confirm commands only reconcile an already-completed provider operation. Inventory-side Forge success reconciliation and any actual retry/refund execution remain unavailable until store-specific inventory/provider fault injection and staff evidence acceptance are complete.

## Verification

Journal tests cover durable manual-review transitions, receipt-gated closure and restart persistence. A new pure `RecoveryReceiptPolicy` test matrix separately verifies that unsupported lookups, incomplete lookups, missing debit/refund receipts or a missing Guild Bank transfer receipt all deny reconciliation. New symlink-based write-failure injection tests verify both Forge and Guild Bank fail closed, preserve the protected target file and roll the in-memory status back when persistence becomes unsafe. Added pure `ForgeReceiptVerifier` and `GuildBankReceiptVerifier` seams. Their focused tests inject exact receipt results, missing receipts, unsupported providers and provider exceptions without executing transfers. They assert the Forge debit/refund transaction IDs and Guild Bank sender, recipient, amount, fee, actor and request ID. The service read-only evidence and receipt-confirmation paths now use these verifiers. Journal, command/service wiring and verifier tests are authored but not run. Inventory-side failure injection and end-to-end service transaction rollback remain open. No Gradle build, provider operation, economy mutation, Paper runtime, MineKeep, deployment, merge or release was performed.
